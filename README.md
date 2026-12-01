# Tickets MPAZ

Aplicación móvil desarrollada en Android Studio para la **Escuela Escritora Marcela Paz** (asignatura *Desarrollo de Aplicaciones Móviles* — Duoc UC) orientada a la gestión de solicitudes de mantención (tickets) con fotografía adjunta, roles de usuario y conexión a APIs REST en Render con base de datos en NeonDB.

## Integrantes

- Matías Cabezas
- José Lobos

## Tecnologías utilizadas

- **Lenguaje:** Kotlin
- **Interfaz gráfica:** Jetpack Compose y Material 3
- **Consumo de APIs:** Retrofit 2, Gson y OkHttp (APIs en Render + ImgBB)
- **Carga de imágenes:** Coil Compose (`io.coil-kt:coil-compose`)
- **Cámara y archivos temporales:** `ActivityResultContracts.TakePicture` y `FileProvider`

---

## Documentación del Código

### 1. Entrada y Autenticación

#### `MainActivity.kt`
- **`MainActivity.onCreate`**: Punto de inicio de la app. Habilita el modo pantalla completa (edge-to-edge) y carga `PantallaBienvenida`.
- **`PantallaBienvenida`**: Pantalla inicial con el título del sistema y dos botones de navegación: **Iniciar sesión** (abre `LoginActivity`) y **Registrarse** (abre `RegistroActivity`).

#### `RegistroActivity.kt`
- **`RegistroActivity.onCreate`**: Muestra el formulario de registro dentro de un `Scaffold` y cierra la pantalla al volver.
- **`PantallaRegistro`**: Formulario de creación de cuenta (nombre, correo, contraseña y confirmación).
  - **Bloque de validaciones**: Verifica campos vacíos, longitudes permitidas, formato de correo y coincidencia de contraseñas.
  - **Bloque `ejecutarRegistro`**: Consulta `getUsuarios()` para comprobar que el correo no exista y registra al usuario con `crearUsuario()`, asignándole siempre `rolId = 1` (usuario normal).

#### `LoginActivity.kt`
- **`LoginActivity.onCreate`**: Muestra `PantallaLogin`. Cuando el inicio de sesión es exitoso, abre `HomeActivity` enviando `usuarioId`, `nombre` y `rolId`.
- **`PantallaLogin`**: Formulario de acceso con correo y contraseña.
  - **Bloque `ejecutarLogin`**: Obtiene la lista de usuarios desde la API (`getUsuarios()`), busca el correo ingresado, valida la contraseña y pasa los datos a `HomeActivity` (si `rolId` es nulo, usa `1` por defecto).

---

### 2. Pantalla Principal, Tickets y Perfil

#### `HomeActivity.kt`
- **`HomeActivity.onCreate`**: Recibe `nombre`, `usuarioId` y `rolId` desde el `Intent`. Configura `PantallaPrincipal` y la acción de cerrar sesión (limpia el historial y vuelve a `MainActivity`).
- **`PantallaPrincipal`**: Contenedor principal de la app:
  - **Barra superior (`TopAppBar`)**: Título y menú de 3 puntos con la opción **Cerrar sesión**.
  - **Barra inferior (`BottomAppBar`)**: Accesos directos a **Inicio** y **Perfil** (`PerfilActivity`, esperando resultado para actualizar el nombre mostrado).
  - **Pestañas (`TabRow`)**: Alterna entre la lista de tickets (**Tickets** / **Mis Tickets**) y **Crear Ticket**.
- **`SeccionListaTickets`**: Administra el listado según el rol (`esAdmin = rolId == 2`):
  - **Bloque `cargarTickets`**: Si es administrador, trae todos los tickets (`getTickets()`); si es usuario normal, trae solo los suyos (`getTicketsPorUsuario(usuarioId)`).
  - **Bloque de filtros (solo admin)**: Chips para filtrar por *Todos*, *No revisado*, *Revisado*, *En proceso* y *Resuelto*.
  - **Navegación a detalle**: Al tocar un ticket abre `SeccionDetalleTicket` y actualiza la lista al regresar.
- **`ItemTicket`**: Tarjeta resumida de un ticket (título, descripción corta, ubicación, prioridad y estado). Todos pueden pulsar **Ver detalle**; los administradores ven además **Prioridad** (diálogo rápido) y **Eliminar**.
- **`SeccionCrearTicket`**: Formulario para crear una nueva solicitud:
  - **Bloque `camaraLauncher`**: Abre la cámara, procesa la foto con `prepararFotoParaSubida()` y la sube a ImgBB (`subirImagen()`), guardando la URL resultante.
  - **Bloque de envío**: Valida los campos, registra primero la imagen en `POST /api/imagenes` (`crearImagen()`) para obtener `imagen_id` y luego crea el ticket en `POST /api/tickets` (`crearTicket()`) con estado inicial `"no revisado"` y prioridad `0`.

