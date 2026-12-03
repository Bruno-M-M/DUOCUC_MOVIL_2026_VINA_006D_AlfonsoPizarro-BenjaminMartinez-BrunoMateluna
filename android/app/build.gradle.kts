import java.util.Properties // NUEVO

// NUEVO: lee keystore.properties (solo existe en tu computador, está en .gitignore)
val propsLlave = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// NUEVO: usa keystore.properties o, si no existe, variables de entorno (por ejemplo en CI)
fun dato(clave: String, variable: String): String? =
    propsLlave.getProperty(clave) ?: System.getenv(variable)

fun propiedad(nombre: String, porDefecto: String): String =
    providers.gradleProperty(nombre).orNull ?: porDefecto

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.fundaciontextil"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.fundaciontextil"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Se pueden cambiar en gradle.properties (por ejemplo para un servidor publicado).
        buildConfigField("String", "URL_USUARIOS", "\"${propiedad("urlUsuarios", "http://10.0.2.2:8081/")}\"")
        buildConfigField("String", "URL_PRODUCTOS", "\"${propiedad("urlProductos", "http://10.0.2.2:8082/")}\"")
        buildConfigField("String", "URL_EMPRENDEDORAS", "\"${propiedad("urlEmprendedoras", "http://10.0.2.2:8083/")}\"")
    }

    // NUEVO
    signingConfigs {
        create("release") {
            dato("storeFile", "KEYSTORE_FILE")?.let { storeFile = file(it) }
            storePassword = dato("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = dato("keyAlias", "KEY_ALIAS")
            keyPassword = dato("keyPassword", "KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Por defecto usa los microservicios; con servidorFalso=true en gradle.properties funciona sin backend.
            buildConfigField("boolean", "USAR_SERVIDOR_FALSO", propiedad("servidorFalso", "false"))
        }
        release {
            buildConfigField("boolean", "USAR_SERVIDOR_FALSO", "false")
            signingConfig = signingConfigs.getByName("release") // NUEVO
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}