package com.fundaciontextil.ui.producto

import com.fundaciontextil.data.model.Emprendedora
import com.fundaciontextil.data.model.TipoProducto
import com.fundaciontextil.data.model.ValidacionesProducto

enum class CampoProducto { EMPRENDEDORA, TIPO, NOMBRE, DESCRIPCION, PRECIO }

data class NuevoProductoUiState(
    val cargando: Boolean = true,
    val puedePublicar: Boolean = false,
    val cuentaPendiente: Boolean = false,
    val esAdmin: Boolean = false,
    val emprendedoras: List<Emprendedora> = emptyList(),
    val emprendedoraId: Long? = null,
    val tipo: TipoProducto? = null,
    val nombre: String = "",
    val descripcion: String = "",
    val precio: String = "",
    val tocados: Set<CampoProducto> = emptySet(),
    val guardando: Boolean = false,
    val publicado: Boolean = false,
    val mensaje: String? = null,
    val productoId: Long? = null,   // lo usará la edición (punto 3); null = producto nuevo
) {
    val esEdicion: Boolean get() = productoId != null

    val errorEmprendedora: String?
        get() = siTocado(CampoProducto.EMPRENDEDORA) {
            if (esAdmin && !esEdicion && emprendedoraId == null) "Elige una emprendedora" else null
        }
    val errorTipo: String?
        get() = siTocado(CampoProducto.TIPO) { ValidacionesProducto.tipo(tipo) }
    val errorNombre: String?
        get() = siTocado(CampoProducto.NOMBRE) { ValidacionesProducto.nombre(nombre) }
    val errorDescripcion: String?
        get() = siTocado(CampoProducto.DESCRIPCION) { ValidacionesProducto.descripcion(descripcion) }
    val errorPrecio: String?
        get() = siTocado(CampoProducto.PRECIO) { ValidacionesProducto.precio(precio) }

    val formularioValido: Boolean
        get() = ValidacionesProducto.tipo(tipo) == null &&
                ValidacionesProducto.nombre(nombre) == null &&
                ValidacionesProducto.descripcion(descripcion) == null &&
                ValidacionesProducto.precio(precio) == null &&
                (!esAdmin || esEdicion || emprendedoraId != null)

    val puedeEnviar: Boolean get() = formularioValido && !guardando

    private fun siTocado(campo: CampoProducto, error: () -> String?): String? =
        if (campo in tocados) error() else null
}