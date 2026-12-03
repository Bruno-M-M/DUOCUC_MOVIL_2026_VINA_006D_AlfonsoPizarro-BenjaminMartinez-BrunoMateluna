package com.fundaciontextil.data.remote

import com.fundaciontextil.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {

    fun crear(tokens: AlmacenToken): ApiService {
        val cliente = OkHttpClient.Builder()
            .addInterceptor(
                EnrutadorServicios(
                    usuarios = BuildConfig.URL_USUARIOS.toHttpUrl(),
                    productos = BuildConfig.URL_PRODUCTOS.toHttpUrl(),
                    emprendedoras = BuildConfig.URL_EMPRENDEDORAS.toHttpUrl(),
                ),
            )
            .addInterceptor(TokenInterceptor(tokens))
            .addInterceptor(HttpLoggingInterceptor().apply {
                redactHeader("Authorization")
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            })
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.URL_USUARIOS)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
