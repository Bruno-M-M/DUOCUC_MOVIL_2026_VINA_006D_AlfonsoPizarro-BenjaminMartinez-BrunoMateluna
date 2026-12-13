package com.fundaciontextil.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import com.fundaciontextil.data.ServiceLocator
import com.fundaciontextil.ui.splash.SplashScreen
import com.fundaciontextil.ui.components.Accion
import com.fundaciontextil.ui.components.PantallaDemo
import com.fundaciontextil.ui.auth.LoginScreen
import com.fundaciontextil.ui.auth.RegistroScreen
import com.fundaciontextil.ui.auth.RegistroEmprendedoraScreen
import com.fundaciontextil.ui.auth.RecuperarClaveScreen
import com.fundaciontextil.ui.perfil.PerfilScreen
import com.fundaciontextil.ui.producto.CatalogoEmprendedoraScreen
import com.fundaciontextil.ui.producto.NuevoProductoScreen
import com.fundaciontextil.ui.explorar.ExplorarScreen
import com.fundaciontextil.ui.chat.BandejaScreen
import com.fundaciontextil.ui.chat.ConversacionScreen
import com.fundaciontextil.ui.chat.DestinoChat
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private data class Pestana(val ruta: String, val titulo: String, val icono: ImageVector)

private val pestanas = listOf(
    Pestana(Rutas.EXPLORAR, "Explorar", Icons.Default.Search),
    Pestana(Rutas.MENSAJES, "Mensajes", Icons.Default.Email),
    Pestana(Rutas.NOVEDADES, "Novedades", Icons.Default.Notifications),
    Pestana(Rutas.PERFIL, "Perfil", Icons.Default.Person),
)

private val sinBarra = setOf(
    Rutas.ACCESO, Rutas.LOGIN, Rutas.REGISTRO, Rutas.REGISTRO_EMPRENDEDORA, Rutas.RECUPERAR_CLAVE,
    Rutas.CHAT, Rutas.CHAT_EMPRENDEDORA,
)

private fun pestanaActiva(ruta: String?): String? = when {
    ruta == null -> null
    ruta.startsWith("emprendedora") || ruta.startsWith("producto") -> Rutas.EXPLORAR
    ruta.startsWith("editar_producto") -> Rutas.EXPLORAR   // EDICIÓN
    ruta.startsWith("chat") -> Rutas.MENSAJES
    ruta.startsWith("nuevo_producto") -> Rutas.PERFIL   // NUEVO
    else -> ruta
}

