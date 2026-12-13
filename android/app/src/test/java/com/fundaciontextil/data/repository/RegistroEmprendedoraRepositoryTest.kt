package com.fundaciontextil.data.repository

import com.fundaciontextil.data.model.Emprendimiento
import com.fundaciontextil.data.model.EstadoCuenta
import com.fundaciontextil.data.model.ResultadoRegistro
import com.fundaciontextil.data.model.Rol
import com.fundaciontextil.data.remote.ApiService
import com.fundaciontextil.data.remote.FichaCreadaDto
import com.fundaciontextil.data.remote.FichaEmprendedoraDto
import com.fundaciontextil.data.remote.FichaRemoteRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

class RegistroEmprendedoraRepositoryTest {

    private val dao = DaoFalso()
    private val solicitudes = SolicitudEmprendedoraDaoFalso()
    private val usuarios = UsuarioRepositoryLocal(dao, Dispatchers.Unconfined)
    private val repositorio = RegistroEmprendedoraRepository(
        SesionRepository(usuarios, AlmacenSesionEnMemoria()),
        solicitudes,
    )

    private val telarVerde = Emprendimiento(
        nombreComercial = "  Telar Verde ",
        region = "Valparaíso",
        comuna = "Viña del Mar",
        categorias = setOf("Reparación y arreglos", "Teñido natural"),
    )

    private suspend fun registrarMarta(emprendimiento: Emprendimiento = telarVerde) =
        repositorio.registrar("Marta Soto", "marta@demo.cl", "12.345.678-5", "telar2030", emprendimiento)

    @Test
    fun `la cuenta queda como emprendedora pendiente de validacion`() = runTest {
        val resultado = registrarMarta()

        assertTrue(resultado is ResultadoRegistro.Exito)
        assertEquals(Rol.EMPRENDEDORA, dao.filas.single().rol)
        assertEquals(EstadoCuenta.PENDIENTE, dao.filas.single().estado)
    }

    @Test
    fun `se guarda el emprendimiento ligado a la cuenta`() = runTest {
        registrarMarta()

        val solicitud = solicitudes.buscarPorUsuario(dao.filas.single().id)!!
        assertEquals("Telar Verde", solicitud.nombreComercial)
        assertEquals("Viña del Mar", solicitud.comuna)
        assertEquals(setOf("Reparación y arreglos", "Teñido natural"), setOf(solicitud.categoria1, solicitud.categoria2))
    }

    @Test
    fun `la ubicacion del emprendimiento tambien queda en el perfil`() = runTest {
        registrarMarta()

        assertEquals("Valparaíso", dao.filas.single().region)
        assertEquals("Viña del Mar", dao.filas.single().comuna)
    }

    @Test
    fun `con una sola categoria la segunda queda vacia`() = runTest {
        registrarMarta(telarVerde.copy(categorias = setOf("Supra reciclaje")))

        val solicitud = solicitudes.filas.single()
        assertEquals("Supra reciclaje", solicitud.categoria1)
        assertNull(solicitud.categoria2)
    }

    @Test
    fun `si el correo ya existe no se guarda el emprendimiento`() = runTest {
        usuarios.registrar("Otra", "marta@demo.cl", "11.111.111-1", "telar2030", Rol.CLIENTE)

        val resultado = registrarMarta()

        assertEquals(ResultadoRegistro.CorreoYaRegistrado, resultado)
        assertTrue(solicitudes.filas.isEmpty())
    }

    private val api: ApiService = mockk()
    private val conServidor = RegistroEmprendedoraRepository(
        SesionRepository(usuarios, AlmacenSesionEnMemoria()),
        solicitudes,
        FichaRemoteRepository(api),
    )

    private suspend fun registrarMartaConServidor() =
        conServidor.registrar("Marta Soto", "marta@demo.cl", "12.345.678-5", "telar2030", telarVerde)

    private fun errorDelServidor(codigoHttp: Int, codigo: String) = HttpException(
        Response.error<Any>(codigoHttp, """{"codigo":"$codigo"}""".toResponseBody("application/json".toMediaType())),
    )

    @Test
    fun `la ficha se envia al servidor sin espacios sobrantes`() = runTest {
        coEvery { api.enviarFicha(any()) } returns FichaCreadaDto(4)

        val resultado = registrarMartaConServidor()

        assertTrue(resultado is ResultadoRegistro.Exito)
        coVerify {
            api.enviarFicha(
                FichaEmprendedoraDto(
                    emprendimiento = "Telar Verde",
                    region = "Valparaíso",
                    comuna = "Viña del Mar",
                    categorias = listOf("Reparación y arreglos", "Teñido natural"),
                ),
            )
        }
    }

    @Test
    fun `si la ficha ya estaba en el servidor el registro termina bien`() = runTest {
        coEvery { api.enviarFicha(any()) } throws errorDelServidor(409, "YA_TIENE_FICHA")

        assertTrue(registrarMartaConServidor() is ResultadoRegistro.Exito)
    }

    @Test
    fun `si el servidor rechaza las categorias se avisa que las revise`() = runTest {
        coEvery { api.enviarFicha(any()) } throws errorDelServidor(400, "DATOS_INVALIDOS")

        val resultado = registrarMartaConServidor()

        assertTrue(resultado is ResultadoRegistro.NoDisponible)
        assertTrue((resultado as ResultadoRegistro.NoDisponible).mensaje.contains("categorías"))
    }

    @Test
    fun `sin conexion se avisa y al reintentar se envia la ficha sin crear otra cuenta`() = runTest {
        coEvery { api.enviarFicha(any()) } throws IOException("sin red")
        assertTrue(registrarMartaConServidor() is ResultadoRegistro.NoDisponible)

        coEvery { api.enviarFicha(any()) } returns FichaCreadaDto(4)
        val reintento = registrarMartaConServidor()

        assertTrue(reintento is ResultadoRegistro.Exito)
        assertEquals(1, dao.filas.size)
        assertEquals(1, solicitudes.filas.size)
        coVerify(exactly = 2) { api.enviarFicha(any()) }
    }

    @Test
    fun `si el correo es de otra persona no se envia ninguna ficha`() = runTest {
        usuarios.registrar("Otra", "marta@demo.cl", "11.111.111-1", "telar2030", Rol.CLIENTE)

        assertEquals(ResultadoRegistro.CorreoYaRegistrado, registrarMartaConServidor())
        coVerify(exactly = 0) { api.enviarFicha(any()) }
    }
}
