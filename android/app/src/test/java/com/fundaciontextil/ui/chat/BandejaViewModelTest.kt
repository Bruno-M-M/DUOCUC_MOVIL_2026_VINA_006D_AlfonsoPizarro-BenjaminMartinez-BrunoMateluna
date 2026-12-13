package com.fundaciontextil.ui.chat

import com.fundaciontextil.MainDispatcherRule
import com.fundaciontextil.data.remote.ApiService
import com.fundaciontextil.data.remote.ChatRemoteRepository
import com.fundaciontextil.data.remote.ConversacionDto
import com.fundaciontextil.data.remote.MensajesChat
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BandejaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api: ApiService = mockk()
    private val viewModel = BandejaViewModel(ChatRemoteRepository(api))

    private val conTelarVerde = ConversacionDto(50, 1, "Telar Verde", false, "Hola", "2026-12-10T15:30:00Z", 2)

    @Test
    fun `empieza cargando`() {
        assertEquals(BandejaUiState.Cargando, viewModel.uiState.value)
    }

    @Test
    fun `muestra las conversaciones del servidor`() {
        coEvery { api.conversaciones() } returns listOf(conTelarVerde)

        viewModel.cargar()

        val estado = viewModel.uiState.value as BandejaUiState.ConConversaciones
        assertEquals("Telar Verde", estado.conversaciones.single().contraparte)
        assertEquals(2L, estado.conversaciones.single().noLeidos)
    }

    @Test
    fun `sin conversaciones la bandeja queda vacia`() {
        coEvery { api.conversaciones() } returns emptyList()

        viewModel.cargar()

        assertEquals(BandejaUiState.Vacia, viewModel.uiState.value)
    }

    @Test
    fun `sin conexion al abrir muestra el error y al reintentar se recupera`() {
        coEvery { api.conversaciones() } throws IOException("sin red")
        viewModel.cargar()
        assertEquals(BandejaUiState.Error(MensajesChat.SIN_CONEXION), viewModel.uiState.value)

        coEvery { api.conversaciones() } returns listOf(conTelarVerde)
        viewModel.reintentar()

        assertTrue(viewModel.uiState.value is BandejaUiState.ConConversaciones)
    }

    @Test
    fun `si una actualizacion falla se mantiene la lista que ya estaba`() {
        coEvery { api.conversaciones() } returns listOf(conTelarVerde)
        viewModel.cargar()

        coEvery { api.conversaciones() } throws IOException("sin red")
        viewModel.cargar()

        assertTrue(viewModel.uiState.value is BandejaUiState.ConConversaciones)
    }
}
