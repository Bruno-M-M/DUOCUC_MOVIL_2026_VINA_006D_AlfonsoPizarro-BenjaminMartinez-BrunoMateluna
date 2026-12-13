package com.fundaciontextil.data.remote

import com.fundaciontextil.data.seguridad.Hasheador
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

class ServidorFalso(
    private val demora: Long = 300L,
    private val almacen: AlmacenCuentas = AlmacenCuentasEnMemoria(),
    private val dispatcherCalculo: CoroutineDispatcher = Dispatchers.Default,
) : ApiService {

    private val turno = Mutex()

    // CAMBIO: mismas emprendedoras e ids que el catálogo local (DatosDeCatalogo).
    private val datosEmprendedoras = listOf(
        EmprendedoraDto(1, "Marcela Soto", "Telar Verde", "Maipú"),
        EmprendedoraDto(2, "Ana Rojas", "Retazos Ana", "Ñuñoa"),
        EmprendedoraDto(3, "Sandra Muñoz", "Costura Circular", "La Florida"),
    )

    // Mutable: POST, PUT y DELETE la cambian. Solo se toca dentro de `atender` (una petición a la vez).
    // CAMBIO: los mismos 6 productos del catálogo local.
    private val datosProductos = mutableListOf(
        ProductoDto(1, 1, "Chal teñido natural", "Lana reciclada teñida con tintes vegetales", 22000, "chal-41.jpg"),
        ProductoDto(2, 1, "Bufanda tejida a telar", "Hilo de algodón reciclado", 12000),
        ProductoDto(3, 2, "Bolso patchwork", "Hecho con retazos de telas", 15000),
        ProductoDto(4, 2, "Cojín reciclado", "Tela de jeans reutilizada", 8000),
        ProductoDto(5, 3, "Delantal de lona", "Lona reutilizada, con bolsillos", 11000),
        ProductoDto(6, 3, "Estuche de tela", "Cierre reciclado", 5000),
    )

    suspend fun preparar() {
        turno.withLock { withContext(dispatcherCalculo) { cuentas() } }
    }

    override suspend fun emprendedoras(): List<EmprendedoraDto> {
        delay(demora)
        return datosEmprendedoras
    }

    override suspend fun enviarFicha(datos: FichaEmprendedoraDto): FichaCreadaDto = atender {
        if (datos.emprendimiento.isBlank() || datos.categorias.size !in 1..2) fallar(400, "DATOS_INVALIDOS")
        FichaCreadaDto(datosEmprendedoras.size + 1L)
    }

    override suspend fun productosDe(emprendedoraId: Long): List<ProductoDto> = atender {
        datosProductos.filter { it.emprendedoraId == emprendedoraId }
    }

    override suspend fun producto(id: Long): ProductoDto = atender {
        datosProductos.find { it.id == id } ?: fallar(404, "NO_ENCONTRADO")
    }

    // No hay token en esta versión del contrato: no puede comprobar que la emprendedora sea la dueña (403).
    override suspend fun crearProducto(datos: ProductoPeticionDto): ProductoDto = atender {
        validar(datos)
        if (datosEmprendedoras.none { it.id == datos.emprendedoraId }) fallar(404, "NO_ENCONTRADO")
        val nuevo = ProductoDto(
            id = (datosProductos.maxOfOrNull { it.id } ?: 0L) + 1,
            emprendedoraId = datos.emprendedoraId,
            nombre = datos.nombre.trim(),
            descripcion = datos.descripcion.trim(),
            precio = datos.precio,
            fotoArchivo = datos.fotoArchivo,
        )
        datosProductos += nuevo
        nuevo
    }

    override suspend fun editarProducto(id: Long, datos: ProductoPeticionDto): ProductoDto = atender {
        val posicion = datosProductos.indexOfFirst { it.id == id }
        if (posicion < 0) fallar(404, "NO_ENCONTRADO")
        validar(datos)
        // El id sale de la ruta y la dueña no cambia, aunque el cuerpo traiga otra emprendedoraId.
        val editado = datosProductos[posicion].copy(
            nombre = datos.nombre.trim(),
            descripcion = datos.descripcion.trim(),
            precio = datos.precio,
            fotoArchivo = datos.fotoArchivo,
        )
        datosProductos[posicion] = editado
        editado
    }

    override suspend fun eliminarProducto(id: Long) {
        atender {
            if (!datosProductos.removeAll { it.id == id }) fallar(404, "NO_ENCONTRADO")
            Unit
        }
    }

    override suspend fun registrar(datos: RegistroDto): SesionRespuestaDto = atender {
        val cuentas = cuentas()
        val correo = normalizar(datos.correo)
        if (cuentas.any { it.usuario.correo == correo }) fallar(409, "CORREO_YA_REGISTRADO")
        val rutHash = Hasheador.hashRut(datos.rut)
        if (cuentas.any { it.rutHash == rutHash }) fallar(409, "RUT_YA_REGISTRADO")
        val sal = Hasheador.generarSal()
        val usuario = UsuarioDto(
            id = cuentas.maxOf { it.usuario.id } + 1,
            nombre = datos.nombre.trim(),
            correo = correo,
            rol = datos.rol,
            estado = if (datos.rol == "EMPRENDEDORA") "PENDIENTE" else "VALIDADA",
        )
        almacen.guardar(cuentas + CuentaServidor(usuario, rutHash, Hasheador.hashClave(datos.clave, sal), sal))
        SesionRespuestaDto(usuario, tokenDe(usuario))
    }

    override suspend fun iniciarSesion(datos: SesionDto): SesionRespuestaDto = atender {
        val correo = normalizar(datos.correo)
        val cuenta = cuentas().find { it.usuario.correo == correo }
        if (cuenta == null || !Hasheador.claveCoincide(datos.clave, cuenta.sal, cuenta.claveHash)) {
            fallar(401, "CREDENCIALES_INCORRECTAS")
        }
        if (cuenta.usuario.estado in ESTADOS_BLOQUEADOS) fallar(403, "CUENTA_DADA_DE_BAJA")
        SesionRespuestaDto(cuenta.usuario, tokenDe(cuenta.usuario))
    }

    override suspend fun usuario(id: Long): UsuarioDto = atender {
        cuentas().find { it.usuario.id == id }?.usuario ?: fallar(404, "NO_ENCONTRADO")
    }

    override suspend fun actualizarPerfil(id: Long, datos: PerfilDto): UsuarioDto = atender {
        val cuentas = cuentas()
        val actual = cuentas.find { it.usuario.id == id } ?: fallar(404, "NO_ENCONTRADO")
        val nuevo = actual.usuario.copy(
            nombre = datos.nombre,
            telefono = datos.telefono,
            region = datos.region,
            comuna = datos.comuna,
        )
        almacen.guardar(cuentas.map { if (it.usuario.id == id) it.copy(usuario = nuevo) else it })
        nuevo
    }

    override suspend fun recuperarClave(datos: RecuperarClaveDto) {
        delay(demora)
    }

    // El chat solo existe en el servidor real.
    override suspend fun abrirConversacion(datos: AbrirConversacionDto): ConversacionDto = atender { sinChat() }

    override suspend fun conversaciones(): List<ConversacionDto> = atender { sinChat() }

    override suspend fun mensajes(conversacionId: Long, despuesDe: Long): List<MensajeDto> = atender { sinChat() }

    override suspend fun enviarMensaje(conversacionId: Long, datos: MensajePeticionDto): MensajeDto = atender { sinChat() }

    override suspend fun marcarLeida(conversacionId: Long) = atender { sinChat() }

    private fun sinChat(): Nothing = fallar(503, "NO_DISPONIBLE")

    private suspend fun <T> atender(respuesta: () -> T): T {
        delay(demora)
        return turno.withLock { withContext(dispatcherCalculo) { respuesta() } }
    }

    private fun cuentas(): List<CuentaServidor> =
        almacen.leer().ifEmpty { CuentasDeDemo.crear().also(almacen::guardar) }

    private fun normalizar(correo: String) = correo.trim().lowercase()

    // Campo vacío o precio negativo: 400 DATOS_INVALIDOS, como en docs/API.md.
    private fun validar(datos: ProductoPeticionDto) {
        if (datos.nombre.isBlank() || datos.descripcion.isBlank() || datos.precio < 0) {
            fallar(400, "DATOS_INVALIDOS")
        }
    }

    private fun tokenDe(usuario: UsuarioDto) = "token-falso-${usuario.id}"

    // Lanza el mismo error que Retrofit, con el cuerpo { "codigo": ... } de docs/API.md.
    private fun fallar(codigoHttp: Int, codigo: String): Nothing {
        val cuerpo = """{"codigo":"$codigo"}""".toResponseBody("application/json".toMediaType())
        throw HttpException(Response.error<Any>(codigoHttp, cuerpo))
    }

    private companion object {
        val ESTADOS_BLOQUEADOS = setOf("SUSPENDIDA", "DADA_DE_BAJA")
    }
}