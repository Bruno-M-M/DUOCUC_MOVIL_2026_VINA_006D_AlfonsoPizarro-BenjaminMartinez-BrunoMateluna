package com.fundaciontextil.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Mensaje
import com.fundaciontextil.data.remote.ChatRemoteRepository
import com.fundaciontextil.data.remote.MensajesChat
import com.fundaciontextil.data.remote.ResultadoRemoto
import com.fundaciontextil.data.remote.mensajeDeChat
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

const val LARGO_MAXIMO_MENSAJE = 1000

sealed interface DestinoChat {
    data class PorId(val conversacionId: Long, val titulo: String) : DestinoChat
    data class ConEmprendedora(val emprendedoraId: Long) : DestinoChat
}

enum class EstadoEnvio { ENVIADO, ENVIANDO, FALLIDO }

data class MensajeEnPantalla(
    val clave: String,
    val idServidor: Long?,
    val texto: String,
    val propio: Boolean,
    val hora: Instant,
    val estado: EstadoEnvio = EstadoEnvio.ENVIADO,
)

data class ConversacionUiState(
    val titulo: String = "",
    val cargando: Boolean = true,
    val error: String? = null,
    val aviso: String? = null,
    val mensajes: List<MensajeEnPantalla> = emptyList(),
    val borrador: String = "",
) {
    val puedeEnviar: Boolean
        get() = !cargando && error == null && borrador.isNotBlank()
}

class ConversacionViewModel(
    private val chat: ChatRemoteRepository,
    private val destino: DestinoChat,
    mensajeInicial: String = "",
    private val reloj: () -> Instant = Instant::now,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ConversacionUiState(
            titulo = (destino as? DestinoChat.PorId)?.titulo.orEmpty(),
            borrador = mensajeInicial.take(LARGO_MAXIMO_MENSAJE),
        ),
    )
    val uiState: StateFlow<ConversacionUiState> = _uiState.asStateFlow()

    private var conversacionId: Long? = (destino as? DestinoChat.PorId)?.conversacionId
    private var ultimoId = 0L
    private var locales = 0
    private val turno = Mutex()

    init {
        abrir()
    }

    fun abrir() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val error = asegurarConversacion() ?: traerNuevos()
            _uiState.update { it.copy(cargando = false, error = error) }
        }
    }

    // La pantalla la llama cada 5 segundos mientras está abierta.
    fun actualizar() {
        val estado = _uiState.value
        if (estado.cargando || estado.error != null) return
        viewModelScope.launch {
            val error = traerNuevos()
            _uiState.update { it.copy(aviso = error) }
        }
    }

    fun cambiarBorrador(texto: String) {
        _uiState.update { it.copy(borrador = texto.take(LARGO_MAXIMO_MENSAJE)) }
    }

    fun enviar() {
        val estado = _uiState.value
        if (!estado.puedeEnviar) return
        locales += 1
        val pendiente = MensajeEnPantalla(
            clave = "local-$locales",
            idServidor = null,
            texto = estado.borrador.trim(),
            propio = true,
            hora = reloj(),
            estado = EstadoEnvio.ENVIANDO,
        )
        _uiState.update { it.copy(borrador = "", mensajes = it.mensajes + pendiente) }
        mandar(pendiente)
    }

    fun reintentar(clave: String) {
        val fallido = _uiState.value.mensajes.firstOrNull { it.clave == clave && it.estado == EstadoEnvio.FALLIDO } ?: return
        cambiarEstado(clave, EstadoEnvio.ENVIANDO)
        mandar(fallido)
    }

    private fun mandar(mensaje: MensajeEnPantalla) {
        val id = conversacionId ?: return
        viewModelScope.launch {
            when (val resultado = chat.enviar(id, mensaje.texto)) {
                is ResultadoRemoto.Exito -> _uiState.update { estado ->
                    val sinPendiente = estado.mensajes.filterNot { it.clave == mensaje.clave }
                    val yaLlego = sinPendiente.any { it.idServidor == resultado.datos.id }
                    val mensajes = if (yaLlego) sinPendiente else sinPendiente + resultado.datos.enPantalla()
                    estado.copy(mensajes = ordenar(mensajes), aviso = null)
                }
                else -> {
                    cambiarEstado(mensaje.clave, EstadoEnvio.FALLIDO)
                    _uiState.update { it.copy(aviso = resultado.mensajeDeChat()) }
                }
            }
        }
    }

    private suspend fun asegurarConversacion(): String? {
        if (conversacionId != null) return null
        val emprendedoraId = (destino as DestinoChat.ConEmprendedora).emprendedoraId
        return when (val resultado = chat.abrir(emprendedoraId)) {
            is ResultadoRemoto.Exito -> {
                conversacionId = resultado.datos.id
                _uiState.update { it.copy(titulo = resultado.datos.contraparte) }
                null
            }
            else -> resultado.mensajeDeChat() ?: MensajesChat.SERVIDOR
        }
    }

    // Pide solo los mensajes que llegaron después del último que ya está en pantalla.
    private suspend fun traerNuevos(): String? = turno.withLock {
        val id = conversacionId ?: return@withLock null
        when (val resultado = chat.mensajes(id, ultimoId)) {
            is ResultadoRemoto.Exito -> {
                agregarDelServidor(resultado.datos)
                if (resultado.datos.any { !it.propio }) chat.marcarLeida(id)
                null
            }
            else -> resultado.mensajeDeChat() ?: MensajesChat.SERVIDOR
        }
    }

    private fun agregarDelServidor(nuevos: List<Mensaje>) {
        if (nuevos.isEmpty()) return
        ultimoId = maxOf(ultimoId, nuevos.maxOf { it.id })
        _uiState.update { estado ->
            val conocidos = estado.mensajes.mapNotNull { it.idServidor }.toSet()
            estado.copy(mensajes = ordenar(estado.mensajes + nuevos.filter { it.id !in conocidos }.map { it.enPantalla() }))
        }
    }

    private fun cambiarEstado(clave: String, nuevo: EstadoEnvio) {
        _uiState.update { estado ->
            estado.copy(mensajes = estado.mensajes.map { if (it.clave == clave) it.copy(estado = nuevo) else it })
        }
    }

    // Los confirmados van en el orden del servidor; los que se están enviando, al final.
    private fun ordenar(mensajes: List<MensajeEnPantalla>): List<MensajeEnPantalla> =
        mensajes.filter { it.idServidor != null }.sortedBy { it.idServidor } + mensajes.filter { it.idServidor == null }

    private fun Mensaje.enPantalla() = MensajeEnPantalla(
        clave = "servidor-$id",
        idServidor = id,
        texto = texto,
        propio = propio,
        hora = creadoEn,
    )

    companion object {
        fun factory(destino: DestinoChat, mensajeInicial: String = ""): ViewModelProvider.Factory = viewModelFactory {
            initializer { ConversacionViewModel(ServiceLocator.chatRepository, destino, mensajeInicial) }
        }
    }
}
