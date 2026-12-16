package com.fundaciontextil.data.repository

import com.fundaciontextil.data.foto.AlmacenFotos
import com.fundaciontextil.data.local.EmprendedoraEntity
import com.fundaciontextil.data.local.PublicacionDao
import com.fundaciontextil.data.local.SolicitudEmprendedoraDao
import com.fundaciontextil.data.model.EstadoCuenta
import com.fundaciontextil.data.model.Producto
import com.fundaciontextil.data.model.Rol
import com.fundaciontextil.data.model.TipoProducto
import com.fundaciontextil.data.model.Usuario
import com.fundaciontextil.data.remote.MensajesProducto
import com.fundaciontextil.data.remote.ProductoRemoteRepository
import com.fundaciontextil.data.remote.ResultadoRemoto
import io.mockk.MockKMatcherScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Tarjeta 6.4: repositorio de productos con MockK (mismo patrón de la 5.3), incluido el caso de error.
class ProductoPublicacionRepositoryTest {

    private val dao = mockk<PublicacionDao>()
    private val solicitudes = mockk<SolicitudEmprendedoraDao>()
    private val almacen = mockk<AlmacenFotos>()
    private val sesion = mockk<SesionRepository>()
    private val remoto = mockk<ProductoRemoteRepository>()
    private val repositorio = ProductoPublicacionRepository(dao, solicitudes, almacen, sesion, remoto)

    private val admin = Usuario(1, "Admin", "admin@demo.cl", Rol.ADMINISTRADORA, EstadoCuenta.VALIDADA)
    private val marcela = Usuario(2, "Marcela Soto", "marcela@demo.cl", Rol.EMPRENDEDORA, EstadoCuenta.VALIDADA)
    private val cliente = Usuario(3, "Camila Rojas", "camila@demo.cl", Rol.CLIENTE, EstadoCuenta.VALIDADA)

    private val fichaMarcela = EmprendedoraEntity(1, "Marcela Soto", "Telar Verde", "Maipú", usuarioId = 2)
    private val fichaAna = EmprendedoraEntity(2, "Ana Rojas", "Retazos Ana", "Ñuñoa")

    private val datos = NuevoProducto("  Chal grande ", " Lana merino ", "25000", TipoProducto.ROPA, null)
    private val pendiente = File("pend_1.jpg")
    private val creado = Producto(7, 1, "Chal grande", "Lana merino", 25000, "foto_1.jpg")

    // Deja a Marcela con sesión, con su ficha de emprendedora y con la foto ya confirmada.
    private fun marcelaListaParaPublicar() {
        coEvery { sesion.usuarioActual() } returns marcela
        coEvery { dao.emprendedoraDeUsuario(2) } returns fichaMarcela
        coEvery { almacen.confirmar(any()) } returns "foto_1.jpg"
        coEvery { almacen.borrar(any()) } returns Unit
    }

    private suspend fun MockKMatcherScope.unCrear() = remoto.crear(any(), any(), any(), any(), any())

    // ---- quién puede publicar ----

    @Test
    fun `usuarioConPermiso entrega a la emprendedora y no al cliente ni a nadie sin sesion`() = runTest {
        coEvery { sesion.usuarioActual() } returns marcela
        assertEquals(marcela, repositorio.usuarioConPermiso())

        coEvery { sesion.usuarioActual() } returns cliente
        assertNull(repositorio.usuarioConPermiso())

        coEvery { sesion.usuarioActual() } returns null
        assertNull(repositorio.usuarioConPermiso())
    }

    @Test
    fun `sin sesion no publica y no llama al servidor`() = runTest {
        coEvery { sesion.usuarioActual() } returns null

        assertEquals(ResultadoPublicacion.SinSesion, repositorio.publicar(datos, null))

        coVerify(exactly = 0) { unCrear() }
    }

    @Test
    fun `un cliente no puede publicar`() = runTest {
        coEvery { sesion.usuarioActual() } returns cliente

        assertEquals(ResultadoPublicacion.NoPermitido, repositorio.publicar(datos, null))

        coVerify(exactly = 0) { unCrear() }
    }

    @Test
    fun `datos invalidos dan Invalido y no confirman la foto ni llaman al servidor`() = runTest {
        coEvery { sesion.usuarioActual() } returns marcela

        val resultado = repositorio.publicar(datos.copy(nombre = "ab"), pendiente)

        assertEquals(ResultadoPublicacion.Invalido, resultado)
        coVerify(exactly = 0) { almacen.confirmar(any()) }
        coVerify(exactly = 0) { unCrear() }
    }

