# Microservicios · Fundación Textil Circular

Microservicios en Spring Boot que usa la app Android. Siguen el contrato de `docs/API.md` y guardan los datos en Supabase (`docs/supabase/`).

| Servicio | Carpeta | Puerto | Tarjeta |
|---|---|---|---|
| Usuarios y sesiones | `usuarios/` | 8081 | 9.4 |
| Productos | `productos/` | 8082 | 9.5 |
| Emprendedoras | `emprendedoras/` | 8083 | 9.6 |

## Requisitos

- JDK 21 o superior (en IntelliJ: *File → Project Structure → SDK*).
- No hace falta instalar Maven: cada servicio trae `mvnw`.

## Variables de entorno

Las credenciales nunca se escriben en el código ni en `application.properties`. Cada servicio las lee de variables de entorno (en `.env.example` está el formato):

| Variable | Qué es |
|---|---|
| `DB_URL` | URL JDBC del *Session pooler* de Supabase (*Connect → Type: JDBC → Method: Session pooler*), sin el usuario ni la clave |
| `DB_USUARIO` | Usuario del pooler, con la forma `postgres.<referencia del proyecto>` |
| `DB_CLAVE` | Contraseña de la base de datos (cada integrante la guarda en su gestor de contraseñas) |
| `JWT_SECRETO` | Clave para firmar y verificar los tokens. Mínimo 32 caracteres y **la misma en los tres servicios**; se comparte por privado |

Para generar un `JWT_SECRETO` nuevo en PowerShell:

```
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

En IntelliJ se configuran en *Run → Edit Configurations → Environment variables*. Esa configuración queda en `.idea/`, que no se sube al repositorio.

## Cómo ejecutar

En IntelliJ: abrir la carpeta del servicio (por ejemplo `backend/usuarios`) y ejecutar la clase `*Application`.

Desde la terminal, dentro de la carpeta del servicio y con las variables de entorno definidas:

```
./mvnw spring-boot:run
```

Para comprobar que está arriba: `GET http://localhost:8081/salud` responde `{"estado":"ok","servicio":"usuarios"}`.

Desde el emulador de Android, el computador es `10.0.2.2` (por ejemplo `http://10.0.2.2:8081/`).

## Pruebas

```
./mvnw test
```

Las pruebas no necesitan la base de datos. El reporte de cobertura (JaCoCo) queda en `target/site/jacoco/index.html`.

## Estructura de cada servicio

```
com.fundaciontextil.<servicio>
├── controller   rutas REST (@RestController)
├── service      reglas del negocio
├── repository   acceso a las tablas (Spring Data JPA)
├── model        entidades JPA y DTO
├── seguridad    token JWT (JwtService) y lectura de la cabecera Authorization (Autenticacion)
├── config       beans comunes (reloj)
└── error        códigos de error de docs/API.md y su respuesta { "codigo", "mensaje" }
```

- En una ruta con 🔒 el controlador recibe la cabecera `Authorization` y llama a `autenticacion.requerir(cabecera)`: devuelve el `UsuarioAutenticado` (id y rol del token) o responde `401 NO_AUTENTICADO`. Revisar que el usuario sea dueño del dato (si no, `403 PROHIBIDO`) es trabajo del servicio.

- Para responder un error de la API se lanza `new ApiException(CodigoError.CORREO_YA_REGISTRADO)`; `ManejadorErrores` lo convierte en el estado HTTP y el JSON del contrato.
- Los datos inválidos (`@Valid`) responden `400 DATOS_INVALIDOS`, una ruta inexistente `404 NO_ENCONTRADO` y cualquier error no controlado `500 ERROR_INTERNO`, sin mostrar detalles internos.
- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate no crea ni cambia tablas. Las tablas se crean con los scripts de `docs/supabase/`.

## Crear un servicio nuevo a partir de `usuarios`

1. Copiar la carpeta `usuarios` con el nombre del servicio (por ejemplo `productos`), sin `target/` ni `.idea/`.
2. En `pom.xml`, cambiar `artifactId`, `name` y `description`.
3. Renombrar el paquete `com.fundaciontextil.usuarios` (en IntelliJ: clic derecho → *Refactor → Rename*) y la clase `UsuariosApplication`.
4. En `application.properties`, cambiar `spring.application.name` y `server.port`.
5. En `SaludController` y su prueba, cambiar el nombre del servicio.
6. Borrar lo propio de usuarios: `UsuarioController`, `SesionController`, `UsuarioService`, `Hasheador`, `Rut`, `UsuarioRepository`, las clases de `model` y sus pruebas. Se quedan `error`, `seguridad` y `config`: el servicio nuevo valida los tokens con el mismo `JWT_SECRETO`, pero no los crea (solo `usuarios` llama a `JwtService.crear`).
7. Ejecutar `./mvnw test`.

## Servicio de usuarios (puerto 8081)

Implementa la sección *Usuarios* de `docs/API.md`:

| Ruta | Token | Qué hace |
|---|---|---|
| `POST /usuarios` | No | Registro de clienta o emprendedora. Valida correo, RUT (dígito verificador) y clave (8 caracteres, letras y números). La emprendedora queda `PENDIENTE` y la clienta `VALIDADA`. No se puede registrar una `ADMINISTRADORA`. Responde `201` con `usuario` y `token`. |
| `POST /sesiones` | No | Inicio de sesión. Clave mala o correo inexistente: `401 CREDENCIALES_INCORRECTAS`. Cuenta suspendida o dada de baja: `403 CUENTA_DADA_DE_BAJA`. |
| `GET /usuarios/{id}` | 🔒 | Perfil propio; de otra persona, `403 PROHIBIDO`. |
| `PUT /usuarios/{id}` | 🔒 | Edita nombre, teléfono, región y comuna del perfil propio. |
| `POST /usuarios/recuperar-clave` | No | Responde `202` exista o no la cuenta. Todavía no envía correos (tarjeta 10.9). |

La clave se guarda con PBKDF2 y una sal por usuario, y el RUT con PBKDF2 y una sal fija para detectar cuentas repetidas, igual que `Hasheador` en la app.
