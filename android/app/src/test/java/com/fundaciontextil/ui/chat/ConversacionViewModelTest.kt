package com.fundaciontextil.ui.chat

import com.fundaciontextil.MainDispatcherRule
import com.fundaciontextil.data.remote.AbrirConversacionDto
import com.fundaciontextil.data.remote.ApiService
import com.fundaciontextil.data.remote.ChatRemoteRepository
import com.fundaciontextil.data.remote.ConversacionDto
import com.fundaciontextil.data.remote.MensajeDto
import com.fundaciontextil.data.remote.MensajePeticionDto
import com.fundaciontextil.data.remote.MensajesChat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ConversacionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api: ApiService = mockk(relaxUnitFun = true)
    private val chat = ChatRemoteRepository(api)
    private val ahora = Instant.parse("2026-12-10T15:30:00Z")

    private fun mensaje(id: Long, texto: String, propio: Boolean) =
        MensajeDto(id, texto, propio, false, "2026-12-10T15:3${id % 10}:00Z")

    private fun porId(mensajeInicial: String = "") =
        ConversacionViewModel(chat, DestinoChat.PorId(50, "Telar Verde"), mensajeInicial) { ahora }

    private fun textos(vm: ConversacionViewModel) = vm.uiState.value.mensajes.map { it.texto }

    @Test
    fun `al abrir por id carga los mensajes y marca leidos los de la otra persona`() {
        coEvery { api.mensajes(50, 0) } returns listOf(mensaje(1, "Hola", true), mensaje(2, "¡Hola!", false))

        val vm = porId()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("Telar Verde", vm.uiState.value.titulo)
        assertEquals(listOf("Hola", "¡Hola!"), textos(vm))
        coVerify { api.marcarLeida(50) }
    }

    @Test
    fun `si solo hay mensajes propios no se marca nada como leido`() {
        coEvery { api.mensajes(50, 0) } returns listOf(mensaje(1, "Hola", true))

        porId()

        coVerify(exactly = 0) { api.marcarLeida(any()) }
    }

    @Test
    fun `desde la ficha abre la conversacion y usa el nombre del emprendimiento`() {
        coEvery { api.abrirConversacion(AbrirConversacionDto(1)) } returns
            ConversacionDto(50, 1, "Telar Verde", false, null, "2026-12-10T15:30:00Z", 0)
        coEvery { api.mensajes(50, 0) } returns emptyList()

        val vm = ConversacionViewModel(chat, DestinoChat.ConEmprendedora(1)) { ahora }

        assertEquals("Telar Verde", vm.uiState.value.titulo)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun `si la emprendedora no esta disponible muestra el error`() {
        coEvery { api.abrirConversacion(any()) } throws HttpException(
            Response.error<Any>(404, """{"codigo":"NO_ENCONTRADO"}""".toResponseBody("application/json".toMediaType())),
        )

        val vm = ConversacionViewModel(chat, DestinoChat.ConEmprendedora(9)) { ahora }

        assertEquals(MensajesChat.NO_EXISTE, vm.uiState.value.error)
        assertFalse(vm.uiState.value.puedeEnviar)
    }

    @Test
    fun `actualizar pide solo los mensajes nuevos y no repite los que ya estan`() {
        coEvery { api.mensajes(50, 0) } returns listOf(mensaje(1, "Hola", true))
        val vm = porId()

        coEvery { api.mensajes(50, 1) } returns listOf(mensaje(1, "Hola", true), mensaje(2, "¿Qué necesitas?", false))
        vm.actualizar()

        assertEquals(listOf("Hola", "¿Qué necesitas?"), textos(vm))
    }

    @Test
    fun `enviar muestra el mensaje al tiro y lo confirma con el servidor`() {
        coEvery { api.mensajes(50, 0) } returns emptyList()
        coEvery { api.enviarMensaje(50, MensajePeticionDto("Hola")) } returns mensaje(3, "Hola", true)
        val vm = porId()

        vm.cambiarBorrador("  Hola ")
        vm.enviar()

        val enviado = vm.uiState.value.mensajes.single()
        assertEquals(EstadoEnvio.ENVIADO, enviado.estado)
        assertEquals(3L, enviado.idServidor)
        assertEquals("", vm.uiState.value.borrador)
    }

    @Test
    fun `si el envio falla queda marcado y se puede reintentar`() {
        coEvery { api.mensajes(50, 0) } returns emptyList()
        coEvery { api.enviarMensaje(50, any()) } throws IOException("sin red")
        val vm = porId()

        vm.cambiarBorrador("Hola")
        vm.enviar()

        val fallido = vm.uiState.value.mensajes.single()
        assertEquals(EstadoEnvio.FALLIDO, fallido.estado)
        assertEquals(MensajesChat.SIN_CONEXION, vm.uiState.value.aviso)

        coEvery { api.enviarMensaje(50, any()) } returns mensaje(4, "Hola", true)
        vm.reintentar(fallido.clave)

        assertEquals(EstadoEnvio.ENVIADO, vm.uiState.value.mensajes.single().estado)
        assertNull(vm.uiState.value.aviso)
    }

    @Test
    fun `un borrador vacio no se envia`() {
        coEvery { api.mensajes(50, 0) } returns emptyList()
        val vm = porId()

        vm.cambiarBorrador("   ")
        vm.enviar()

        assertTrue(vm.uiState.value.mensajes.isEmpty())
        coVerify(exactly = 0) { api.enviarMensaje(any(), any()) }
    }

    @Test
    fun `el borrador no pasa de 1000 caracteres`() {
        coEvery { api.mensajes(50, 0) } returns emptyList()
        val vm = porId()

        vm.cambiarBorrador("a".repeat(1500))

        assertEquals(LARGO_MAXIMO_MENSAJE, vm.uiState.value.borrador.length)
    }

    @Test
    fun `el mensaje predefinido queda listo en el borrador`() {
        coEvery { api.mensajes(50, 0) } returns emptyList()

        val vm = porId(mensajeInicial = "Hola, me interesa el chal teñido")

        assertEquals("Hola, me interesa el chal teñido", vm.uiState.value.borrador)
        assertTrue(vm.uiState.value.puedeEnviar)
    }

    @Test
    fun `si falla la actualizacion se avisa sin borrar los mensajes`() {
        coEvery { api.mensajes(50, 0) } returns listOf(mensaje(1, "Hola", true))
        val vm = porId()

        coEvery { api.mensajes(50, 1) } throws IOException("sin red")
        vm.actualizar()

        assertEquals(MensajesChat.SIN_CONEXION, vm.uiState.value.aviso)
        assertEquals(listOf("Hola"), textos(vm))
    }
}