    @Test
    fun `la administradora sin elegir emprendedora da SinEmprendedora`() = runTest {
        coEvery { sesion.usuarioActual() } returns admin

        assertEquals(ResultadoPublicacion.SinEmprendedora, repositorio.publicar(datos, null))

        coVerify(exactly = 0) { unCrear() }
    }

    // ---- publicar bien ----

    @Test
    fun `la emprendedora publica en su propio catalogo con los datos limpios y su foto`() = runTest {
        marcelaListaParaPublicar()
        coEvery { remoto.crear(1, "Chal grande", "Lana merino", 25000, "foto_1.jpg") } returns ResultadoRemoto.Exito(creado)

        val resultado = repositorio.publicar(datos, pendiente)

        assertEquals(ResultadoPublicacion.Publicado, resultado)
        coVerify(exactly = 1) { remoto.crear(1, "Chal grande", "Lana merino", 25000, "foto_1.jpg") }
        coVerify(exactly = 0) { almacen.borrar(any()) }
    }

    @Test
    fun `publicar sin foto manda fotoArchivo nulo y no toca el almacen`() = runTest {
        marcelaListaParaPublicar()
        coEvery { remoto.crear(1, "Chal grande", "Lana merino", 25000, null) } returns ResultadoRemoto.Exito(creado.copy(fotoArchivo = null))

        assertEquals(ResultadoPublicacion.Publicado, repositorio.publicar(datos, null))

        coVerify(exactly = 0) { almacen.confirmar(any()) }
        coVerify(exactly = 1) { remoto.crear(1, "Chal grande", "Lana merino", 25000, null) }
    }

    @Test
    fun `la administradora publica en la emprendedora que eligio`() = runTest {
        coEvery { sesion.usuarioActual() } returns admin
        coEvery { dao.emprendedoraPorId(2) } returns fichaAna
        coEvery { remoto.crear(2, "Chal grande", "Lana merino", 25000, null) } returns ResultadoRemoto.Exito(creado.copy(emprendedoraId = 2))

        val resultado = repositorio.publicar(datos.copy(emprendedoraId = 2), null)

        assertEquals(ResultadoPublicacion.Publicado, resultado)
        coVerify(exactly = 1) { remoto.crear(2, "Chal grande", "Lana merino", 25000, null) }
    }

    @Test
    fun `la emprendedora sin ficha propia se crea una con los datos de su cuenta`() = runTest {
        coEvery { sesion.usuarioActual() } returns marcela
        coEvery { dao.emprendedoraDeUsuario(2) } returns null
        coEvery { solicitudes.buscarPorUsuario(2) } returns null
        coEvery { dao.insertarEmprendedora(any()) } returns 9L
        coEvery { remoto.crear(9, "Chal grande", "Lana merino", 25000, null) } returns ResultadoRemoto.Exito(creado.copy(emprendedoraId = 9))

        assertEquals(ResultadoPublicacion.Publicado, repositorio.publicar(datos, null))

        coVerify(exactly = 1) { dao.insertarEmprendedora(match { it.nombre == "Marcela Soto" && it.usuarioId == 2L }) }
    }

    // ---- tarjeta: nombre repetido y cuenta PENDIENTE ----

    @Test
    fun `una emprendedora nueva con el mismo nombre no se queda con el catalogo de otra`() = runTest {
        val anaNueva = Usuario(5, "Ana Rojas", "ana.nueva@demo.cl", Rol.EMPRENDEDORA, EstadoCuenta.VALIDADA)
        coEvery { sesion.usuarioActual() } returns anaNueva
        coEvery { dao.emprendedoraDeUsuario(5) } returns null
        coEvery { solicitudes.buscarPorUsuario(5) } returns null
        coEvery { dao.insertarEmprendedora(any()) } returns 10L
        coEvery { remoto.crear(10, "Chal grande", "Lana merino", 25000, null) } returns
                ResultadoRemoto.Exito(creado.copy(emprendedoraId = 10))

        assertEquals(ResultadoPublicacion.Publicado, repositorio.publicar(datos, null))

        // Se crea una ficha propia ligada a su id y nunca se publica en la ficha 2 (la de la otra Ana).
        coVerify(exactly = 1) { dao.insertarEmprendedora(match { it.usuarioId == 5L }) }
        coVerify(exactly = 0) { remoto.crear(fichaAna.id, any(), any(), any(), any()) }
    }

