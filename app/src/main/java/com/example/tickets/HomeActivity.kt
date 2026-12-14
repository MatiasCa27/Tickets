package com.example.tickets

import android.app.Activity
import com.example.tickets.offline.Conectividad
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
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.TicketDTO
import com.example.tickets.offline.GestorOffline
import com.example.tickets.offline.OperacionPendiente
import com.example.tickets.offline.ResultadoEnvio
import com.example.tickets.offline.SincronizacionWorker
import com.example.tickets.offline.TipoOperacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.IOException

class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val nombre = intent.getStringExtra("nombre") ?: "Funcionario"
        val usuarioId = intent.getIntExtra("usuarioId", -1)
        val rolId = intent.getIntExtra("rolId", 1)
        if (GestorOffline.obtener(this).pendientes().isNotEmpty()) {
            SincronizacionWorker.programar(this)
        }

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
    val contexto = LocalContext.current
    val gestor = remember { GestorOffline.obtener(contexto) }
    val scope = rememberCoroutineScope()
    var tickets by remember { mutableStateOf<List<TicketDTO>>(emptyList()) }
    var cargando by remember { mutableStateOf(value = true) }
    var mensaje by remember { mutableStateOf("") }
    var avisoSinConexion by remember { mutableStateOf(value = false) }
    var pendientes by remember { mutableStateOf<List<OperacionPendiente>>(emptyList()) }
    var sincronizando by remember { mutableStateOf(value = false) }
    var ticketSeleccionado by remember { mutableStateOf<TicketDTO?>(null) }
    var filtroEstado by remember { mutableStateOf("todos") }
    val claveCache = if (esAdmin) "admin" else "usuario_$usuarioId"

    val cargarTickets = {
        cargando = true
        mensaje = ""
        avisoSinConexion = false
        scope.launch {
            try {
                if (gestor.pendientes().isNotEmpty() && Conectividad.hayInternet(contexto)) {
                    gestor.sincronizar()
                }
                val apiService = RetrofitClient.getTicketsApiService()
                val recibidos = if (esAdmin) {
                    apiService.getTickets()
                } else if (usuarioId > 0) {
                    apiService.getTicketsPorUsuario(usuarioId).filter { it.usuarioId == usuarioId }
                } else {
                    emptyList()
                }
                gestor.guardarEnCache(claveCache, recibidos)
                tickets = gestor.conPendientesAplicados(recibidos)
            } catch (e: Exception) {
                val guardados = gestor.leerDeCache(claveCache)
                if (guardados != null) {
                    tickets = gestor.conPendientesAplicados(guardados)
                    avisoSinConexion = true
                } else {
                    mensaje = "No se pudieron obtener los tickets de la API: ${e.localizedMessage}"
                }
            } finally {
                pendientes = gestor.pendientes()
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
            usuarioId = usuarioId,
            onTicketActualizado = { actualizado ->
                ticketSeleccionado = actualizado
                tickets = tickets.map {
                    if (it.ticketId != null && it.ticketId == actualizado.ticketId) actualizado else it
                }
                pendientes = gestor.pendientes()
            },
            onEliminado = {
                ticketSeleccionado = null
                cargarTickets()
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

        if (pendientes.isNotEmpty()) {
            BannerPendientes(
                pendientes = pendientes,
                sincronizando = sincronizando,
                onSincronizar = {
                    sincronizando = true
                    scope.launch {
                        try {
                            if (Conectividad.hayInternet(contexto)) {
                                val resultado = gestor.sincronizar()
                                if (resultado.descartadas > 0) {
                                    Toast.makeText(
                                        contexto,
                                        "El servidor rechazó ${resultado.descartadas} cambio(s) pendiente(s)",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                                cargarTickets()
                            } else {
                                Toast.makeText(
                                    contexto,
                                    "Sigues sin conexión a internet",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        } finally {
                            pendientes = gestor.pendientes()
                            sincronizando = false
                        }
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
        }

        if (avisoSinConexion) {
            Text(
                "Sin conexión: se muestran los últimos datos guardados.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(8.dp))
        }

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
                                    val actualizado = ticket.copy(ticketPrioridad = nuevaPrioridad)
                                    try {
                                        val resultado = gestor.encolarActualizacion(actualizado)
                                        tickets = tickets.map { if (it.ticketId == id) actualizado else it }
                                        pendientes = gestor.pendientes()
                                        when (resultado) {
                                            ResultadoEnvio.ENVIADO -> Unit
                                            ResultadoEnvio.GUARDADO_PARA_DESPUES -> Toast.makeText(
                                                contexto,
                                                "Sin conexión: el cambio se guardó y se enviará automáticamente",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                            ResultadoEnvio.RECHAZADO -> {
                                                mensaje = "El servidor rechazó el cambio de prioridad"
                                                cargarTickets()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        mensaje = "No se pudo actualizar la prioridad: ${e.localizedMessage}"
                                    }
                                }
                            },
                            onEliminar = { id ->
                                scope.launch {
                                    if (!Conectividad.hayInternet(contexto)) {
                                        Toast.makeText(
                                            contexto,
                                            "Se necesita conexión a internet para eliminar un ticket",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    } else {
                                        try {
                                            val response = RetrofitClient.getTicketsApiService()
                                                .eliminarTicket(id, usuarioId)
                                            when {
                                                response.isSuccessful || response.code() == 404 -> {
                                                    Toast.makeText(
                                                        contexto,
                                                        "Ticket eliminado",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                    cargarTickets()
                                                }
                                                response.code() == 403 ->
                                                    mensaje = "No tienes permisos de administrador para eliminar tickets"
                                                else ->
                                                    mensaje = "No se pudo eliminar el ticket: HTTP ${response.code()}"
                                            }
                                        } catch (e: Exception) {
                                            mensaje = "No se pudo eliminar el ticket: ${e.localizedMessage}"
                                        }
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
fun BannerPendientes(
    pendientes: List<OperacionPendiente>,
    sincronizando: Boolean,
    onSincronizar: () -> Unit,
) {
    val creaciones = pendientes.filter { it.tipo == TipoOperacion.CREAR_TICKET }
    val cambios = pendientes.count { it.tipo == TipoOperacion.ACTUALIZAR_TICKET }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "Pendientes de sincronizar: ${pendientes.size}",
                style = MaterialTheme.typography.titleSmall,
            )
            if (creaciones.isNotEmpty()) {
                Text(
                    "Tickets por enviar: " + creaciones.joinToString { it.ticket.ticketTitulo },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (cambios > 0) {
                Text(
                    "Cambios por enviar: $cambios",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onSincronizar, enabled = !sincronizando) {
                Text(if (sincronizando) "Sincronizando..." else "Sincronizar ahora")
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
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }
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

    if (mostrarDialogoEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoEliminar = false },
            title = { Text("Eliminar ticket") },
            text = {
                Text("¿Seguro que deseas eliminar \"${ticket.ticketTitulo}\"? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoEliminar = false
                        ticket.ticketId?.let { id -> onEliminar(id) }
                    },
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoEliminar = false }) {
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
                    ticket.ticketId?.let {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { mostrarDialogoPrioridad = true },
                        ) {
                            Text("Prioridad")
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { mostrarDialogoEliminar = true },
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
    val gestor = remember { GestorOffline.obtener(contexto) }
    val scope = rememberCoroutineScope()
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var prioridad by remember { mutableIntStateOf(0) } // La prioridad la asigna el administrador
    var ubicacion by remember { mutableStateOf("") }
    var imagenUrl by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var archivoFotoActual by remember { mutableStateOf<File?>(null) }
    var archivoFotoPendiente by remember { mutableStateOf<File?>(null) }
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
            mensajeImagen = "Procesando fotografía..."
            mensaje = ""
            scope.launch {
                var archivoUpload: File? = null
                var conservarUpload = false
                try {
                    withContext(Dispatchers.IO) { archivoFotoPendiente?.delete() }
                    archivoFotoPendiente = null
                    imagenUrl = ""

                    val foto = withContext(Dispatchers.IO) {
                        prepararFotoParaSubida(archivoOrigen)
                    }
                    archivoUpload = foto.archivoJpeg
                    previewBitmap = foto.previewBitmap

                    val apiKey = BuildConfig.IMGBB_API_KEY
                    if (apiKey.isBlank()) {
                        mensajeImagen = "Falta configurar IMGBB_API_KEY en local.properties"
                    } else if (!Conectividad.hayInternet(contexto)) {
                        conservarUpload = true
                        archivoFotoPendiente = foto.archivoJpeg
                        mensajeImagen = "Sin conexión: la fotografía se guardó en el teléfono y se subirá cuando vuelva internet"
                    } else {
                        try {
                            mensajeImagen = "Subiendo fotografía a ImgBB..."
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
                        } catch (e: IOException) {
                            conservarUpload = true
                            archivoFotoPendiente = foto.archivoJpeg
                            mensajeImagen = "No se pudo subir la fotografía ahora; se enviará cuando haya conexión"
                        }
                    }
                } catch (e: Exception) {
                    mensajeImagen = "Error al subir fotografía a ImgBB: ${e.localizedMessage ?: "Error de red"}"
                } finally {
                    withContext(Dispatchers.IO) {
                        archivoOrigen.delete()
                        if (!conservarUpload) archivoUpload?.delete()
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
            Text(if (subiendoImagen) "Procesando fotografía..." else "Tomar fotografía")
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
                color = if ((imagenUrl.isNotBlank() || archivoFotoPendiente != null) && !subiendoImagen) {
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
                val errorValidacion = validarNuevoTicket(
                    titulo = titulo,
                    descripcion = descripcion,
                    ubicacion = ubicacion,
                    imagenUrl = imagenUrl,
                    tieneFotoPendiente = archivoFotoPendiente != null,
                )
                if (errorValidacion != null) {
                    mensaje = errorValidacion
                } else {
                    guardando = true
                    mensaje = ""
                    scope.launch {
                        try {
                            val ticketReq = TicketDTO(
                                ticketTitulo = titulo.trim(),
                                ticketDescripcion = descripcion.trim(),
                                ticketEstado = "no revisado",
                                ticketPrioridad = prioridad,
                                ticketUbicacion = ubicacion.trim(),
                                imagenId = 0,
                                usuarioId = if (usuarioId > 0) usuarioId else null,
                            )
                            val urlFinal = imagenUrl.trim().ifBlank { null }
                            val fotoPendiente = archivoFotoPendiente
                            val rutaFoto = if (urlFinal == null && fotoPendiente != null) {
                                withContext(Dispatchers.IO) {
                                    guardarFotoPendiente(contexto, fotoPendiente).absolutePath
                                }
                            } else {
                                null
                            }

                            when (gestor.encolarCreacion(ticketReq, rutaFoto, urlFinal)) {
                                ResultadoEnvio.ENVIADO -> {
                                    Toast.makeText(contexto, "Ticket creado correctamente", Toast.LENGTH_SHORT).show()
                                    onTicketCreado()
                                }
                                ResultadoEnvio.GUARDADO_PARA_DESPUES -> {
                                    Toast.makeText(
                                        contexto,
                                        "Sin conexión: el ticket se guardó y se subirá automáticamente",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    onTicketCreado()
                                }
                                ResultadoEnvio.RECHAZADO -> {
                                    if (rutaFoto != null) {
                                        // La foto ya se movió y se borro: hay que volver a tomarla
                                        archivoFotoPendiente = null
                                        previewBitmap = null
                                        mensajeImagen = ""
                                        mensaje = "El servidor rechazó el ticket. Revisa los datos y vuelve a tomar la fotografía."
                                    } else {
                                        mensaje = "El servidor rechazó el ticket. Revisa los datos e inténtalo de nuevo."
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            mensaje = "Error al guardar el ticket: ${e.localizedMessage ?: "Error desconocido"}"
                        } finally {
                            guardando = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardando && !subiendoImagen,
        ) {
            Text(if (guardando) "Guardando ticket..." else "Enviar Ticket")
        }

        if (mensaje.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(mensaje, color = MaterialTheme.colorScheme.error)
        }
    }
}