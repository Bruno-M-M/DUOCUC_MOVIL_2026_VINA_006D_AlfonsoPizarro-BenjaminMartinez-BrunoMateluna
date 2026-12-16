package com.fundaciontextil.data.remote

import com.fundaciontextil.data.model.Producto

// Productos por la API (docs/API.md, sección Productos). Con ServidorFalso o con el servidor real.
class ProductoRemoteRepository(
    private val api: ApiService,
) {

    // GET /emprendedoras/{id}/productos
    suspend fun listar(emprendedoraId: Long): ResultadoRemoto<List<Producto>> = llamarApi {
        api.productosDe(emprendedoraId).map { it.aDominio() }
    }

    // POST /productos
    suspend fun crear(
        emprendedoraId: Long,
        nombre: String,
        descripcion: String,
        precio: Int,
        fotoArchivo: String? = null,
    ): ResultadoRemoto<Producto> = llamarApi {
        api.crearProducto(ProductoPeticionDto(emprendedoraId, nombre, descripcion, precio, fotoArchivo)).aDominio()
    }

    // PUT /productos/{id}
    suspend fun editar(producto: Producto): ResultadoRemoto<Producto> = llamarApi {
        api.editarProducto(
            producto.id,
            ProductoPeticionDto(
                emprendedoraId = producto.emprendedoraId,
                nombre = producto.nombre,
                descripcion = producto.descripcion,
                precio = producto.precio,
                fotoArchivo = producto.fotoArchivo,
            ),
        ).aDominio()
    }

    // DELETE /productos/{id}
    suspend fun eliminar(id: Long): ResultadoRemoto<Unit> = llamarApi {
        api.eliminarProducto(id)
    }

    private fun ProductoDto.aDominio() = Producto(
        id = id,
        emprendedoraId = emprendedoraId,
        nombre = nombre,
        descripcion = descripcion,
        precio = precio,
        fotoArchivo = fotoArchivo,
    )
}

object MensajesProducto {
    const val SIN_CONEXION = "No hay conexión. Revisa tu internet e inténtalo de nuevo."
    const val DATOS_INVALIDOS = "Revisa los datos del producto: el nombre y la descripción no pueden estar vacíos y el precio no puede ser negativo."
    const val SIN_SESION = "Tu sesión venció. Inicia sesión de nuevo."
    const val SIN_PERMISO = "No tienes permiso para hacer esto con este producto."
    const val NO_EXISTE = "Ese producto ya no existe."
    const val EMPRENDEDORA_NO_REGISTRADA = "Tu emprendimiento aún no está registrado en el servidor, así que no se pudo publicar."   // NUEVO
    const val SERVIDOR = "El servidor tuvo un problema. Inténtalo de nuevo más tarde."
    const val CUENTA_PENDIENTE = "Tu cuenta aún está pendiente de validación. Podrás publicar cuando sea aprobada."
}

fun ResultadoRemoto<*>.mensajeDeError(): String? = when (this) {
    is ResultadoRemoto.Exito -> null
    ResultadoRemoto.SinConexion -> MensajesProducto.SIN_CONEXION
    is ResultadoRemoto.ErrorServidor -> when {
        codigo == "DATOS_INVALIDOS" -> MensajesProducto.DATOS_INVALIDOS
        codigoHttp == 401 -> MensajesProducto.SIN_SESION
        codigoHttp == 403 -> MensajesProducto.SIN_PERMISO
        codigoHttp == 404 -> MensajesProducto.NO_EXISTE
        else -> MensajesProducto.SERVIDOR
    }
}