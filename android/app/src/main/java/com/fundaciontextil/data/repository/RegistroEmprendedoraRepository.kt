package com.fundaciontextil.data.repository

import com.fundaciontextil.data.local.SolicitudEmprendedoraDao
import com.fundaciontextil.data.local.SolicitudEmprendedoraEntity
import com.fundaciontextil.data.model.Emprendimiento
import com.fundaciontextil.data.model.ResultadoRegistro
import com.fundaciontextil.data.model.Rol
import com.fundaciontextil.data.remote.FichaRemoteRepository
import com.fundaciontextil.data.remote.ResultadoRemoto

class RegistroEmprendedoraRepository(
    private val sesion: SesionRepository,
    private val solicitudes: SolicitudEmprendedoraDao,
    private val fichas: FichaRemoteRepository? = null,
) {
    suspend fun registrar(
        nombre: String,
        correo: String,
        rut: String,
        clave: String,
        emprendimiento: Emprendimiento,
    ): ResultadoRegistro {
        val resultado = when (val registro = sesion.registrar(nombre, correo, rut, clave, Rol.EMPRENDEDORA)) {
            // Reintento: la cuenta se creó en el intento anterior, pero la ficha no llegó al servidor.
            ResultadoRegistro.CorreoYaRegistrado -> cuentaRecienCreada(correo) ?: registro
            else -> registro
        }
        if (resultado !is ResultadoRegistro.Exito) return resultado

        val usuario = resultado.usuario
        if (solicitudes.buscarPorUsuario(usuario.id) == null) {
            val categorias = emprendimiento.categorias.toList()
            solicitudes.insertar(
                SolicitudEmprendedoraEntity(
                    usuarioId = usuario.id,
                    nombreComercial = emprendimiento.nombreComercial.trim(),
                    region = emprendimiento.region,
                    comuna = emprendimiento.comuna,
                    categoria1 = categorias.first(),
                    categoria2 = categorias.getOrNull(1),
                ),
            )
            sesion.actualizarPerfil(usuario.copy(region = emprendimiento.region, comuna = emprendimiento.comuna))
        }

        val envio = fichas?.enviar(emprendimiento) ?: return resultado
        return if (envio.fichaAceptada()) resultado else ResultadoRegistro.NoDisponible(mensajeDeFicha(envio))
    }

    private suspend fun cuentaRecienCreada(correo: String): ResultadoRegistro.Exito? =
        sesion.usuarioActual()
            ?.takeIf { it.rol == Rol.EMPRENDEDORA && it.correo.equals(correo.trim(), ignoreCase = true) }
            ?.let { ResultadoRegistro.Exito(it) }

    private fun ResultadoRemoto<Long>.fichaAceptada() =
        this is ResultadoRemoto.Exito || (this is ResultadoRemoto.ErrorServidor && codigo == "YA_TIENE_FICHA")

    private fun mensajeDeFicha(envio: ResultadoRemoto<Long>) = when {
        envio is ResultadoRemoto.ErrorServidor && envio.codigo == "DATOS_INVALIDOS" ->
            "Revisa los datos de tu emprendimiento: elige 1 o 2 categorías de la lista."
        else -> "Tu cuenta quedó creada, pero tu emprendimiento no llegó al servidor. Revisa tu conexión y presiona Registrar de nuevo."
    }
}
