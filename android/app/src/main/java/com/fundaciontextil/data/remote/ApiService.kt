package com.fundaciontextil.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class EmprendedoraDto(
    val id: Long,
    val nombre: String,
    val emprendimiento: String,
    val comuna: String,
)

data class ProductoDto(
    val id: Long,
    val emprendedoraId: Long,
    val nombre: String,
    val descripcion: String,
    val precio: Int,
    val fotoArchivo: String? = null,
)

data class ProductoPeticionDto(
    val emprendedoraId: Long,
    val nombre: String,
    val descripcion: String,
    val precio: Int,
    val fotoArchivo: String? = null,
)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val estado: String,
    val telefono: String? = null,
    val region: String? = null,
    val comuna: String? = null,
)

data class SesionRespuestaDto(
    val usuario: UsuarioDto,
    val token: String,
)

data class RegistroDto(
    val nombre: String,
    val correo: String,
    val rut: String,
    val clave: String,
    val rol: String,
)

data class SesionDto(
    val correo: String,
    val clave: String,
)

data class RecuperarClaveDto(
    val correo: String,
)

data class PerfilDto(
    val nombre: String,
    val telefono: String?,
    val region: String?,
    val comuna: String?,
)

data class FichaEmprendedoraDto(
    val emprendimiento: String,
    val region: String,
    val comuna: String,
    val categorias: List<String>,
)

data class FichaCreadaDto(
    val id: Long,
)

data class ConversacionDto(
    val id: Long,
    val emprendedoraId: Long,
    val contraparte: String,
    val soyEmprendedora: Boolean,
    val ultimoMensaje: String?,
    val actualizadaEn: String,
    val noLeidos: Long,
)

data class MensajeDto(
    val id: Long,
    val texto: String,
    val propio: Boolean,
    val leido: Boolean,
    val creadoEn: String,
)

data class AbrirConversacionDto(
    val emprendedoraId: Long,
)

data class MensajePeticionDto(
    val texto: String,
)

interface ApiService {
    @GET("emprendedoras")
    suspend fun emprendedoras(): List<EmprendedoraDto>

    @POST("emprendedoras")
    suspend fun enviarFicha(@Body datos: FichaEmprendedoraDto): FichaCreadaDto

    @GET("emprendedoras/{id}/productos")
    suspend fun productosDe(@Path("id") emprendedoraId: Long): List<ProductoDto>

    @GET("productos/{id}")
    suspend fun producto(@Path("id") id: Long): ProductoDto

    @POST("productos")
    suspend fun crearProducto(@Body datos: ProductoPeticionDto): ProductoDto

    @PUT("productos/{id}")
    suspend fun editarProducto(@Path("id") id: Long, @Body datos: ProductoPeticionDto): ProductoDto

    @DELETE("productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Long)

    @POST("usuarios")
    suspend fun registrar(@Body datos: RegistroDto): SesionRespuestaDto

    @POST("sesiones")
    suspend fun iniciarSesion(@Body datos: SesionDto): SesionRespuestaDto

    @GET("usuarios/{id}")
    suspend fun usuario(@Path("id") id: Long): UsuarioDto

    @PUT("usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body datos: PerfilDto): UsuarioDto

    @POST("usuarios/recuperar-clave")
    suspend fun recuperarClave(@Body datos: RecuperarClaveDto)

    @POST("conversaciones")
    suspend fun abrirConversacion(@Body datos: AbrirConversacionDto): ConversacionDto

    @GET("conversaciones")
    suspend fun conversaciones(): List<ConversacionDto>

    @GET("conversaciones/{id}/mensajes")
    suspend fun mensajes(@Path("id") conversacionId: Long, @Query("despuesDe") despuesDe: Long): List<MensajeDto>

    @POST("conversaciones/{id}/mensajes")
    suspend fun enviarMensaje(@Path("id") conversacionId: Long, @Body datos: MensajePeticionDto): MensajeDto

    @POST("conversaciones/{id}/leida")
    suspend fun marcarLeida(@Path("id") conversacionId: Long)
}
