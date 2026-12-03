package com.fundaciontextil.ui.producto

import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.data.externo.DolarRepository
import com.fundaciontextil.data.externo.IndicadorDto
import com.fundaciontextil.data.externo.IndicadoresService
import com.fundaciontextil.data.externo.ValorDto
import com.fundaciontextil.data.remote.AlmacenCuentasEnMemoria
import com.fundaciontextil.data.remote.ApiService
import com.fundaciontextil.data.remote.MensajesProducto
import com.fundaciontextil.data.remote.ProductoDto
import com.fundaciontextil.data.remote.ProductoRemoteRepository
import com.fundaciontextil.data.remote.ServidorFalso
import com.fundaciontextil.ui.theme.FundacionTextilTheme
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Tarjeta 6.4: pantalla del catálogo con Compose UI Test, sobre el ServidorFalso (sin red ni mockk en androidTest).
@RunWith(AndroidJUnit4::class)
class CatalogoEmprendedoraScreenTest {

    @get:Rule
    val regla = createComposeRule()

    private val servidor = ServidorFalso(0L, AlmacenCuentasEnMemoria(), Dispatchers.Unconfined)

    @Volatile
    private var servidorCaido = false

    // Igual que el ServidorFalso, pero el GET de productos puede "perder la conexión".
    private val api: ApiService = object : ApiService by servidor {
        override suspend fun productosDe(emprendedoraId: Long): List<ProductoDto> {
            if (servidorCaido) throw IOException("sin red")
            return servidor.productosDe(emprendedoraId)
        }
    }

    // El dólar también va falso: así la prueba no depende de internet.
    private val indicadores = object : IndicadoresService {
        override suspend fun dolar() = IndicadorDto("dolar", listOf(ValorDto("2026-12-02", 1000.0)))
    }

    @Before
    fun iniciarServiceLocator() {
        // FotoProducto y el encabezado leen del ServiceLocator.
        ServiceLocator.iniciar(ApplicationProvider.getApplicationContext())
    }

    private fun mostrar(emprendedoraId: Long = 1, puedeGestionar: Boolean = false) {
        regla.setContent {
            FundacionTextilTheme {
                val viewModel = remember {
                    CatalogoEmprendedoraViewModel(ProductoRemoteRepository(api), emprendedoraId) { puedeGestionar }
                }
                CatalogoEmprendedoraScreen(
                    emprendedoraId = emprendedoraId,
                    alVolver = {},
                    dolarViewModel = remember { DolarViewModel(DolarRepository(indicadores)) },
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun esperarQueAparezca(texto: String) =
        regla.waitUntil(5_000) { regla.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty() }

    private fun esperarQueDesaparezca(texto: String) =
        regla.waitUntil(5_000) { regla.onAllNodesWithText(texto).fetchSemanticsNodes().isEmpty() }

    private fun enElDialogo(texto: String) = regla.onNode(hasText(texto) and hasAnyAncestor(isDialog()))

    // ---- GET ----

    @Test
    fun muestra_los_productos_con_su_precio_en_pesos_y_en_dolares() {
        mostrar()

        esperarQueAparezca("Chal teñido natural")
        regla.onNodeWithText("Chal teñido natural").assertIsDisplayed()
        regla.onNodeWithText("Bufanda tejida a telar").assertIsDisplayed()
        regla.onNodeWithText("$22.000").assertIsDisplayed()
        regla.onNodeWithText("≈ US$ 22.00").assertIsDisplayed()
    }

    @Test
    fun una_emprendedora_sin_productos_muestra_el_aviso() {
        mostrar(emprendedoraId = 99)

        esperarQueAparezca("Esta emprendedora aún no tiene productos.")
        regla.onNodeWithText("Esta emprendedora aún no tiene productos.").assertIsDisplayed()
    }

    @Test
    fun sin_conexion_muestra_el_mensaje_y_al_reintentar_se_recupera() {
        servidorCaido = true
        mostrar()

        esperarQueAparezca(MensajesProducto.SIN_CONEXION)
        regla.onNodeWithText(MensajesProducto.SIN_CONEXION).assertIsDisplayed()

        servidorCaido = false
        regla.onNodeWithText("Reintentar").performClick()

        esperarQueAparezca("Chal teñido natural")
        regla.onNodeWithText("Chal teñido natural").assertIsDisplayed()
    }

    // ---- permisos ----

    @Test
    fun un_visitante_no_ve_los_botones_editar_ni_eliminar() {
        mostrar(puedeGestionar = false)

        esperarQueAparezca("Chal teñido natural")
        regla.onNodeWithText("Editar").assertDoesNotExist()
        regla.onNodeWithText("Eliminar").assertDoesNotExist()
    }

    @Test
    fun quien_gestiona_el_catalogo_ve_editar_y_eliminar_en_cada_producto() {
        mostrar(puedeGestionar = true)

        esperarQueAparezca("Chal teñido natural")
        regla.onAllNodesWithText("Editar").assertCountEquals(2)
        regla.onAllNodesWithText("Eliminar").assertCountEquals(2)
    }

    // ---- DELETE ----

    @Test
    fun eliminar_pide_confirmacion_y_el_producto_desaparece() {
        mostrar(puedeGestionar = true)
        esperarQueAparezca("Chal teñido natural")

        regla.onAllNodesWithText("Eliminar")[0].performClick()
        regla.onNodeWithText("¿Eliminar «Chal teñido natural»? No se puede deshacer.").assertIsDisplayed()
        enElDialogo("Eliminar").performClick()

        esperarQueDesaparezca("Chal teñido natural")
        regla.onNodeWithText("Bufanda tejida a telar").assertIsDisplayed()
    }

    @Test
    fun cancelar_la_confirmacion_deja_el_producto_en_su_lugar() {
        mostrar(puedeGestionar = true)
        esperarQueAparezca("Chal teñido natural")

        regla.onAllNodesWithText("Eliminar")[0].performClick()
        enElDialogo("Cancelar").performClick()

        regla.onNodeWithText("Eliminar producto").assertDoesNotExist()
        regla.onNodeWithText("Chal teñido natural").assertIsDisplayed()
    }

    // ---- PUT ----

    @Test
    fun editar_con_un_nombre_invalido_muestra_el_error_y_deja_el_cuadro_abierto() {
        mostrar(puedeGestionar = true)
        esperarQueAparezca("Chal teñido natural")

        regla.onAllNodesWithText("Editar")[0].performClick()
        regla.onNode(hasSetTextAction() and hasText("Nombre") and hasAnyAncestor(isDialog()))
            .performTextReplacement("ab")
        enElDialogo("Guardar").performClick()

        regla.onNodeWithText("Escribe al menos 3 caracteres").assertIsDisplayed()
        regla.onNodeWithText("Editar producto").assertIsDisplayed()
    }

    @Test
    fun editar_con_datos_validos_cierra_el_cuadro_y_la_tarjeta_cambia() {
        mostrar(puedeGestionar = true)
        esperarQueAparezca("Chal teñido natural")

        regla.onAllNodesWithText("Editar")[0].performClick()
        regla.onNode(hasSetTextAction() and hasText("Nombre") and hasAnyAncestor(isDialog()))
            .performTextReplacement("Chal grande")
        enElDialogo("Guardar").performClick()

        esperarQueDesaparezca("Editar producto")
        regla.onNodeWithText("Chal grande").assertIsDisplayed()
        regla.onNodeWithText("Chal teñido natural").assertDoesNotExist()
    }
}