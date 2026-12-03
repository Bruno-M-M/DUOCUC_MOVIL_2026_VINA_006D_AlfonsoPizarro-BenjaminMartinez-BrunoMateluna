package com.fundaciontextil

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.fundaciontextil.ui.navigation.AppNav
import com.fundaciontextil.ui.theme.FundacionTextilTheme

class MainActivity : ComponentActivity() {

    private val pedirRedLocal = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pedirRedLocalSiFalta()
        setContent {
            FundacionTextilTheme {
                AppNav()
            }
        }
    }

    // Desde Android 17 la app necesita este permiso para hablar con los microservicios del computador (10.0.2.2).
    private fun pedirRedLocalSiFalta() {
        if (BuildConfig.USAR_SERVIDOR_FALSO || Build.VERSION.SDK_INT < ANDROID_17) return
        if (ContextCompat.checkSelfPermission(this, PERMISO_RED_LOCAL) != PackageManager.PERMISSION_GRANTED) {
            pedirRedLocal.launch(PERMISO_RED_LOCAL)
        }
    }

    private companion object {
        const val ANDROID_17 = 37
        const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