#### `DetalleTicket.kt`
- **`ESTADOS_TICKET`**: Lista fija con los 4 estados válidos: `"no revisado"`, `"revisado"`, `"en proceso"` y `"resuelto"`.
- **`formatearEstadoTicket` / `formatearPrioridadTicket`**: Convierten los valores recibidos de la API a textos legibles en la interfaz.
- **`SeccionDetalleTicket`**: Pantalla de detalle completo de un ticket (título, estado, prioridad, ubicación, descripción completa e imagen).
  - **Bloque carga de imagen (`LaunchedEffect`)**: Consulta `getImagen(imagenId)` y muestra la fotografía mediante Coil (`SubcomposeAsyncImage`).
  - **Bloque cambio automático a revisado (`LaunchedEffect`)**: Si entra un administrador y el ticket está en `"no revisado"`, llama automáticamente a `actualizarTicket()` para pasarlo a `"revisado"`.
  - **Bloque gestión de administrador (solo `esAdmin`)**: Permite seleccionar cualquiera de los 4 estados y prioridades (`0` a `3`) y guardar en la API con `actualizarTicket()`. Los usuarios normales ven el ticket en modo solo lectura.

#### `PerfilActivity.kt`
- **`PerfilActivity.onCreate`**: Recibe `usuarioId`, abre `PantallaPerfil` y devuelve el nuevo nombre a `HomeActivity` al guardar.
- **`PantallaPerfil`**:
  - **Bloque `cargarPerfil`**: Obtiene los datos actuales del usuario desde `getUsuario(usuarioId)`.
  - **Bloque de actualización**: Valida el nombre (el correo es solo informativo) y guarda los cambios en la API con `actualizarUsuario()`.

---

### 3. Manejo de Fotografías

#### `AlmacenamientoFotos.kt`
- **`FotoCapturada`**: Modelo auxiliar que agrupa el archivo JPEG final y el `Bitmap` para vista previa.
- **`crearArchivoFotoTemporal`**: Crea un archivo temporal en `cacheDir/fotos_tickets/` y genera su `Uri` mediante `FileProvider` para que la cámara guarde la foto.
- **`prepararFotoParaSubida`**: Reduce la resolución si la imagen supera los 1600 px, corrige la rotación y la comprime en JPEG al 85%.
- **`rotarSegunExif`**: Lee los metadatos EXIF del archivo y gira el `Bitmap` si la cámara guardó la foto rotada.

---

### 4. Capa de Red (`network/`)

#### `RetrofitClient.kt`
- **Configuración HTTP**: Define un `OkHttpClient` único con timeout de 60 segundos (pensado para arranques en frío de Render) y registro de peticiones (`HttpLoggingInterceptor`).
- **`getUsuariosApiService`**: Cliente Retrofit apuntando a `https://api-mpaz.onrender.com/` (usuarios y roles).
- **`getTicketsApiService`**: Cliente Retrofit apuntando a `https://api-mpaz-1.onrender.com/` (tickets e imágenes).
- **`getImgBbApiService`**: Cliente Retrofit apuntando a `https://api.imgbb.com/` (subida de imágenes).

#### `ApiModels.kt`
- **`RolDTO` / `UsuarioDTO`**: Estructuras JSON para roles y usuarios.
- **`ImagenDTO` / `TicketDTO`**: Estructuras JSON para imágenes y tickets (estado inicial `"no revisado"` y prioridad inicial `0`).
- **`ImgBbResponseDTO` / `ImgBbDataDTO`**: Respuesta de la API de ImgBB con la URL pública de la imagen subida.

#### `UsuariosApiService.kt`
- Define las operaciones REST (`GET`, `POST`, `PUT`, `DELETE`) para `api/roles` y `api/usuarios`.

#### `TicketsApiService.kt`
- Define las operaciones REST para `api/imagenes` y `api/tickets`, incluyendo `getTicketsPorUsuario` (`GET api/tickets/usuario/{usuarioId}`).

#### `ImgBbApiService.kt`
- **`subirImagen`**: Envía una imagen en formato multipart (`POST 1/upload`) usando la API key configurada en `local.properties`.

---

### 5. Tema y Archivos Auxiliares

#### `ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`)
- Define la paleta de colores, la tipografía base y el composable `TicketsTheme` con soporte para modo claro/oscuro y colores dinámicos en Android 12+.

#### Archivos de versiones anteriores (sin uso activo)
- **`Seguridad.kt`**: Utilidad antigua para hashing de contraseñas (antes de migrar a la API).
- **`network/LocalNetworkPermission.kt`**: Utilidad antigua para permiso de red local (cuando la API corría en servidor local).

---

## Requisitos y ejecución

1. Clonar el repositorio y abrir la carpeta del proyecto en **Android Studio**.
2. Configurar `IMGBB_API_KEY=tu_clave` en `local.properties` para habilitar la subida de fotografías a ImgBB.
3. Esperar la sincronización de Gradle.
4. Conectar un dispositivo Android (Android 8.0 / API 26 o superior) o iniciar un emulador y ejecutar la configuración **`app`**.
