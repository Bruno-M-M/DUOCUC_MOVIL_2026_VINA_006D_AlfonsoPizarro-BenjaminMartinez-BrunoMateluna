package com.fundaciontextil.data.remote

import com.fundaciontextil.data.model.Conversacion
import com.fundaciontextil.data.model.Mensaje
import java.time.Instant

// Chat por la API (docs/API.md, sección Chat). Lo atiende el microservicio de usuarios.
class ChatRemoteRepository(
    private val api: ApiService,
) {

    suspend fun abrir(emprendedoraId: Long): ResultadoRemoto<Conversacion> = llamarApi {
        api.abrirConversacion(AbrirConversacionDto(emprendedoraId)).aDominio()
    }

    suspend fun bandeja(): ResultadoRemoto<List<Conversacion>> = llamarApi {
        api.conversaciones().map { it.aDominio() }
    }

    suspend fun mensajes(conversacionId: Long, despuesDe: Long = 0): ResultadoRemoto<List<Mensaje>> = llamarApi {
        api.mensajes(conversacionId, despuesDe).map { it.aDominio() }
    }

    suspend fun enviar(conversacionId: Long, texto: String): ResultadoRemoto<Mensaje> = llamarApi {
        api.enviarMensaje(conversacionId, MensajePeticionDto(texto.trim())).aDominio()
    }

    suspend fun marcarLeida(conversacionId: Long): ResultadoRemoto<Unit> = llamarApi {
        api.marcarLeida(conversacionId)
    }

    private fun ConversacionDto.aDominio() = Conversacion(
        id = id,
        emprendedoraId = emprendedoraId,
        contraparte = contraparte,
        soyEmprendedora = soyEmprendedora,
        ultimoMensaje = ultimoMensaje,
        actualizadaEn = Instant.parse(actualizadaEn),
        noLeidos = noLeidos,
    )

    private fun MensajeDto.aDominio() = Mensaje(
        id = id,
        texto = texto,
        propio = propio,
        leido = leido,
        creadoEn = Instant.parse(creadoEn),
    )
}

object MensajesChat {
    const val SIN_CONEXION = "No hay conexión. Revisa tu internet e inténtalo de nuevo."
    const val SIN_SESION = "Tu sesión venció. Inicia sesión de nuevo."
    const val SIN_PERMISO = "No participas en esta conversación."
    const val NO_EXISTE = "Esta emprendedora ya no está disponible."
    const val DATOS_INVALIDOS = "El mensaje debe tener entre 1 y 1000 caracteres."
    const val SERVIDOR = "El chat no está disponible. Inténtalo de nuevo más tarde."
}

fun ResultadoRemoto<*>.mensajeDeChat(): String? = when (this) {
    is ResultadoRemoto.Exito -> null
    ResultadoRemoto.SinConexion -> MensajesChat.SIN_CONEXION
    is ResultadoRemoto.ErrorServidor -> when {
        codigo == "DATOS_INVALIDOS" -> MensajesChat.DATOS_INVALIDOS
        codigoHttp == 401 -> MensajesChat.SIN_SESION
        codigoHttp == 403 -> MensajesChat.SIN_PERMISO
        codigoHttp == 404 -> MensajesChat.NO_EXISTE
        else -> MensajesChat.SERVIDOR
    }
}
