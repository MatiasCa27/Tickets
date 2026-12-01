package com.example.tickets

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tickets.network.ImagenDTO
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.TicketDTO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val nombre = intent.getStringExtra("nombre") ?: "Funcionario"
        val usuarioId = intent.getIntExtra("usuarioId", -1)
        val rolId = intent.getIntExtra("rolId", 1)

        setContent {
            PantallaPrincipal(nombre, usuarioId, rolId) {
                val intent = Intent(this@HomeActivity, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(nombre: String, usuarioId: Int, rolId: Int, onCerrarSesion: () -> Unit) {
    val contexto = LocalContext.current
    var menuAbierto by remember { mutableStateOf(value = false) }
    var nombreActual by remember { mutableStateOf(nombre) }
    var tabSeleccionado by remember { mutableIntStateOf(0) }

    val perfilLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            resultado.data?.getStringExtra("nombre")?.let {
                nombreActual = it
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Tickets MPAZ") },
                actions = {
                    IconButton(onClick = { menuAbierto = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Menú")
                    }

                    DropdownMenu(
                        expanded = menuAbierto,
                        onDismissRequest = { menuAbierto = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Cerrar sesión") },
                            onClick = {
                                menuAbierto = false
                                onCerrarSesion()
                            },
                        )
                    }
                },
            )
        },
        bottomBar = {
            BottomAppBar(
                actions = {
                    IconButton(
                        onClick = { tabSeleccionado = 0 },
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = "Inicio")
                    }

                    IconButton(
                        onClick = {
                            val intent = Intent(contexto, PerfilActivity::class.java)
                            intent.putExtra("usuarioId", usuarioId)
                            perfilLauncher.launch(intent)
                        },
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = "Perfil")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            @Suppress("DEPRECATION")
            TabRow(selectedTabIndex = tabSeleccionado) {
                Tab(
                    selected = tabSeleccionado == 0,
                    onClick = { tabSeleccionado = 0 },
                    text = { Text(if (rolId == 2) "Tickets" else "Mis Tickets") },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                )
                Tab(
                    selected = tabSeleccionado == 1,
                    onClick = { tabSeleccionado = 1 },
                    text = { Text("Crear Ticket") },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                )
            }

            if (tabSeleccionado == 0) {
                SeccionListaTickets(nombreActual = nombreActual, usuarioId = usuarioId, esAdmin = rolId == 2)
            } else {
                SeccionCrearTicket(usuarioId = usuarioId) {
                    tabSeleccionado = 0
                }
            }
        }
    }
}

@Composable
fun SeccionListaTickets(nombreActual: String, usuarioId: Int, esAdmin: Boolean) {
    val scope = rememberCoroutineScope()
    var tickets by remember { mutableStateOf<List<TicketDTO>>(emptyList()) }
    var cargando by remember { mutableStateOf(value = true) }
    var mensaje by remember { mutableStateOf("") }
    var ticketSeleccionado by remember { mutableStateOf<TicketDTO?>(null) }
    var filtroEstado by remember { mutableStateOf("todos") }

    val cargarTickets = {
        cargando = true
        mensaje = ""
        scope.launch {
            try {
                val apiService = RetrofitClient.getTicketsApiService()
                tickets = if (esAdmin) {
                    apiService.getTickets()
                } else if (usuarioId > 0) {
                    apiService.getTicketsPorUsuario(usuarioId).filter { it.usuarioId == usuarioId }
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                mensaje = "No se pudieron obtener los tickets de la API: ${e.localizedMessage}"
            } finally {
                cargando = false
            }
        }
    }

    LaunchedEffect(usuarioId) {
        cargarTickets()
    }

    val detalleActual = ticketSeleccionado
    if (detalleActual != null) {
        SeccionDetalleTicket(
            ticketInicial = detalleActual,
            esAdmin = esAdmin,
            onTicketActualizado = { actualizado ->
                ticketSeleccionado = actualizado
                tickets = tickets.map {
                    if (it.ticketId != null && it.ticketId == actualizado.ticketId) actualizado else it
                }
            },
            onVolver = {
                ticketSeleccionado = null
                cargarTickets()
            },
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        Text("Bienvenido, $nombreActual", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            if (esAdmin) "Gestión de todos los tickets" else "Mis solicitudes registradas",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))

        if (esAdmin) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filtros = listOf("todos" to "Todos") + ESTADOS_TICKET.map { it to formatearEstadoTicket(it) }
                filtros.forEach { (clave, etiqueta) ->
                    FilterChip(
                        selected = filtroEstado == clave,
                        onClick = { filtroEstado = clave },
                        label = { Text(etiqueta) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (cargando) {
            Text("Cargando tickets...")
        } else if (mensaje.isNotEmpty()) {
            Text(mensaje, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { cargarTickets() }) {
                Text("Reintentar")
            }
        } else {
            val ticketsVisibles = if (esAdmin) {
                if (filtroEstado == "todos") {
                    tickets
                } else {
                    tickets.filter { it.ticketEstado.equals(filtroEstado, ignoreCase = true) }
                }
            } else {
                tickets
            }

            if (ticketsVisibles.isEmpty()) {
                Text(
                    if (tickets.isEmpty()) {
                        "No tienes tickets registrados aún."
                    } else {
                        "No hay tickets en el estado seleccionado."
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ticketsVisibles) { ticket ->
                        ItemTicket(
                            ticket = ticket,
                            esAdmin = esAdmin,
                            onAbrirDetalle = { ticketSeleccionado = ticket },
                            onAsignarPrioridad = { id, nuevaPrioridad ->
                                scope.launch {
                                    try {
                                        RetrofitClient.getTicketsApiService().actualizarTicket(
                                            id,
                                            ticket.copy(ticketPrioridad = nuevaPrioridad),
                                        )
                                        cargarTickets()
                                    } catch (e: Exception) {
                                        mensaje = "No se pudo actualizar la prioridad: ${e.localizedMessage}"
                                    }
                                }
                            },
                            onEliminar = { id ->
                                scope.launch {
                                    try {
                                        val response = RetrofitClient.getTicketsApiService().eliminarTicket(id)
                                        if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code()}")
                                        cargarTickets()
                                    } catch (e: Exception) {
                                        mensaje = "No se pudo eliminar el ticket: ${e.localizedMessage}"
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ItemTicket(
    ticket: TicketDTO,
    esAdmin: Boolean,
    onAbrirDetalle: () -> Unit,
    onAsignarPrioridad: (Int, Int) -> Unit,
    onEliminar: (Int) -> Unit,
) {
    var mostrarDialogoPrioridad by remember { mutableStateOf(false) }
    var prioridadSeleccionada by remember(ticket.ticketId, ticket.ticketPrioridad) {
        mutableIntStateOf(
            if (ticket.ticketPrioridad in 1..3) ticket.ticketPrioridad!! else 1,
        )
    }

    if (mostrarDialogoPrioridad) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoPrioridad = false },
            title = { Text("Asignar prioridad") },
            text = {
                Column {
                    listOf(
                        1 to "Baja (1)",
                        2 to "Media (2)",
                        3 to "Alta (3)",
                    ).forEach { (valor, etiqueta) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = prioridadSeleccionada == valor,
                                onClick = { prioridadSeleccionada = valor },
                            )
                            Text(etiqueta)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ticket.ticketId?.let { id ->
                            onAsignarPrioridad(id, prioridadSeleccionada)
                        }
                        mostrarDialogoPrioridad = false
                    },
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoPrioridad = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    Card(
        onClick = onAbrirDetalle,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(ticket.ticketTitulo, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                text = ticket.ticketDescripcion,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Ubicación: ${ticket.ticketUbicacion}", style = MaterialTheme.typography.bodySmall)
                Text("Prioridad: ${formatearPrioridadTicket(ticket.ticketPrioridad)}", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Estado: ${formatearEstadoTicket(ticket.ticketEstado)}",
                style = MaterialTheme.typography.labelMedium,
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onAbrirDetalle) {
                    Text("Ver detalle")
                }
                if (esAdmin) {
                    ticket.ticketId?.let { id ->
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { mostrarDialogoPrioridad = true },
                        ) {
                            Text("Prioridad")
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onEliminar(id) },
                        ) {
                            Text("Eliminar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SeccionCrearTicket(usuarioId: Int, onTicketCreado: () -> Unit) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var prioridad by remember { mutableIntStateOf(0) } // La prioridad la asigna el administrador
    var ubicacion by remember { mutableStateOf("") }
    var imagenUrl by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var archivoFotoActual by remember { mutableStateOf<File?>(null) }
    var subiendoImagen by remember { mutableStateOf(value = false) }
    var mensajeImagen by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var guardando by remember { mutableStateOf(value = false) }

    val camaraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { exito ->
        val archivoOrigen = archivoFotoActual
        if (exito && archivoOrigen != null) {
            subiendoImagen = true
            mensajeImagen = "Procesando y subiendo fotografía a ImgBB..."
            mensaje = ""
            scope.launch {
                var archivoUpload: File? = null
                try {
                    val foto = withContext(Dispatchers.IO) {
                        prepararFotoParaSubida(archivoOrigen)
                    }
                    archivoUpload = foto.archivoJpeg
                    previewBitmap = foto.previewBitmap

                    val apiKey = BuildConfig.IMGBB_API_KEY
                    if (apiKey.isBlank()) {
                        mensajeImagen = "Falta configurar IMGBB_API_KEY en local.properties"
                    } else {
                        val requestBody = foto.archivoJpeg.asRequestBody("image/jpeg".toMediaType())
                        val part = MultipartBody.Part.createFormData(
                            "image",
                            foto.archivoJpeg.name,
                            requestBody,
                        )
                        val respuesta = withContext(Dispatchers.IO) {
                            RetrofitClient.getImgBbApiService().subirImagen(apiKey, part)
                        }
                        val urlRecibida = respuesta.data?.url ?: respuesta.data?.displayUrl
                        if (respuesta.success && !urlRecibida.isNullOrBlank()) {
                            imagenUrl = urlRecibida
                            mensajeImagen = "Fotografía subida a ImgBB correctamente"
                        } else {
                            mensajeImagen = "ImgBB no devolvió un enlace válido"
                        }
                    }
                } catch (e: Exception) {
                    mensajeImagen = "Error al subir fotografía a ImgBB: ${e.localizedMessage ?: "Error de red"}"
                } finally {
                    withContext(Dispatchers.IO) {
                        archivoOrigen.delete()
                        archivoUpload?.delete()
                    }
                    subiendoImagen = false
                }
            }
        } else {
            archivoOrigen?.delete()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Nuevo Ticket de Mantención", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = titulo,
            onValueChange = { titulo = it },
            label = { Text("Título (4-40 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción (4-200 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = ubicacion,
            onValueChange = { ubicacion = it },
            label = { Text("Ubicación (4-200 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        Text("La prioridad será asignada por un administrador.", style = MaterialTheme.typography.bodySmall)
        /* Prioridad reservada para gestión administrativa.
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = prioridad == 1, onClick = { prioridad = 1 })
            Text("Baja (1)")
            Spacer(Modifier.width(12.dp))
            RadioButton(selected = prioridad == 2, onClick = { prioridad = 2 })
            Text("Media (2)")
            Spacer(Modifier.width(12.dp))
            RadioButton(selected = prioridad == 3, onClick = { prioridad = 3 })
            Text("Alta (3)")
        }
        */
        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                try {
                    val (archivo, uri) = crearArchivoFotoTemporal(contexto)
                    archivoFotoActual = archivo
                    camaraLauncher.launch(uri)
                } catch (e: Exception) {
                    mensajeImagen = "No se pudo abrir la cámara: ${e.localizedMessage}"
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !subiendoImagen && !guardando,
        ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (subiendoImagen) "Subiendo fotografía..." else "Tomar fotografía")
        }

        if (subiendoImagen) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        previewBitmap?.let { bitmap ->
            Spacer(Modifier.height(12.dp))
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Vista previa de fotografía",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentScale = ContentScale.Crop,
            )
        }

        if (mensajeImagen.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = mensajeImagen,
                style = MaterialTheme.typography.bodySmall,
                color = if (imagenUrl.isNotBlank() && !subiendoImagen) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = imagenUrl,
            onValueChange = { imagenUrl = it },
            label = { Text("URL de imagen adjunta (ImgBB)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                when {
                    (titulo.trim().length !in 4..40) ->
                        mensaje = "El título debe tener entre 4 y 40 caracteres"
                    (descripcion.trim().length !in 4..200) ->
                        mensaje = "La descripción debe tener entre 4 y 200 caracteres"
                    (ubicacion.trim().length !in 4..200) ->
                        mensaje = "La ubicación debe tener entre 4 y 200 caracteres"
                    imagenUrl.isBlank() || imagenUrl.length > 500 ->
                        mensaje = "Debe tomar una fotografía (o ingresar una URL válida de máx 500 caracteres)"
                    else -> {
                        guardando = true
                        mensaje = ""
                        scope.launch {
                            try {
                                val apiService = RetrofitClient.getTicketsApiService()

                                // Paso 1: Crear imagen en POST /api/imagenes para obtener imagen_id
                                val imagenReq = ImagenDTO(imagenUrl = imagenUrl.trim())
                                val imagenId = apiService.crearImagen(imagenReq).imagenId
                                    ?: throw IllegalStateException("La API no retornó un imagen_id válido")

                                // Paso 2: Crear ticket en POST /api/tickets enviando el imagen_id y usuario_id
                                val ticketReq = TicketDTO(
                                    ticketTitulo = titulo.trim(),
                                    ticketDescripcion = descripcion.trim(),
                                    ticketEstado = "no revisado",
                                    ticketPrioridad = prioridad,
                                    ticketUbicacion = ubicacion.trim(),
                                    imagenId = imagenId,
                                    usuarioId = if (usuarioId > 0) usuarioId else null,
                                )
                                apiService.crearTicket(ticketReq)

                                Toast.makeText(
                                    contexto,
                                    "Ticket creado correctamente",
                                    Toast.LENGTH_SHORT,
                                ).show()
                                onTicketCreado()
                            } catch (e: Exception) {
                                mensaje = "Error al crear ticket en la API: ${e.localizedMessage ?: "Error de red"}"
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardando && !subiendoImagen,
        ) {
            Text(if (guardando) "Creando ticket..." else "Enviar Ticket")
        }

        if (mensaje.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(mensaje, color = MaterialTheme.colorScheme.error)
        }
    }
}
