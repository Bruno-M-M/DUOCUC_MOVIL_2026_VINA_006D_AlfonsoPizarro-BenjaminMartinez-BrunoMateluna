package com.fundaciontextil.data.remote

import okhttp3.Interceptor
import okhttp3.Response

// Agrega "Authorization: Bearer <token>" a cada petición cuando hay sesión iniciada.
class TokenInterceptor(private val tokens: AlmacenToken) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokens.token() ?: return chain.proceed(chain.request())
        val pedido = chain.request().newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(pedido)
    }
}
