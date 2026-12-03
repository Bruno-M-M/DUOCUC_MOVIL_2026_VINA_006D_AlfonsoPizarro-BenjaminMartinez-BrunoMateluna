package com.fundaciontextil.ui.producto

import com.fundaciontextil.MainDispatcherRule
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.remote.AlmacenCuentasEnMemoria
import com.fundaciontextil.data.remote.ApiService
import com.fundaciontextil.data.remote.MensajesProducto
import com.fundaciontextil.data.remote.ProductoDto
import com.fundaciontextil.data.remote.ProductoRemoteRepository
import com.fundaciontextil.data.remote.ServidorFalso
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CatalogoEmprendedoraViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val servidor = ServidorFalso(0L, AlmacenCuentasEnMemoria(), Dispatchers.Unconfined)

    private fun viewModel(puedeGestionar: Boolean = true, emprendedoraId: Long = 1) =
        CatalogoEmprendedoraViewModel(ProductoRemoteRepository(servidor), emprendedoraId) { puedeGestionar }

    private fun productos(vm: CatalogoEmprendedoraViewModel) =
        (vm.uiState.value as CatalogoUiState.ConProductos).productos

    @Test
    fun `al abrir hace GET y muestra los productos de la emprendedora`() {
        val vm = viewModel()
        assertEquals(listOf(1L, 2L), productos(vm).map { it.id })
    }

    @Test
    fun `una emprendedora sin productos es Vacio`() {
        assertEquals(CatalogoUiState.Vacio, viewModel(emprendedoraId = 99).uiState.value)
    }

    @Test
    fun `sin conexion muestra el mensaje claro y al reintentar se recupera`() {
        val api = mockk<ApiService>()
        coEvery { api.productosDe(7) } throws IOException("sin red")
        coEvery { api.emprendedoras() } returns emptyList()
        val vm = CatalogoEmprendedoraViewModel(ProductoRemoteRepository(api), 7)
        assertEquals(CatalogoUiState.Error(MensajesProducto.SIN_CONEXION), vm.uiState.value)

        coEvery { api.productosDe(7) } returns listOf(ProductoDto(1, 7, "Bufanda", "Lana de oveja", 12000))
        vm.cargar()

        assertEquals(1, productos(vm).size)
    }

    @Test
    fun `un error del servidor muestra su mensaje`() {
        val api = mockk<ApiService>()
        coEvery { api.productosDe(7) } throws IllegalStateException("JSON roto")
        val vm = CatalogoEmprendedoraViewModel(ProductoRemoteRepository(api), 7)
        assertEquals(CatalogoUiState.Error(MensajesProducto.SERVIDOR), vm.uiState.value)
    }

    @Test
    fun `solo quien gestiona el catalogo puede editar o eliminar`() {
        assertTrue(viewModel(puedeGestionar = true).puedeGestionar.value)

        val visita = viewModel(puedeGestionar = false)
        assertFalse(visita.puedeGestionar.value)
        val antes = productos(visita)
        visita.eliminar(antes.first())
        visita.editar(antes.first(), "Otro nombre", "Otra descripcion", "1000")
        assertEquals(antes, productos(visita))
        assertEquals(antes, productos(viewModel(puedeGestionar = true)))
    }

    @Test
    fun `editar hace PUT y la tarjeta cambia`() {
        val vm = viewModel()
        val original = productos(vm).first()

        vm.editar(original, "  Chal grande ", "Lana merino", "25000")

        val editado = productos(vm).first { it.id == original.id }
        assertEquals(Producto(original.id, 1, "Chal grande", "Lana merino", 25000, original.fotoArchivo), editado)
        assertTrue(vm.edicion.value.terminada)
        vm.edicionCerrada()
        assertEquals(EdicionUiState(), vm.edicion.value)
    }

    @Test
    fun `editar con datos invalidos no llama al servidor y avisa`() {
        val vm = viewModel()
        val original = productos(vm).first()

        vm.editar(original, "ab", "Lana merino", "25000")

        assertEquals("Escribe al menos 3 caracteres", vm.edicion.value.error)
        assertEquals(original, productos(vm).first())
    }

    @Test
    fun `si el PUT falla sin conexion la lista queda igual y el cuadro muestra el error`() {
        val api = mockk<ApiService>()
        val dto = ProductoDto(1, 7, "Bufanda", "Lana de oveja", 12000)
        coEvery { api.productosDe(7) } returns listOf(dto)
        coEvery { api.editarProducto(any(), any()) } throws IOException("sin red")
        val vm = CatalogoEmprendedoraViewModel(ProductoRemoteRepository(api), 7) { true }

        vm.editar(productos(vm).first(), "Bufanda larga", "Lana de oveja", "13000")

        assertEquals(MensajesProducto.SIN_CONEXION, vm.edicion.value.error)
        assertFalse(vm.edicion.value.terminada)
        assertEquals("Bufanda", productos(vm).first().nombre)
    }

    @Test
    fun `eliminar hace DELETE y el producto desaparece`() {
        val vm = viewModel()
        val objetivo = productos(vm).first()

        vm.eliminar(objetivo)

        assertEquals(listOf(2L), productos(vm).map { it.id })
        assertEquals(1, viewModel().let { productos(it).size })
    }

    @Test
    fun `eliminar el ultimo producto deja el catalogo Vacio`() {
        val vm = viewModel()
        productos(vm).forEach(vm::eliminar)
        assertEquals(CatalogoUiState.Vacio, vm.uiState.value)
    }

    @Test
    fun `eliminar sin conexion deja la lista y avisa con un mensaje`() {
        val api = mockk<ApiService>()
        coEvery { api.productosDe(7) } returns listOf(ProductoDto(1, 7, "Bufanda", "Lana de oveja", 12000))
        coEvery { api.eliminarProducto(any()) } throws IOException("sin red")
        val vm = CatalogoEmprendedoraViewModel(ProductoRemoteRepository(api), 7) { true }

        vm.eliminar(productos(vm).first())

        assertEquals(1, productos(vm).size)
        assertEquals(MensajesProducto.SIN_CONEXION, vm.mensaje.value)
        vm.mensajeMostrado()
        assertNull(vm.mensaje.value)
    }
}