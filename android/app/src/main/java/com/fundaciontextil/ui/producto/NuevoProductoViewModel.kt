package com.fundaciontextil.ui.producto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.foto.AlmacenFotos
import com.fundaciontextil.data.model.Rol
import com.fundaciontextil.data.model.TipoProducto
import com.fundaciontextil.data.repository.NuevoProducto
import com.fundaciontextil.data.repository.ProductoPublicacionRepository
import com.fundaciontextil.data.repository.ResultadoPublicacion
import com.fundaciontextil.ui.foto.ControlFoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.fundaciontextil.data.model.EstadoCuenta
import com.fundaciontextil.data.remote.MensajesProducto

class NuevoProductoViewModel(
    private val repositorio: ProductoPublicacionRepository,
    almacen: AlmacenFotos,
) : ViewModel() {

    val foto = ControlFoto(almacen, viewModelScope)

    private val _estado = MutableStateFlow(NuevoProductoUiState())
    val estado: StateFlow<NuevoProductoUiState> = _estado.asStateFlow()

    // productoId == null: producto nuevo. Con id: edita ese producto.
    fun cargar(productoId: Long? = null) {
        if (!_estado.value.cargando) return   // evita recargar (y perder lo escrito) al rotar la pantalla
        viewModelScope.launch {
            val usuario = repositorio.usuarioConPermiso()
            if (usuario == null) {
                _estado.update { it.copy(cargando = false, puedePublicar = false) }
                return@launch
            }
            if (usuario.estado == EstadoCuenta.PENDIENTE) {
                _estado.update { it.copy(cargando = false, puedePublicar = false, cuentaPendiente = true) }
                return@launch
            }

            val esAdmin = usuario.rol == Rol.ADMINISTRADORA
            val lista = if (esAdmin && productoId == null) repositorio.emprendedoras() else emptyList()

            if (productoId == null) {
                _estado.update {
                    it.copy(cargando = false, puedePublicar = true, esAdmin = esAdmin, emprendedoras = lista)
                }
                return@launch
            }

            // El repositorio devuelve null si no existe o si el usuario no puede gestionarlo.
            val producto = repositorio.producto(productoId)
            if (producto == null) {
                _estado.update { it.copy(cargando = false, puedePublicar = false) }
                return@launch
            }
            _estado.update {
                it.copy(
                    cargando = false,
                    puedePublicar = true,
                    esAdmin = esAdmin,
                    productoId = productoId,
                    emprendedoraId = producto.emprendedoraId,
                    tipo = runCatching { TipoProducto.valueOf(producto.tipo) }.getOrDefault(TipoProducto.OTRO),
                    nombre = producto.nombre,
                    descripcion = producto.descripcion,
                    precio = producto.precio.toString(),
                )
            }
        }
    }

    fun alCambiarNombre(v: String) =
        _estado.update { it.copy(nombre = v, tocados = it.tocados + CampoProducto.NOMBRE) }

    fun alCambiarDescripcion(v: String) =
        _estado.update { it.copy(descripcion = v, tocados = it.tocados + CampoProducto.DESCRIPCION) }

    fun alCambiarPrecio(v: String) =
        _estado.update { it.copy(precio = v.filter(Char::isDigit), tocados = it.tocados + CampoProducto.PRECIO) }

    fun alElegirTipo(t: TipoProducto) =
        _estado.update { it.copy(tipo = t, tocados = it.tocados + CampoProducto.TIPO) }

    fun alElegirEmprendedora(id: Long) =
        _estado.update { it.copy(emprendedoraId = id, tocados = it.tocados + CampoProducto.EMPRENDEDORA) }

    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    fun publicar() {
        if (_estado.value.guardando || !_estado.value.puedePublicar) return
        _estado.update { it.copy(tocados = CampoProducto.entries.toSet()) }
        val actual = _estado.value
        if (!actual.formularioValido) return

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            val datos = NuevoProducto(
                nombre = actual.nombre,
                descripcion = actual.descripcion,
                precio = actual.precio,
                tipo = actual.tipo,
                emprendedoraId = actual.emprendedoraId,
            )
            val pendiente = foto.estado.value.pendiente
            val resultado = try {
                val id = actual.productoId
                if (id == null) repositorio.publicar(datos, pendiente)
                else repositorio.actualizar(id, datos, pendiente)
            } catch (e: Exception) {
                null
            }
            val accion = if (actual.esEdicion) "guardar" else "publicar"
            when (resultado) {
                ResultadoPublicacion.Publicado -> {
                    foto.tomarPendiente()
                    _estado.update { it.copy(guardando = false, publicado = true) }
                }
                null -> {
                    foto.descartar()
                    _estado.update { it.copy(guardando = false, mensaje = "No se pudo $accion. Intenta de nuevo") }
                }

                is ResultadoPublicacion.Fallo ->
                    _estado.update { it.copy(guardando = false, mensaje = resultado.mensaje) }
                ResultadoPublicacion.CuentaPendiente ->
                    _estado.update { it.copy(guardando = false, mensaje = MensajesProducto.CUENTA_PENDIENTE) }
                else -> _estado.update {
                    it.copy(guardando = false, mensaje = "Tu cuenta no puede $accion este producto")
                }
            }
        }
    }

    override fun onCleared() {
        foto.limpiar()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { NuevoProductoViewModel(ServiceLocator.publicacionRepository, ServiceLocator.almacenFotos) }
        }
    }
}