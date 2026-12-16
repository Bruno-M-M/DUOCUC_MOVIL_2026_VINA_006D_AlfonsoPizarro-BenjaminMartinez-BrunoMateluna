package com.fundaciontextil.ui.producto

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.fundaciontextil.MainDispatcherRule
import com.fundaciontextil.data.foto.AlmacenFotos
import com.fundaciontextil.data.model.Emprendedora
import com.fundaciontextil.data.model.EstadoCuenta
import com.fundaciontextil.data.model.Rol
import com.fundaciontextil.data.model.TipoProducto
import com.fundaciontextil.data.model.Usuario
import com.fundaciontextil.data.remote.MensajesProducto
import com.fundaciontextil.data.repository.NuevoProducto
import com.fundaciontextil.data.repository.ProductoPublicacionRepository
import com.fundaciontextil.data.repository.ResultadoPublicacion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Tarjeta 6.4: NuevoProductoViewModel con Turbine sobre el StateFlow de estados (patrón de la 5.3).
class NuevoProductoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repositorio = mockk<ProductoPublicacionRepository>()
    private val almacen = mockk<AlmacenFotos>(relaxed = true)

    private val marcela = Usuario(2, "Marcela Soto", "marcela@demo.cl", Rol.EMPRENDEDORA, EstadoCuenta.VALIDADA)
    private val admin = Usuario(1, "Admin", "admin@demo.cl", Rol.ADMINISTRADORA, EstadoCuenta.VALIDADA)
    private val lista = listOf(
        Emprendedora(1, "Marcela Soto", "Telar Verde", "Maipú"),
        Emprendedora(2, "Ana Rojas", "Retazos Ana", "Ñuñoa"),
    )

    private fun viewModel() = NuevoProductoViewModel(repositorio, almacen)

    // StateFlow conflaciona: en vez de contar emisiones, se espera la primera que cumpla la condición.
    private suspend fun ReceiveTurbine<NuevoProductoUiState>.esperar(
        condicion: (NuevoProductoUiState) -> Boolean,
    ): NuevoProductoUiState {
        while (true) {
            val estado = awaitItem()
            if (condicion(estado)) return estado
        }
    }

    private fun NuevoProductoViewModel.llenarFormulario() {
        alElegirTipo(TipoProducto.ROPA)
        alCambiarNombre("Chal grande")
        alCambiarDescripcion("Lana merino")
        alCambiarPrecio("25000")
    }

    // ---- cargar ----

    @Test
    fun `al abrir esta cargando y sin permiso`() = runTest {
        viewModel().estado.test {
            val inicial = awaitItem()
            assertTrue(inicial.cargando)
            assertFalse(inicial.puedePublicar)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `una emprendedora puede publicar y no ve la lista de emprendedoras`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        val vm = viewModel()

        vm.estado.test {
            awaitItem()
            vm.cargar()

            val listo = esperar { !it.cargando }
            assertTrue(listo.puedePublicar)
            assertFalse(listo.esAdmin)
            assertEquals(emptyList<Emprendedora>(), listo.emprendedoras)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `la administradora recibe la lista de emprendedoras para elegir`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns admin
        coEvery { repositorio.emprendedoras() } returns lista
        val vm = viewModel()

        vm.estado.test {
            awaitItem()
            vm.cargar()

            val listo = esperar { !it.cargando }
            assertTrue(listo.puedePublicar)
            assertTrue(listo.esAdmin)
            assertEquals(lista, listo.emprendedoras)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `sin permiso termina de cargar pero no puede publicar`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns null
        val vm = viewModel()

        vm.estado.test {
            awaitItem()
            vm.cargar()

            val listo = esperar { !it.cargando }
            assertFalse(listo.puedePublicar)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `una cuenta PENDIENTE ve el motivo en pantalla y no puede publicar`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela.copy(estado = EstadoCuenta.PENDIENTE)
        val vm = viewModel()

        vm.estado.test {
            awaitItem()
            vm.cargar()

            val listo = esperar { !it.cargando }
            assertFalse(listo.puedePublicar)
            assertTrue(listo.cuentaPendiente)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- formulario ----

    @Test
    fun `cada campo del formulario actualiza el estado y el precio solo acepta digitos`() = runTest {
        val vm = viewModel()

        vm.estado.test {
            awaitItem()

            vm.alCambiarNombre("Chal")
            assertEquals("Chal", awaitItem().nombre)

            vm.alCambiarDescripcion("Lana merino")
            assertEquals("Lana merino", awaitItem().descripcion)

            vm.alCambiarPrecio("12a3.5")
            assertEquals("1235", awaitItem().precio)

            vm.alElegirEmprendedora(2)
            assertEquals(2L, awaitItem().emprendedoraId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- publicar ----

    @Test
    fun `publicar con datos validos pasa por guardando y termina publicado`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.Publicado
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.estado.test {
            awaitItem()
            vm.publicar()

            val final = esperar { it.publicado }
            assertFalse(final.guardando)
            assertNull(final.mensaje)
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 1) {
            repositorio.publicar(NuevoProducto("Chal grande", "Lana merino", "25000", TipoProducto.ROPA, null), null)
        }
    }

    @Test
    fun `publicar con datos invalidos marca el intento y no llama al repositorio`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        val vm = viewModel()
        vm.cargar()
        vm.alCambiarNombre("ab")

        vm.estado.test {
            awaitItem()
            vm.publicar()

            val estado = awaitItem()
            assertEquals(CampoProducto.entries.toSet(), estado.tocados)
            assertFalse(estado.guardando)
            assertFalse(estado.publicado)
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 0) { repositorio.publicar(any(), any()) }
    }

    @Test
    fun `la administradora no publica hasta elegir una emprendedora`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns admin
        coEvery { repositorio.emprendedoras() } returns lista
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.Publicado
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.publicar()
        coVerify(exactly = 0) { repositorio.publicar(any(), any()) }

        vm.alElegirEmprendedora(2)
        vm.publicar()
        coVerify(exactly = 1) {
            repositorio.publicar(NuevoProducto("Chal grande", "Lana merino", "25000", TipoProducto.ROPA, 2L), null)
        }
        assertTrue(vm.estado.value.publicado)
    }

    @Test
    fun `publicar sin permiso no hace nada`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns null
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.publicar()

        coVerify(exactly = 0) { repositorio.publicar(any(), any()) }
        assertFalse(vm.estado.value.publicado)
    }

    // ---- caso de error ----

    @Test
    fun `si el servidor falla muestra su mensaje, deja de guardar y no publica`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.Fallo(MensajesProducto.SIN_CONEXION)
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.estado.test {
            awaitItem()
            vm.publicar()

            val conError = esperar { it.mensaje != null }
            assertEquals(MensajesProducto.SIN_CONEXION, conError.mensaje)
            assertFalse(conError.guardando)
            assertFalse(conError.publicado)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `mensajeMostrado borra el aviso y el formulario se conserva para reintentar`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.Fallo(MensajesProducto.SERVIDOR)
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()
        vm.publicar()

        vm.estado.test {
            assertEquals(MensajesProducto.SERVIDOR, awaitItem().mensaje)
            vm.mensajeMostrado()

            val despues = awaitItem()
            assertNull(despues.mensaje)
            assertEquals("Chal grande", despues.nombre)
            assertEquals("25000", despues.precio)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `una excepcion del repositorio no cierra la app y avisa que no se pudo publicar`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } throws IOException("se cayo la red")
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.estado.test {
            awaitItem()
            vm.publicar()

            val conError = esperar { it.mensaje != null }
            assertEquals("No se pudo publicar. Intenta de nuevo", conError.mensaje)
            assertFalse(conError.guardando)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `si el repositorio responde CuentaPendiente muestra el mensaje de cuenta pendiente`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.CuentaPendiente
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.publicar()

        assertEquals(MensajesProducto.CUENTA_PENDIENTE, vm.estado.value.mensaje)
        assertFalse(vm.estado.value.publicado)
    }

    @Test
    fun `si la cuenta no puede publicar ese producto lo dice`() = runTest {
        coEvery { repositorio.usuarioConPermiso() } returns marcela
        coEvery { repositorio.publicar(any(), any()) } returns ResultadoPublicacion.NoPermitido
        val vm = viewModel()
        vm.cargar()
        vm.llenarFormulario()

        vm.publicar()

        assertEquals("Tu cuenta no puede publicar este producto", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.publicado)
    }
}