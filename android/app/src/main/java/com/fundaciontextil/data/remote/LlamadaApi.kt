package com.fundaciontextil.data.remote

import com.google.gson.Gson
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import retrofit2.HttpException

// Traduce una llamada a la API al resultado sellado de la 5.2: Exito, SinConexion o ErrorServidor.
internal suspend fun <T> llamarApi(bloque: suspend () -> T): ResultadoRemoto<T> = try {
    ResultadoRemoto.Exito(bloque())
} catch (e: IOException) {
    ResultadoRemoto.SinConexion
} catch (e: HttpException) {
    ResultadoRemoto.ErrorServidor(e.code(), codigoDeError(e))
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    // JSON mal formado o un campo que falta: no debe cerrar la app.
    ResultadoRemoto.ErrorServidor(200, "RESPUESTA_INVALIDA")
}

private fun codigoDeError(e: HttpException): String? {
    val cuerpo = e.response()?.errorBody()?.string() ?: return null
    return runCatching { Gson().fromJson(cuerpo, ErrorApiDto::class.java).codigo }.getOrNull()
}

private data class ErrorApiDto(val codigo: String?, val mensaje: String? = null)