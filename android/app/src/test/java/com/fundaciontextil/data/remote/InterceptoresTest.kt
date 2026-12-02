package com.fundaciontextil.data.remote

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InterceptoresTest {

    private val enrutador = EnrutadorServicios(
        usuarios = "http://10.0.2.2:8081/".toHttpUrl(),
        productos = "http://10.0.2.2:8082/".toHttpUrl(),
        emprendedoras = "http://10.0.2.2:8083/".toHttpUrl(),
    )

    private fun enviar(interceptor: Interceptor, url: String): Request {
        val enviado = slot<Request>()
        val chain = mockk<Interceptor.Chain> {
            every { request() } returns Request.Builder().url(url).build()
            every { proceed(capture(enviado)) } returns mockk<Response>()
        }
        interceptor.intercept(chain)
        return enviado.captured
    }

    @Test
    fun `cada ruta va al puerto de su microservicio`() {
        assertEquals(8081, enviar(enrutador, "http://10.0.2.2:8081/sesiones").url.port)
        assertEquals(8081, enviar(enrutador, "http://10.0.2.2:8081/usuarios/5").url.port)
        assertEquals(8082, enviar(enrutador, "http://10.0.2.2:8081/productos/3").url.port)
        assertEquals(8083, enviar(enrutador, "http://10.0.2.2:8081/emprendedoras/1/productos").url.port)
    }

    @Test
    fun `se conservan la ruta y los parametros`() {
        val url = enviar(enrutador, "http://10.0.2.2:8081/emprendedoras?region=Valparaiso").url

        assertEquals("/emprendedoras", url.encodedPath)
        assertEquals("Valparaiso", url.queryParameter("region"))
    }

    @Test
    fun `con sesion se envia el token en la cabecera`() {
        val tokens = AlmacenTokenEnMemoria().apply { guardarToken("abc") }

        val pedido = enviar(TokenInterceptor(tokens), "http://10.0.2.2:8081/usuarios/5")

        assertEquals("Bearer abc", pedido.header("Authorization"))
    }

    @Test
    fun `sin sesion no se envia la cabecera`() {
        val pedido = enviar(TokenInterceptor(AlmacenTokenEnMemoria()), "http://10.0.2.2:8081/sesiones")

        assertNull(pedido.header("Authorization"))
    }
}
