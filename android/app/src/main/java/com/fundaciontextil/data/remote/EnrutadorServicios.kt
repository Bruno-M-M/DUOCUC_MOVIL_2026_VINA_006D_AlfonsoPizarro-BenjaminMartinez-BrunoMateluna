package com.fundaciontextil.data.remote

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

// Cada microservicio corre en su propio puerto: la primera parte de la ruta decide a cuál va la petición.
class EnrutadorServicios(
    private val usuarios: HttpUrl,
    private val productos: HttpUrl,
    private val emprendedoras: HttpUrl,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val pedido = chain.request()
        val destino = destinoDe(pedido.url)
        val url = pedido.url.newBuilder()
            .scheme(destino.scheme)
            .host(destino.host)
            .port(destino.port)
            .build()
        return chain.proceed(pedido.newBuilder().url(url).build())
    }

    fun destinoDe(url: HttpUrl): HttpUrl = when (url.pathSegments.firstOrNull()) {
        "productos" -> productos
        "emprendedoras" -> emprendedoras
        else -> usuarios
    }
}
