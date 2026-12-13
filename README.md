# Fundación Textil Circular — App móvil

Trabajo semestral de la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles** (Duoc UC, sede Viña del Mar, sección 006D).

## 1. Nombre del proyecto

**Fundación Textil Circular**: app Android con tres microservicios propios en Spring Boot y una base de datos PostgreSQL en Supabase.

La [Fundación Textil Circular](https://www.textilcircular.cl/) mantiene un directorio de más de 980 emprendedoras textiles de las 16 regiones de Chile (segunda mano, arriendo, reparación, suprarreciclaje y talleres). Hoy el directorio funciona con formularios de Google, no muestra fotos y obliga a las emprendedoras a depender de Instagram.

Esta app permite que las emprendedoras gestionen su perfil y su catálogo con fotos, que los clientes encuentren sus trabajos, y que la administración valide cuentas.

## 2. Integrantes

| Integrante | Partes principales |
|---|---|
| **Alfonso Pizarro** | Microservicio de emprendedoras (`backend/emprendedoras`), Explorar con filtros y detalle de la emprendedora |
| **Benjamín Martínez** | Microservicio de productos (`backend/productos`), publicar, editar y eliminar productos, catálogo en grilla y firma del APK |
| **Bruno Mateluna** | Microservicio de usuarios (`backend/usuarios`), base de datos en Supabase, contrato de la API, sesión con JWT, conexión de la app con los microservicios y chat entre clientes y emprendedoras |

La planificación (historias, responsables y avance) está en [**Trello**](https://trello.com/b/kFvJRnCK/federaciontextil).

## 3. Funcionalidades

- **Acceso:** pantalla de inicio que recuerda la sesión, inicio de sesión, registro de cliente, registro de emprendedora (con su emprendimiento, región, comuna y hasta dos categorías, que se envía al microservicio de emprendedoras para su validación) y recuperar contraseña. Todos los formularios validan en vivo: correo, RUT con dígito verificador, contraseña segura y aceptación de términos.
- **Sesión con el servidor:** el registro y el inicio de sesión pasan por el microservicio de usuarios, que entrega un token JWT. La app lo guarda y lo envía en `Authorization: Bearer` en cada petición; al cerrar sesión se borra.
- **Perfil:** cada persona edita su nombre, celular, región y comuna en el servidor, y agrega una **foto de perfil** con la cámara o desde la galería.
- **Productos:** la emprendedora publica, edita y elimina productos con tipo, nombre, descripción, precio y foto. El catálogo se ve en grilla, con estados de carga, vacío y error.
- **Explorar:** lista de emprendedoras con filtros, y su catálogo al tocar una.
- **Mensajes:** chat dentro de la app entre clientes y emprendedoras, sin mostrar teléfono ni correo. Bandeja con el último mensaje y contador de no leídos, conversación que se actualiza sola cada 5 segundos mientras está abierta, envío inmediato con reintento si falla la conexión, y botón **Enviar mensaje** en la ficha de cada emprendedora.
- **Precios en dólares (API externa):** el catálogo muestra cada precio también en USD, con el valor del dólar del día de mindicador.cl.
- **Sin conexión:** se puede entrar y leer el perfil con la última copia guardada en Room.
- **Navegación:** barra inferior con Explorar, Mensajes, Novedades y Perfil, y modo invitado. El invitado puede explorar; al entrar a Mensajes o Perfil, o al cerrar sesión, aparece el inicio de sesión.

### Limitaciones de esta entrega

- **Mensajes** necesita los microservicios: no guarda mensajes sin conexión (si no hay internet, el mensaje queda "No enviado" y se reintenta tocándolo) y no envía notificaciones push. Con `servidorFalso=true` el chat responde que no está disponible.
- **Novedades** es una pantalla de navegación sin contenido real todavía.
- **Recuperar contraseña** envía la solicitud al servidor y muestra el mismo mensaje exista o no la cuenta, para no revelar qué correos están registrados. El servidor todavía no envía el correo.
- Los microservicios corren en el computador; no están publicados en internet.

## 4. Endpoints utilizados

### API externa

| Método | URL | Uso en la app |
|---|---|---|
| `GET` | `https://mindicador.cl/api/dolar` | Valor del dólar del día para mostrar los precios en USD (`IndicadoresService`, `DolarViewModel`). Si falla, la app muestra solo pesos. |

### Microservicios propios

Todos responden JSON y los errores llevan el formato `{ "codigo": "...", "mensaje": "..." }`. 🔒 = requiere `Authorization: Bearer <token>`. El contrato completo, con cuerpos y códigos de error, está en [`docs/API.md`](docs/API.md).

**Usuarios** (`backend/usuarios`, puerto **8081**)

| Método | Ruta | Qué hace |
|---|---|---|
| `GET` | `/salud` | Comprueba que el servicio está arriba |
| `POST` | `/usuarios` | Registro; responde `201` con el usuario y el token |
| `POST` | `/sesiones` | Inicio de sesión; responde el usuario y el token |
| `GET` | `/usuarios/{id}` 🔒 | Perfil de la persona del token |
| `PUT` | `/usuarios/{id}` 🔒 | Editar el perfil propio |
| `POST` | `/usuarios/recuperar-clave` | Solicitar recuperar la contraseña |
| `POST` | `/conversaciones` 🔒 | Abrir (o recuperar) la conversación con una emprendedora |
| `GET` | `/conversaciones` 🔒 | Bandeja con el último mensaje y los no leídos |
| `GET` | `/conversaciones/{id}/mensajes` 🔒 | Mensajes de la conversación (`?despuesDe=` para pedir solo los nuevos) |
| `POST` | `/conversaciones/{id}/mensajes` 🔒 | Enviar un mensaje (solo los 2 participantes) |
| `POST` | `/conversaciones/{id}/leida` 🔒 | Marcar como leídos los mensajes de la otra persona |

**Productos** (`backend/productos`, puerto **8082**)

| Método | Ruta | Qué hace |
|---|---|---|
| `GET` | `/salud` | Comprueba que el servicio está arriba |
| `GET` | `/productos/{id}` | Un producto |
| `POST` | `/productos` 🔒 | Crear producto (emprendedora validada) |
| `PUT` | `/productos/{id}` 🔒 | Editar producto (solo la dueña) |
| `DELETE` | `/productos/{id}` 🔒 | Eliminar producto (solo la dueña) |

**Emprendedoras** (`backend/emprendedoras`, puerto **8083**)

| Método | Ruta | Qué hace |
|---|---|---|
| `GET` | `/emprendedoras` | Emprendedoras validadas, con filtros opcionales `region`, `comuna` y `servicio` |
| `GET` | `/emprendedoras/{id}` | Ficha de una emprendedora |
| `GET` | `/emprendedoras/{id}/productos` | Catálogo de una emprendedora |
| `POST` | `/emprendedoras` 🔒 | Crear la ficha propia (la app la envía al registrarse como emprendedora; aparece en Explorar cuando la fundación valida la cuenta) |

En la app, `EnrutadorServicios` envía cada ruta a su servicio según su primera parte: `productos/…` al 8082, `emprendedoras/…` al 8083 y el resto al 8081.

## 5. Pasos para ejecutar

### Requisitos

- Android Studio (con un emulador o un celular) y su JDK.
- IntelliJ IDEA (o cualquier IDE con Maven) y **Java 21** para los microservicios.
- Las credenciales de la base de datos y el `JWT_SECRETO`. **No están en el repositorio**: el equipo las comparte por privado.

### 1. Base de datos (una sola vez)

La base ya está creada en Supabase. Para crearla desde cero, se ejecutan en el SQL Editor de Supabase, en orden, `docs/supabase/esquema.sql`, `validaciones.sql` y `datos_ejemplo.sql`. El detalle está en [`docs/supabase/README.md`](docs/supabase/README.md).

### 2. Microservicios

Clona el repositorio:

```bash
git clone https://github.com/Bruno-M-M/DUOCUC_MOVIL_2026_VINA_006D_AlfonsoPizarro-BenjaminMartinez-BrunoMateluna.git
```

Cada servicio se abre por separado en IntelliJ (`backend/usuarios`, `backend/productos` y `backend/emprendedoras`). En *Run → Edit Configurations → Environment variables* se definen sus variables, y se ejecuta su clase `…Application`:

| Servicio | Variables de entorno |
|---|---|
| usuarios y productos | `DB_URL`, `DB_USUARIO`, `DB_CLAVE`, `JWT_SECRETO` |
| emprendedoras | `SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD`, `JWT_SECRETO` |

`DB_URL` tiene la forma `jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require` (hay un ejemplo en `backend/productos/.env.example`). `JWT_SECRETO` debe ser el mismo en los tres servicios.

También se pueden levantar desde la terminal, en la carpeta del servicio y con las variables ya definidas: `./mvnw spring-boot:run` (en Windows, `mvnw.cmd spring-boot:run`).

Para comprobar que están arriba: `http://localhost:8081/salud` y `http://localhost:8082/salud` responden `{"estado":"ok"}`.

### 3. App

1. En Android Studio, abre la carpeta **`android`** (no la carpeta de más afuera). Es la que contiene `settings.gradle.kts`.
2. Espera a que termine el *Sync* de Gradle. La primera vez necesita internet.
3. Ejecuta con *Run* en el emulador. La app busca los microservicios en `10.0.2.2` (el computador visto desde el emulador).
4. En Android 17, acepta el permiso de **dispositivos cercanos** que pide al abrirse: sin él no puede llegar a `10.0.2.2`.

Opciones en el `gradle.properties` del usuario (no el del repositorio):

- `servidorFalso=true`: la versión de depuración usa `ServidorFalso`, que responde las rutas de `docs/API.md` dentro del teléfono, sin levantar los microservicios. Se puede entrar con `camila@demo.cl` (cliente), `marcela@demo.cl` (emprendedora) o `admin@demo.cl`, con la clave `Textil2026`.
- `urlUsuarios`, `urlProductos` y `urlEmprendedoras`: para usar otra dirección, por ejemplo un celular físico con `adb reverse tcp:8081 tcp:8081` y `urlUsuarios=http://localhost:8081/`.

### Pruebas

App, desde la carpeta `android` (en Windows, `gradlew.bat`):

```bash
./gradlew testDebugUnitTest
```

Microservicios, desde la carpeta de cada uno:

```bash
./mvnw test
```

En usuarios y productos, la cobertura de JaCoCo queda en `target/site/jacoco/index.html`.

## 6. APK firmado y llave (.jks)

La versión *release* se firma con la configuración `signingConfigs.release` de `android/app/build.gradle.kts`. Esta lee los datos de la llave desde `android/keystore.properties`:

```properties
storeFile=<ruta al archivo .jks>
storePassword=...
keyAlias=...
keyPassword=...
```

Si ese archivo no existe, usa las variables de entorno `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD`.

Para generar el APK firmado, desde la carpeta `android`:

```bash
./gradlew assembleRelease
```

El APK queda en `android/app/build/outputs/apk/release/app-release.apk`.

| Archivo | Ubicación en el repositorio |
|---|---|
| APK firmado | `PENDIENTE: ruta del APK` |
| Llave `.jks` | `PENDIENTE: ruta del .jks` |

**Captura del APK firmado:**

![APK firmado](docs/capturas/apk-firmado.png)

**Captura de la llave .jks:**

![Llave jks](docs/capturas/llave-jks.png)

La llave se creó solo para esta asignatura; no se usa para publicar en Google Play.

## Tecnologías

- Kotlin, Android Studio, Jetpack Compose y Material Design 3
- Android 9 o superior (`minSdk` 28)
- Arquitectura MVVM con `StateFlow` y corrutinas
- Navigation Compose para la navegación entre pantallas
- Room para la base de datos local, y `SharedPreferences` para la sesión y el token
- Retrofit y OkHttp para los microservicios y la API externa
- Cámara y galería con `ActivityResultContracts` y un `FileProvider`, sin permisos peligrosos
- Spring Boot 4 con Java 21, Spring Data JPA y JWT (jjwt) en los microservicios
- PostgreSQL en Supabase
- Contraseñas guardadas con hash PBKDF2 y sal, nunca en texto plano
- Pruebas con JUnit, MockK, Turbine, `kotlinx-coroutines-test` y Compose UI Test en la app; JUnit, Mockito, `@WebMvcTest` y JaCoCo en los microservicios

## Estructura del repositorio

```
android/                 proyecto de la app (Android Studio)
backend/usuarios/        microservicio de usuarios (puerto 8081)
backend/productos/       microservicio de productos (puerto 8082)
backend/emprendedoras/   microservicio de emprendedoras (puerto 8083)
docs/API.md              contrato de la API
docs/supabase/           esquema, validaciones y datos de ejemplo de la base
README.md                este archivo
```

Dentro de `android/app/src/main/java/com/fundaciontextil/`:

| Carpeta o archivo | Qué contiene |
|---|---|
| `MainActivity.kt`, `TextilApp.kt` | Punto de entrada de la app y su inicio (permiso de red local y limpieza de fotos que ya no se usan) |
| `data/ServiceLocator.kt` | Arma en un solo lugar la base de datos, Retrofit y los repositorios, y se los entrega a los ViewModels, sin librería de inyección |
| `data/local/` | Base de datos Room (entidades, DAO y datos iniciales) y la sesión guardada |
| `data/model/` | Clases de datos de la app (`Usuario`, `Rol`, `Producto`, regiones y comunas, resultados) |
| `data/remote/` | Retrofit, contrato de la API, interceptores (token y enrutador de servicios) y servidor falso |
| `data/externo/` | Cliente de la API externa de mindicador.cl |
| `data/repository/` | Repositorios: la única puerta entre los ViewModels y los datos |
| `data/seguridad/` | Hash de contraseñas y RUT |
| `data/foto/` | Guardado y reducción de las fotos tomadas con la cámara o elegidas en la galería |
| `ui/auth/` | Inicio de sesión, registros, recuperar contraseña y sus validaciones |
| `ui/explorar/` | Explorar emprendedoras |
| `ui/chat/` | Bandeja de mensajes y conversación |
| `ui/perfil/` | Perfil editable y foto de perfil |
| `ui/producto/` | Publicar y editar productos, y catálogo de la emprendedora |
| `ui/foto/` | Controles compartidos para tomar o elegir una foto |
| `ui/splash/` | Pantalla de inicio |
| `ui/navigation/` | Rutas y navegación con barra inferior |
| `ui/components/` | Componentes reutilizables, como `Campo` (campo de texto con validación) y `SelectorDeLista` |
| `ui/theme/` | Colores de la fundación, tipografía y tema Material 3 |

Cada microservicio tiene las mismas capas: `controller` (HTTP y validación), `service` (reglas del negocio), `repository` (Spring Data JPA), `model` (entidades y DTO), `seguridad` (JWT) y `error` (respuestas `{codigo, mensaje}`).

## Arquitectura

La app sigue **MVVM**: cada capa conoce solo a la que tiene debajo.

```
Pantalla (Compose) ─→ ViewModel ─→ Repositorio ─→ API (Retrofit o ServidorFalso) y Room (DAO)
                                                   │
                                                   └─→ microservicios Spring Boot ─→ PostgreSQL (Supabase)
```

| Capa | Responsabilidad | Ejemplo en el código |
|---|---|---|
| **Pantalla** | Solo dibuja el estado y avisa cuando el usuario toca algo. No decide nada | `RegistroScreen` |
| **Estado (`UiState`)** | Un `data class` con todo lo que la pantalla necesita mostrar, incluidos los errores de cada campo | `RegistroUiState` |
| **ViewModel** | Guarda el estado, contiene la lógica y sobrevive a la rotación de la pantalla | `RegistroViewModel` |
| **Repositorio** | Decide de dónde salen los datos. El ViewModel no sabe si vienen de Room o del servidor | `UsuarioRepositorioConRespaldo` |
| **ServiceLocator** | Crea la base de datos y los repositorios una sola vez y los entrega a los ViewModels mediante una *factory* | `ServiceLocator` |

Reglas del código:

- El `MutableStateFlow` es privado en el ViewModel; la pantalla recibe una versión de solo lectura (`StateFlow`) y la observa con `collectAsStateWithLifecycle`.
- Las validaciones son funciones puras (`ValidacionesRegistro.kt`, `ValidacionesPerfil.kt`, …), fuera de la pantalla, para reutilizarlas en varios formularios y probarlas sin dibujar nada.
- Las funciones que acceden a datos son `suspend` y se lanzan con `viewModelScope`.

### Pruebas con MockK y Turbine

- **MockK** simula dependencias, como `ApiService`. Con `coEvery` se define lo que devuelve una función `suspend` y con `coVerify` se comprueba que se llamó.
- **Turbine** prueba los `Flow` y `StateFlow`. Con `flow.test { awaitItem() }` se revisa cada valor que emite el flujo, en orden.
- **`MainDispatcherRule`** (`app/src/test/.../MainDispatcherRule.kt`) reemplaza el dispatcher principal por uno de prueba. Ponla como `@get:Rule` en cualquier prueba de ViewModel que use corrutinas.

Las pruebas de pantalla y de la base de datos necesitan un emulador o un celular conectado: `./gradlew connectedDebugAndroidTest`.

## Cómo trabajamos

Las tareas se planifican en [Trello](https://trello.com/b/kFvJRnCK/federaciontextil): cada tarjeta es una historia de usuario o una tarea técnica, con su responsable y su checklist. El código sigue un flujo simple, de una rama por tarjeta.

**Ramas**

- `main` siempre compila y es la versión que se podría entregar. Nadie hace commit directo en ella.
- Cada tarjeta tiene su propia rama, creada desde un `main` actualizado y con el mismo nombre que la tarjeta: `feature/HU-37-registro-cliente`, `fix/login-clave-vacia`, `docs/readme-ejecucion`.
- Las ramas duran pocos días. Antes de empezar una tarjeta y a diario mientras se trabaja: `git pull` en `main` y traer los cambios a la rama.

```bash
git switch main
git pull
git switch -c feature/HU-37-registro-cliente
```

**Commits**

- Cada integrante configura en git el correo de **su propia cuenta de GitHub**, para que sus commits queden a su nombre.
- Commits pequeños, con un mensaje técnico que explique qué cambia y por qué, y un prefijo: `feat:` (funcionalidad), `fix:` (corrección), `refactor:`, `test:` o `docs:`. Por ejemplo: `feat: validar el RUT con dígito verificador en el registro`.

**Pull requests**

1. Al terminar, se sube la rama y se abre un *pull request* hacia `main`. El título lleva la tarjeta: «HU-37 · Registro de cliente».
2. **Otra persona del equipo** lo revisa y lo aprueba. Nadie une su propio PR.
3. Se une con *Create a merge commit* o *Rebase and merge* (no *Squash*), para que cada commit conserve su autor.
4. Se borra la rama y la tarjeta pasa a *Hecho* en Trello.

**Archivos que toca todo el equipo**

`libs.versions.toml`, las rutas y la navegación, y el componente `Campo` se unen a `main` primero y rápido, en cambios pequeños. Así los demás parten de ahí y se evitan conflictos.

**Cierre de la entrega**

Pasada la fecha límite de entrega no se sube nada más al repositorio.

## Normas del repositorio

- No se hace `git init` dentro de ninguna subcarpeta.
- Este repositorio es **público**. Nunca se suben contraseñas de la base de datos, el `JWT_SECRETO` ni datos personales reales; las pruebas usan solo datos ficticios o anonimizados (Ley N.º 21.719 y Ley N.º 19.628). La llave del APK sí se sube, porque la pauta lo pide, y es una llave hecha solo para la asignatura.
