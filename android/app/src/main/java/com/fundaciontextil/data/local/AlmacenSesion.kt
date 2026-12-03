package com.fundaciontextil.data.local

import android.content.Context
import com.fundaciontextil.data.remote.AlmacenToken

interface AlmacenSesion {
    fun usuarioId(): Long?
    fun guardar(usuarioId: Long)
    fun limpiar()
}

// El token se borra junto con la sesión, así cerrar sesión también deja de enviarlo.
class AlmacenSesionPreferencias(context: Context) : AlmacenSesion, AlmacenToken {

    private val preferencias = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    override fun usuarioId(): Long? =
        if (preferencias.contains(CLAVE_USUARIO)) preferencias.getLong(CLAVE_USUARIO, 0L) else null

    override fun guardar(usuarioId: Long) {
        preferencias.edit().putLong(CLAVE_USUARIO, usuarioId).apply()
    }

    override fun limpiar() {
        preferencias.edit().remove(CLAVE_USUARIO).remove(CLAVE_TOKEN).apply()
    }

    override fun token(): String? = preferencias.getString(CLAVE_TOKEN, null)

    override fun guardarToken(token: String) {
        preferencias.edit().putString(CLAVE_TOKEN, token).apply()
    }

    private companion object {
        // Clave nueva: los ids guardados por versiones anteriores eran locales, no del servidor.
        const val CLAVE_USUARIO = "usuario_servidor_id"
        const val CLAVE_TOKEN = "token"
    }
}