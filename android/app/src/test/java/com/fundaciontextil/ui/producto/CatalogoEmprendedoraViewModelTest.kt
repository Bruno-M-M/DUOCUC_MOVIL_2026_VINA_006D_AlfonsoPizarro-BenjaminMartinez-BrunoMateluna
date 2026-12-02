package com.fundaciontextil.ui.producto

import app.cash.turbine.test
import com.fundaciontextil.MainDispatcherRule
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.repository.CatalogoRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class CatalogoEmprendedoraViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio: CatalogoRepository = mockk()
    private val bufanda = Producto(1, 7, "Bufanda", "Lana de oveja", 12000)

    @Test
    fun `mientras no llegan datos esta cargando y luego muestra los productos`() = runTest {
        val emisor = MutableSharedFlow<List<Producto>>()
        every { repositorio.productosDe(7) } returns emisor

        CatalogoEmprendedoraViewModel(repositorio, 7).uiState.test {
            assertEquals(CatalogoUiState.Cargando, awaitItem())
            emisor.emit(listOf(bufanda))
            assertEquals(CatalogoUiState.ConProductos(listOf(bufanda)), awaitItem())
        }
    }

    @Test
    fun `una lista vacia es Vacio y no Cargando`() {
        every { repositorio.productosDe(7) } returns flowOf(emptyList())
        assertEquals(CatalogoUiState.Vacio, CatalogoEmprendedoraViewModel(repositorio, 7).uiState.value)
    }

    @Test
    fun `si falla muestra el error y al reintentar se recupera`() {
        every { repositorio.productosDe(7) } returns flow { throw IOException("fallo") }
        val viewModel = CatalogoEmprendedoraViewModel(repositorio, 7)
        assertEquals(
            CatalogoUiState.Error(CatalogoEmprendedoraViewModel.MENSAJE_ERROR),
            viewModel.uiState.value,
        )

        every { repositorio.productosDe(7) } returns flowOf(listOf(bufanda))
        viewModel.cargar()
        assertEquals(CatalogoUiState.ConProductos(listOf(bufanda)), viewModel.uiState.value)
    }
}