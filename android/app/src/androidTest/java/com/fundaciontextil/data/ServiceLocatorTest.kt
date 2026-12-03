package com.fundaciontextil.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fundaciontextil.data.remote.ServidorFalso
import com.fundaciontextil.data.repository.UsuarioRepositorioConRespaldo
import com.fundaciontextil.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Evita que la app vuelva a quedar conectada solo a Room sin que ninguna prueba lo note.
@RunWith(AndroidJUnit4::class)
class ServiceLocatorTest {

    @Test
    fun los_usuarios_pasan_por_la_api() {
        assertTrue(ServiceLocator.usuarioRepository is UsuarioRepositorioConRespaldo)
    }

    @Test
    fun el_servidor_falso_solo_se_usa_si_se_pide() {
        assertEquals(BuildConfig.USAR_SERVIDOR_FALSO, ServiceLocator.apiService is ServidorFalso)
    }
}