    @Test
    fun `una emprendedora sin ficha propia no gestiona el catalogo de otra con su mismo nombre`() = runTest {
        val anaNueva = Usuario(5, "Ana Rojas", "ana.nueva@demo.cl", Rol.EMPRENDEDORA, EstadoCuenta.VALIDADA)
        coEvery { sesion.usuarioActual() } returns anaNueva
        coEvery { dao.emprendedoraDeUsuario(5) } returns null

        assertFalse(repositorio.puedeGestionar(fichaAna.id))
    }

    @Test
    fun `una cuenta PENDIENTE no puede publicar y no toca ficha, foto ni servidor`() = runTest {
        coEvery { sesion.usuarioActual() } returns marcela.copy(estado = EstadoCuenta.PENDIENTE)

        assertEquals(ResultadoPublicacion.CuentaPendiente, repositorio.publicar(datos, pendiente))

        coVerify(exactly = 0) { unCrear() }
        coVerify(exactly = 0) { dao.insertarEmprendedora(any()) }
        coVerify(exactly = 0) { almacen.confirmar(any()) }
    }

    // ---- caso de error: el servidor no guarda el producto ----

    @Test
    fun `sin conexion da Fallo con el mensaje claro y borra la foto confirmada`() = runTest {
        marcelaListaParaPublicar()
        coEvery { unCrear() } returns ResultadoRemoto.SinConexion

        val resultado = repositorio.publicar(datos, pendiente)

        assertEquals(ResultadoPublicacion.Fallo(MensajesProducto.SIN_CONEXION), resultado)
        coVerify(exactly = 1) { almacen.borrar("foto_1.jpg") }
    }

    @Test
    fun `un 404 del servidor avisa que el emprendimiento no esta registrado`() = runTest {
        marcelaListaParaPublicar()
        coEvery { unCrear() } returns ResultadoRemoto.ErrorServidor(404, "NO_ENCONTRADO")

        val resultado = repositorio.publicar(datos, pendiente)

        assertEquals(ResultadoPublicacion.Fallo(MensajesProducto.EMPRENDEDORA_NO_REGISTRADA), resultado)
        coVerify(exactly = 1) { almacen.borrar("foto_1.jpg") }
    }

    @Test
    fun `un 400 y un 500 dan cada uno su mensaje`() = runTest {
        marcelaListaParaPublicar()

        coEvery { unCrear() } returns ResultadoRemoto.ErrorServidor(400, "DATOS_INVALIDOS")
        assertEquals(ResultadoPublicacion.Fallo(MensajesProducto.DATOS_INVALIDOS), repositorio.publicar(datos, null))

        coEvery { unCrear() } returns ResultadoRemoto.ErrorServidor(500, "ERROR_INTERNO")
        assertEquals(ResultadoPublicacion.Fallo(MensajesProducto.SERVIDOR), repositorio.publicar(datos, null))
    }

    @Test
    fun `si el repositorio remoto lanza una excepcion se borra la foto y la excepcion sigue su camino`() = runTest {
        marcelaListaParaPublicar()
        coEvery { unCrear() } throws IOException("se cayo la red")

        val error = runCatching { repositorio.publicar(datos, pendiente) }.exceptionOrNull()

        assertTrue(error is IOException)
        coVerify(exactly = 1) { almacen.borrar("foto_1.jpg") }
    }

    // ---- quién puede editar y eliminar ----

    @Test
    fun `puedeGestionar la administradora siempre, la duena de ese catalogo y nadie mas`() = runTest {
        coEvery { dao.emprendedoraDeUsuario(2) } returns fichaMarcela

        coEvery { sesion.usuarioActual() } returns admin
        assertTrue(repositorio.puedeGestionar(2))

        coEvery { sesion.usuarioActual() } returns marcela
        assertTrue(repositorio.puedeGestionar(1))
        assertFalse(repositorio.puedeGestionar(2))

        coEvery { sesion.usuarioActual() } returns cliente
        assertFalse(repositorio.puedeGestionar(1))

        coEvery { sesion.usuarioActual() } returns null
        assertFalse(repositorio.puedeGestionar(1))
    }
}