@Composable
fun AppNav() {
    val navController = rememberNavController()

    var haySesion by rememberSaveable { mutableStateOf(false) }

    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val mostrarBarra = rutaActual != null && rutaActual != Rutas.SPLASH && rutaActual !in sinBarra

    fun irAExplorar() {
        navController.navigate(Rutas.EXPLORAR) {
            popUpTo(Rutas.ACCESO) { inclusive = true }
        }
    }

    fun terminarAcceso() {
        haySesion = true
        val vinoDelAcceso = runCatching { navController.getBackStackEntry(Rutas.ACCESO) }.isSuccess
        if (vinoDelAcceso) {
            irAExplorar()
        } else {
            navController.popBackStack(Rutas.REGISTRO, inclusive = true)
            navController.popBackStack(Rutas.LOGIN, inclusive = true)
        }
    }

    Scaffold(
        bottomBar = {
            if (mostrarBarra) {
                NavigationBar {
                    pestanas.forEach { pestana ->
                        NavigationBarItem(
                            selected = pestanaActiva(rutaActual) == pestana.ruta,
                            onClick = {
                                navController.navigate(pestana.ruta) {
                                    popUpTo(Rutas.EXPLORAR) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(pestana.icono, contentDescription = pestana.titulo) },
                            label = { Text(pestana.titulo) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.SPLASH,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 6 } },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 6 } },

            ) {
            composable(Rutas.ACCESO) {
                LoginScreen(
                    alIniciarSesion = { terminarAcceso() },
                    alIrARegistro = { navController.navigate(Rutas.REGISTRO) },
                    alOlvidarClave = { navController.navigate(Rutas.RECUPERAR_CLAVE) },
                    alRegistrarEmprendedora = { navController.navigate(Rutas.REGISTRO_EMPRENDEDORA) },
                    alContinuarComoInvitado = { irAExplorar() },
                )
            }
            composable(Rutas.SPLASH) {
                SplashScreen(
                    alTerminar = { conSesion ->
                        haySesion = conSesion
                        navController.navigate(if (conSesion) Rutas.EXPLORAR else Rutas.ACCESO) {
                            popUpTo(Rutas.SPLASH) { inclusive = true }
                        }
                    },
                )
            }
            composable(Rutas.LOGIN) {
                LoginScreen(
                    alIniciarSesion = { terminarAcceso() },
                    alIrARegistro = { navController.navigate(Rutas.REGISTRO) },
                    alOlvidarClave = { navController.navigate(Rutas.RECUPERAR_CLAVE) }
                )
            }
            composable(Rutas.RECUPERAR_CLAVE) {
                RecuperarClaveScreen(alVolver = { navController.popBackStack() })
            }
            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    alRegistrarse = { terminarAcceso() },
                    alIrALogin = {
                        navController.navigate(Rutas.LOGIN) {
                            popUpTo(Rutas.REGISTRO) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Rutas.REGISTRO_EMPRENDEDORA) {
                RegistroEmprendedoraScreen(
                    alContinuar = { terminarAcceso() },
                    alIrALogin = {
                        navController.navigate(Rutas.LOGIN) {
                            popUpTo(Rutas.REGISTRO_EMPRENDEDORA) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(Rutas.EXPLORAR) {
                ExplorarScreen(alVerEmprendedora = { id -> navController.navigate(Rutas.emprendedora(id)) })
            }

            composable(
                Rutas.EMPRENDEDORA,
                arguments = listOf(navArgument("emprendedoraId") { type = NavType.LongType }),
            ) { entrada ->
                val id = entrada.arguments?.getLong("emprendedoraId") ?: 0L
                // NUEVO: catálogo real con fotos; lo ve cualquiera, también el invitado
                CatalogoEmprendedoraScreen(
                    emprendedoraId = id,
                    alEditar = { productoId -> navController.navigate(Rutas.editarProducto(productoId)) },   // EDICIÓN
                    alVolver = { navController.popBackStack() },
                    alEnviarMensaje = {
                        if (haySesion) navController.navigate(Rutas.chatConEmprendedora(id))
                        else navController.navigate(Rutas.LOGIN)
                    },
                )
            }
            composable(
                Rutas.PRODUCTO,
                arguments = listOf(navArgument("productoId") { type = NavType.IntType }),
            ) { entrada ->
                val id = entrada.arguments?.getInt("productoId") ?: 0
                PantallaDemo(
                    "Detalle del producto $id",
                    listOf(
                        Accion("Comunicarme con la emprendedora") {
                            if (haySesion) navController.navigate(Rutas.chat(1))
                            else navController.navigate(Rutas.LOGIN)
                        },
                        Accion("Volver") { navController.popBackStack() },
                    ),
                )
            }

            composable(Rutas.MENSAJES) {
                if (haySesion) {
                    BandejaScreen(alAbrir = { conversacion ->
                        navController.navigate(Rutas.chat(conversacion.id, conversacion.contraparte))
                    })
                } else {
                    PedirSesion(
                        "Inicia sesión para ver tus mensajes",
                        irALogin = { navController.navigate(Rutas.LOGIN) },
                        irARegistro = { navController.navigate(Rutas.REGISTRO) },
                    )
                }
            }
            composable(
                Rutas.CHAT,
                arguments = listOf(
                    navArgument("chatId") { type = NavType.LongType },
                    navArgument("titulo") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entrada ->
                val id = entrada.arguments?.getLong("chatId") ?: 0L
                val titulo = entrada.arguments?.getString("titulo").orEmpty()
                ConversacionScreen(
                    destino = DestinoChat.PorId(id, titulo),
                    alVolver = { navController.popBackStack() },
                )
            }
            composable(
                Rutas.CHAT_EMPRENDEDORA,
                arguments = listOf(
                    navArgument("emprendedoraId") { type = NavType.LongType },
                    navArgument("mensaje") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entrada ->
                val emprendedoraId = entrada.arguments?.getLong("emprendedoraId") ?: 0L
                ConversacionScreen(
                    destino = DestinoChat.ConEmprendedora(emprendedoraId),
                    alVolver = { navController.popBackStack() },
                    mensajeInicial = entrada.arguments?.getString("mensaje").orEmpty(),
                )
            }

            composable(Rutas.NOVEDADES) { PantallaDemo("Novedades (lo ven todos, también el invitado)") }

            composable(Rutas.PERFIL) {
                if (haySesion) {
                    PerfilScreen(
                        alAgregarProducto = { navController.navigate(Rutas.NUEVO_PRODUCTO) },
                        alCerrarSesion = {
                            // Se borra la sesión guardada; si no, el splash volvería a entrar solo.
                            ServiceLocator.sesionRepository.cerrarSesion()
                            haySesion = false
                        },
                    )
                } else {
                    PedirSesion(
                        "Inicia sesión o crea tu cuenta",
                        irALogin = { navController.navigate(Rutas.LOGIN) },
                        irARegistro = { navController.navigate(Rutas.REGISTRO) },
                    )
                }
            }
            // NUEVO: formulario para publicar un producto (cámara + galería)
            composable(Rutas.NUEVO_PRODUCTO) {
                NuevoProductoScreen(
                    alPublicado = { navController.popBackStack() },
                    alVolver = { navController.popBackStack() },
                )
            }
            // EDICIÓN: mismo formulario, con el producto cargado
            composable(
                Rutas.EDITAR_PRODUCTO,
                arguments = listOf(navArgument("productoId") { type = NavType.LongType }),
            ) { entrada ->
                val id = entrada.arguments?.getLong("productoId") ?: 0L
                NuevoProductoScreen(
                    alPublicado = { navController.popBackStack() },
                    alVolver = { navController.popBackStack() },
                    productoId = id,
                )
            }
        }
    }
}

@Composable
private fun PedirSesion(mensaje: String, irALogin: () -> Unit, irARegistro: () -> Unit) {
    PantallaDemo(
        mensaje,
        listOf(Accion("Iniciar sesión", irALogin), Accion("Crear cuenta", irARegistro)),
    )
}