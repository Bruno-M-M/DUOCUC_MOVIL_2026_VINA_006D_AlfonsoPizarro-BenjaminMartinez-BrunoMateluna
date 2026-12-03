package com.fundaciontextil.ui.producto

import com.fundaciontextil.data.model.TipoProducto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NuevoProductoUiStateTest {

    private val valido = NuevoProductoUiState(
        tipo = TipoProducto.ROPA,
        nombre = "Chaleco de lana",
        descripcion = "Tejido a mano",
        precio = "15000",
    )

    @Test
    fun `los errores no se muestran hasta que se toca el campo`() {
        val estado = NuevoProductoUiState(nombre = "a", descripcion = "b", precio = "", tipo = null)

        assertNull(estado.errorNombre)
        assertNull(estado.errorDescripcion)
        assertNull(estado.errorPrecio)
        assertNull(estado.errorTipo)
    }

    @Test
    fun `al tocar los campos se muestran sus errores`() {
        val estado = NuevoProductoUiState(
            nombre = "a", descripcion = "b", precio = "", tipo = null,
            tocados = CampoProducto.entries.toSet(),
        )

        assertEquals("Escribe al menos 3 caracteres", estado.errorNombre)
        assertEquals("Describe el producto (mínimo 5 caracteres)", estado.errorDescripcion)
        assertEquals("Ingresa un precio en pesos", estado.errorPrecio)
        assertEquals("Elige un tipo de producto", estado.errorTipo)
    }

    @Test
    fun `solo se muestra el error del campo tocado`() {
        val estado = NuevoProductoUiState(nombre = "a", precio = "", tocados = setOf(CampoProducto.NOMBRE))

        assertEquals("Escribe al menos 3 caracteres", estado.errorNombre)
        assertNull(estado.errorPrecio)
    }

    @Test
    fun `un campo tocado y valido no muestra error`() {
        val estado = valido.copy(tocados = CampoProducto.entries.toSet())

        assertNull(estado.errorNombre)
        assertNull(estado.errorDescripcion)
        assertNull(estado.errorPrecio)
        assertNull(estado.errorTipo)
    }

    @Test
    fun `el formulario no es valido si falta algo aunque no se hayan tocado los campos`() {
        assertFalse(NuevoProductoUiState().formularioValido)
        assertFalse(valido.copy(tipo = null).formularioValido)
        assertFalse(valido.copy(nombre = "ab").formularioValido)
        assertFalse(valido.copy(descripcion = "Lana").formularioValido)
        assertFalse(valido.copy(precio = "0").formularioValido)
    }

    @Test
    fun `con todos los datos validos el formulario es valido`() {
        assertTrue(valido.formularioValido)
    }

    @Test
    fun `una administradora debe elegir emprendedora al crear un producto`() {
        val admin = valido.copy(esAdmin = true)

        assertFalse(admin.formularioValido)
        assertTrue(admin.copy(emprendedoraId = 2L).formularioValido)
    }

    @Test
    fun `al editar no se exige elegir emprendedora`() {
        val edicion = valido.copy(esAdmin = true, productoId = 5L)

        assertTrue(edicion.esEdicion)
        assertTrue(edicion.formularioValido)
    }

    @Test
    fun `el error de emprendedora solo aparece al tocar el selector y al crear`() {
        val admin = valido.copy(esAdmin = true)

        assertNull(admin.errorEmprendedora)
        assertEquals(
            "Elige una emprendedora",
            admin.copy(tocados = setOf(CampoProducto.EMPRENDEDORA)).errorEmprendedora,
        )
        assertNull(
            admin.copy(productoId = 5L, tocados = setOf(CampoProducto.EMPRENDEDORA)).errorEmprendedora,
        )
    }

    @Test
    fun `no se puede enviar mientras se esta guardando`() {
        assertTrue(valido.puedeEnviar)
        assertFalse(valido.copy(guardando = true).puedeEnviar)
    }
}