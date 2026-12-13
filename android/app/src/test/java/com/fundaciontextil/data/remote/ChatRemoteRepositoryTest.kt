package com.fundaciontextil.data.remote

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ChatRemoteRepositoryTest {

    private val api: ApiService = mockk()
    private val chat = ChatRemoteRepository(api)

    private val conTelarVerde =
        ConversacionDto(50, 1, "Telar Verde", false, "Hola", "2026-12-10T15:30:00Z", 2)

    private fun error(codigoHttp: Int, codigo: String) = HttpException(
        Response.error<Any>(codigoHttp, """{"codigo":"$codigo"}""".toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun `abrir convierte la conversacion con su fecha`() = runTest {
        coEvery { api.abrirConversacion(AbrirConversacionDto(1)) } returns conTelarVerde

        val resultado = chat.abrir(1) as ResultadoRemoto.Exito

        assertEquals("Telar Verde", resultado.datos.contraparte)
        assertEquals(Instant.parse("2026-12-10T15:30:00Z"), resultado.datos.actualizadaEn)
        assertEquals(2L, resultado.datos.noLeidos)
    }

    @Test
    fun `la bandeja trae todas las conversaciones`() = runTest {
        coEvery { api.conversaciones() } returns listOf(conTelarVerde, conTelarVerde.copy(id = 51))

        val resultado = chat.bandeja() as ResultadoRemoto.Exito

        assertEquals(listOf(50L, 51L), resultado.datos.map { it.id })
    }

    @Test
    fun `los mensajes se piden despues del ultimo conocido`() = runTest {
        coEvery { api.mensajes(50, 7) } returns listOf(MensajeDto(8, "Hola", true, false, "2026-12-10T15:31:00Z"))

        val resultado = chat.mensajes(50, 7) as ResultadoRemoto.Exito

        assertEquals(8L, resultado.datos.single().id)
        assertTrue(resultado.datos.single().propio)
    }

    @Test
    fun `enviar manda el texto sin espacios sobrantes`() = runTest {
        coEvery { api.enviarMensaje(50, any()) } returns MensajeDto(9, "Hola", true, false, "2026-12-10T15:32:00Z")

        chat.enviar(50, "  Hola  ")

        coVerify { api.enviarMensaje(50, MensajePeticionDto("Hola")) }
    }

    @Test
    fun `marcar leida responde exito sin cuerpo`() = runTest {
        coEvery { api.marcarLeida(50) } returns Unit

        assertEquals(ResultadoRemoto.Exito(Unit), chat.marcarLeida(50))
    }

    @Test
    fun `los errores se traducen a mensajes claros`() = runTest {
        coEvery { api.conversaciones() } throws IOException("sin red")
        assertEquals(MensajesChat.SIN_CONEXION, chat.bandeja().mensajeDeChat())

        coEvery { api.mensajes(50, 0) } throws error(403, "PROHIBIDO")
        assertEquals(MensajesChat.SIN_PERMISO, chat.mensajes(50).mensajeDeChat())

        coEvery { api.abrirConversacion(any()) } throws error(404, "NO_ENCONTRADO")
        assertEquals(MensajesChat.NO_EXISTE, chat.abrir(9).mensajeDeChat())

        coEvery { api.enviarMensaje(50, any()) } throws error(400, "DATOS_INVALIDOS")
        assertEquals(MensajesChat.DATOS_INVALIDOS, chat.enviar(50, "x").mensajeDeChat())

        coEvery { api.marcarLeida(50) } throws error(401, "NO_AUTENTICADO")
        assertEquals(MensajesChat.SIN_SESION, chat.marcarLeida(50).mensajeDeChat())

        coEvery { api.conversaciones() } throws error(500, "ERROR_INTERNO")
        assertEquals(MensajesChat.SERVIDOR, chat.bandeja().mensajeDeChat())
    }

    @Test
    fun `una fecha mal formada no cierra la app`() = runTest {
        coEvery { api.conversaciones() } returns listOf(conTelarVerde.copy(actualizadaEn = "ayer"))

        assertEquals(ResultadoRemoto.ErrorServidor(200, "RESPUESTA_INVALIDA"), chat.bandeja())
    }
}
