package com.fundaciontextil.data.remote

import com.fundaciontextil.data.model.Producto
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

// Tarjeta 6.3: GET, POST, PUT y DELETE de productos, probados contra el ServidorFalso.
class ProductoRemoteRepositoryTest {

    private val servidor = ServidorFalso(0L, AlmacenCuentasEnMemoria(), Dispatchers.Unconfined)
    private val repositorio = ProductoRemoteRepository(servidor)

    private fun <T> ResultadoRemoto<T>.datos(): T = (this as ResultadoRemoto.Exito).datos

    private fun repositorioCon(fallo: Exception): ProductoRemoteRepository {
        val api = mockk<ApiService>()
        coEvery { api.productosDe(any()) } throws fallo
        coEvery { api.crearProducto(any()) } throws fallo
        coEvery { api.editarProducto(any(), any()) } throws fallo
        coEvery { api.eliminarProducto(any()) } throws fallo
        return ProductoRemoteRepository(api)
    }

    private fun errorHttp(codigo: Int, cuerpo: String = "") =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody("application/json".toMediaType())))

    // ---- GET ----

    @Test
    fun `GET lista los productos de la emprendedora`() = runTest {
        val productos = repositorio.listar(1).datos()
        assertEquals(listOf("Chal teñido natural", "Bufanda tejida a telar"), productos.map { it.nombre })
        assertTrue(productos.all { it.emprendedoraId == 1L })
    }

    @Test
    fun `GET de una emprendedora sin productos da lista vacia, no error`() = runTest {
        assertEquals(emptyList<Producto>(), repositorio.listar(99).datos())
    }

    // ---- POST ----

    @Test
    fun `POST crea el producto y despues aparece en el GET`() = runTest {
        val creado = repositorio.crear(2, "  Monedero  ", "Hecho con retazos", 4500, "foto_1.jpg").datos()

        assertEquals("Monedero", creado.nombre)
        assertEquals(2L, creado.emprendedoraId)
        assertEquals("foto_1.jpg", creado.fotoArchivo)
        assertTrue(repositorio.listar(2).datos().any { it.id == creado.id })
    }

    @Test
    fun `POST con datos invalidos responde 400 DATOS_INVALIDOS y no crea nada`() = runTest {
        val antes = repositorio.listar(2).datos().size

        val r = repositorio.crear(2, " ", "Hecho con retazos", 4500)

        assertEquals(ResultadoRemoto.ErrorServidor(400, "DATOS_INVALIDOS"), r)
        assertEquals(MensajesProducto.DATOS_INVALIDOS, r.mensajeDeError())
        assertEquals(antes, repositorio.listar(2).datos().size)
    }

    @Test
    fun `POST a una emprendedora que no existe responde 404`() = runTest {
        assertEquals(ResultadoRemoto.ErrorServidor(404, "NO_ENCONTRADO"), repositorio.crear(99, "Gorro", "Lana", 5000))
    }

    // ---- PUT ----

    @Test
    fun `PUT edita el producto y el cambio se ve en el GET`() = runTest {
        val original = repositorio.listar(1).datos().first()

        val editado = repositorio.editar(original.copy(nombre = "Chal grande", precio = 25000)).datos()

        assertEquals("Chal grande", editado.nombre)
        assertEquals(25000, editado.precio)
        assertEquals(original.emprendedoraId, editado.emprendedoraId)
        assertEquals(editado, repositorio.listar(1).datos().first { it.id == original.id })
    }

    @Test
    fun `PUT de un producto que no existe responde 404`() = runTest {
        val fantasma = Producto(999, 1, "Fantasma", "No existe", 1000)
        val r = repositorio.editar(fantasma)
        assertEquals(ResultadoRemoto.ErrorServidor(404, "NO_ENCONTRADO"), r)
        assertEquals(MensajesProducto.NO_EXISTE, r.mensajeDeError())
    }

    @Test
    fun `PUT con precio negativo responde 400 y deja el producto como estaba`() = runTest {
        val original = repositorio.listar(1).datos().first()

        val r = repositorio.editar(original.copy(precio = -5))

        assertEquals(ResultadoRemoto.ErrorServidor(400, "DATOS_INVALIDOS"), r)
        assertEquals(original, repositorio.listar(1).datos().first { it.id == original.id })
    }

    // ---- DELETE ----

    @Test
    fun `DELETE elimina el producto y ya no sale en el GET`() = runTest {
        val objetivo = repositorio.listar(1).datos().first()

        assertEquals(ResultadoRemoto.Exito(Unit), repositorio.eliminar(objetivo.id))

        assertTrue(repositorio.listar(1).datos().none { it.id == objetivo.id })
    }

    @Test
    fun `DELETE dos veces la segunda responde 404`() = runTest {        val id = repositorio.listar(1).datos().first().id
        repositorio.eliminar(id)

        assertEquals(ResultadoRemoto.ErrorServidor(404, "NO_ENCONTRADO"), repositorio.eliminar(id))
    }

    // ---- sin conexión y fallas del servidor ----

    @Test
    fun `sin conexion cada metodo responde SinConexion con mensaje claro`() = runTest {
        val sinRed = repositorioCon(UnknownHostException("sin red"))
        val producto = Producto(1, 1, "Chal", "Lana", 1000)

        val resultados = listOf(
            sinRed.listar(1),
            sinRed.crear(1, "Chal", "Lana", 1000),
            sinRed.editar(producto),
            sinRed.eliminar(1),
        )

        resultados.forEach {
            assertEquals(ResultadoRemoto.SinConexion, it)
            assertEquals(MensajesProducto.SIN_CONEXION, it.mensajeDeError())
        }
    }

    @Test
    fun `un timeout tambien es sin conexion`() = runTest {
        assertEquals(ResultadoRemoto.SinConexion, repositorioCon(SocketTimeoutException()).listar(1))
        assertEquals(ResultadoRemoto.SinConexion, repositorioCon(IOException()).eliminar(1))
    }

    @Test
    fun `un error 500 del servidor no cierra la app y da el mensaje de servidor`() = runTest {
        val r = repositorioCon(errorHttp(500, """{"codigo":"ERROR_INTERNO"}""")).listar(1)

        assertEquals(ResultadoRemoto.ErrorServidor(500, "ERROR_INTERNO"), r)
        assertEquals(MensajesProducto.SERVIDOR, r.mensajeDeError())
    }

    @Test
    fun `un 500 con cuerpo que no es JSON igual da ErrorServidor sin codigo`() = runTest {
        val r = repositorioCon(errorHttp(500, "<html>Bad gateway</html>")).listar(1)

        assertEquals(ResultadoRemoto.ErrorServidor(500, null), r)
    }

    @Test
    fun `una respuesta mal formada no se propaga como excepcion`() = runTest {
        val r = repositorioCon(IllegalStateException("JSON roto")).listar(1)

        assertEquals(MensajesProducto.SERVIDOR, r.mensajeDeError())
    }

    // ---- mensajes ----

    @Test
    fun `cada codigo HTTP tiene su mensaje y el exito no tiene`() {
        assertNull(ResultadoRemoto.Exito(Unit).mensajeDeError())
        assertEquals(MensajesProducto.SIN_SESION, ResultadoRemoto.ErrorServidor(401, null).mensajeDeError())
        assertEquals(MensajesProducto.SIN_PERMISO, ResultadoRemoto.ErrorServidor(403, null).mensajeDeError())
        assertEquals(MensajesProducto.NO_EXISTE, ResultadoRemoto.ErrorServidor(404, null).mensajeDeError())
        assertEquals(MensajesProducto.SERVIDOR, ResultadoRemoto.ErrorServidor(503, null).mensajeDeError())
    }
}