package com.fundaciontextil.data.model

data class Emprendedora(
    val id: Long,
    val nombre: String,
    val emprendimiento: String,
    val comuna: String,
)

enum class TipoProducto(val etiqueta: String) {
    ROPA("Ropa"),
    ACCESORIOS("Accesorios"),
    HOGAR("Hogar"),
    OTRO("Otro");

    companion object {
        fun deEtiqueta(etiqueta: String?): TipoProducto? =
            entries.firstOrNull { it.etiqueta == etiqueta }
    }
}

data class Producto(
    val id: Long,
    val emprendedoraId: Long,
    val nombre: String,
    val descripcion: String,
    val precio: Int,
    val tipo: TipoProducto = TipoProducto.OTRO,
    val fotoArchivo: String? = null,
)