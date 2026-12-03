package com.fundaciontextil.ui.producto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.model.ValidacionesProducto
import com.fundaciontextil.data.remote.ProductoRemoteRepository
import com.fundaciontextil.data.remote.ResultadoRemoto
import com.fundaciontextil.data.remote.mensajeDeError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CatalogoUiState {
    data object Cargando : CatalogoUiState
    data object Vacio : CatalogoUiState
    data class Error(val mensaje: String) : CatalogoUiState
    data class ConProductos(val productos: List<Producto>) : CatalogoUiState
}

// Estado del cuadro de edición (PUT): guardando, mensaje de error o terminada para cerrarlo.
data class EdicionUiState(
    val guardando: Boolean = false,
    val error: String? = null,
    val terminada: Boolean = false,
)

// Catálogo de una emprendedora por la API: GET para listar, PUT para editar y DELETE para eliminar.
// (El POST está en NuevoProductoViewModel.)
class CatalogoEmprendedoraViewModel(
    private val productos: ProductoRemoteRepository,
    private val emprendedoraId: Long,
    private val puedeGestionarCatalogo: suspend (Long) -> Boolean = { false },
) : ViewModel() {

    private val _uiState = MutableStateFlow<CatalogoUiState>(CatalogoUiState.Cargando)
    val uiState: StateFlow<CatalogoUiState> = _uiState.asStateFlow()

    private val _puedeGestionar = MutableStateFlow(false)
    val puedeGestionar: StateFlow<Boolean> = _puedeGestionar.asStateFlow()

    private val _edicion = MutableStateFlow(EdicionUiState())
    val edicion: StateFlow<EdicionUiState> = _edicion.asStateFlow()

    // Mensaje de una acción que falló (por ejemplo, eliminar sin conexión). La lista se queda como estaba.
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private var trabajoCarga: Job? = null

    init {
        cargar()
    }

    // GET /emprendedoras/{id}/productos
    fun cargar() {
        trabajoCarga?.cancel()
        _uiState.value = CatalogoUiState.Cargando
        trabajoCarga = viewModelScope.launch {
            _puedeGestionar.value = runCatching { puedeGestionarCatalogo(emprendedoraId) }.getOrDefault(false)
            _uiState.value = when (val r = productos.listar(emprendedoraId)) {
                is ResultadoRemoto.Exito ->
                    if (r.datos.isEmpty()) CatalogoUiState.Vacio else CatalogoUiState.ConProductos(r.datos)
                else -> CatalogoUiState.Error(r.mensajeDeError() ?: MENSAJE_GENERICO)
            }
        }
    }

    // PUT /productos/{id}
    fun editar(producto: Producto, nombre: String, descripcion: String, precio: String) {
        if (!_puedeGestionar.value || _edicion.value.guardando) return
        val invalido = ValidacionesProducto.nombre(nombre)
            ?: ValidacionesProducto.descripcion(descripcion)
            ?: ValidacionesProducto.precio(precio)
        if (invalido != null) {
            _edicion.update { it.copy(error = invalido) }
            return
        }
        _edicion.value = EdicionUiState(guardando = true)
        viewModelScope.launch {
            val nuevo = producto.copy(
                nombre = nombre.trim(),
                descripcion = descripcion.trim(),
                precio = precio.trim().toInt(),
            )
            when (val r = productos.editar(nuevo)) {
                is ResultadoRemoto.Exito -> {
                    reemplazar(r.datos)
                    _edicion.value = EdicionUiState(terminada = true)
                }
                else -> _edicion.value = EdicionUiState(error = r.mensajeDeError() ?: MENSAJE_GENERICO)
            }
        }
    }

    fun edicionCerrada() {
        _edicion.value = EdicionUiState()
    }

    // DELETE /productos/{id}
    fun eliminar(producto: Producto) {
        if (!_puedeGestionar.value) return
        viewModelScope.launch {
            when (val r = productos.eliminar(producto.id)) {
                is ResultadoRemoto.Exito -> quitar(producto.id)
                // Ya no existía en el servidor: la lista estaba vieja, se actualiza sin molestar con un error.
                is ResultadoRemoto.ErrorServidor ->
                    if (r.codigoHttp == 404) quitar(producto.id) else _mensaje.value = r.mensajeDeError()
                ResultadoRemoto.SinConexion -> _mensaje.value = r.mensajeDeError()
            }
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    private fun reemplazar(editado: Producto) {
        val actual = _uiState.value as? CatalogoUiState.ConProductos ?: return
        _uiState.value = CatalogoUiState.ConProductos(actual.productos.map { if (it.id == editado.id) editado else it })
    }

    private fun quitar(id: Long) {
        val actual = _uiState.value as? CatalogoUiState.ConProductos ?: return
        val resto = actual.productos.filterNot { it.id == id }
        _uiState.value = if (resto.isEmpty()) CatalogoUiState.Vacio else CatalogoUiState.ConProductos(resto)
    }

    companion object {
        const val MENSAJE_GENERICO = "No pudimos cargar los productos"

        fun factory(emprendedoraId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CatalogoEmprendedoraViewModel(
                    ServiceLocator.productoRemoteRepository,
                    emprendedoraId,
                    ServiceLocator.publicacionRepository::puedeGestionar,
                )
            }
        }
    }
}