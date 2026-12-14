package com.example.tickets

import androidx.activity.compose.BackHandler
import com.example.tickets.offline.Conectividad
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.TicketDTO
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.example.tickets.offline.GestorOffline
import com.example.tickets.offline.ResultadoEnvio

val ESTADOS_TICKET = listOf("no revisado", "revisado", "en proceso", "resuelto")

fun formatearEstadoTicket(estado: String?): String = when (estado?.trim()?.lowercase()) {
    null, "", "no revisado" -> "No revisado"
    "revisado" -> "Revisado"
    "en proceso" -> "En proceso"
    "resuelto" -> "Resuelto"
    else -> estado
}

fun formatearPrioridadTicket(prioridad: Int?): String = when (prioridad) {
    null, 0 -> "Sin asignar (0)"
    1 -> "Baja (1)"
    2 -> "Media (2)"
    3 -> "Alta (3)"
    else -> prioridad.toString()
}

private fun mensajeSegunResultado(exito: String, resultado: ResultadoEnvio): String = when (resultado) {
    ResultadoEnvio.ENVIADO -> exito
    ResultadoEnvio.GUARDADO_PARA_DESPUES ->
        "Sin conexión: el cambio se guardó y se enviará cuando vuelva internet"
    ResultadoEnvio.RECHAZADO ->
        "El servidor rechazó el cambio (es posible que el ticket ya no exista)"
}

@Composable
fun SeccionDetalleTicket(
    ticketInicial: TicketDTO,
    esAdmin: Boolean,
    usuarioId: Int,
    onTicketActualizado: (TicketDTO) -> Unit,
    onEliminado: () -> Unit,
    onVolver: () -> Unit,
) {
    BackHandler(onBack = onVolver)

    val contexto = LocalContext.current
    val gestor = remember { GestorOffline.obtener(contexto) }
    val scope = rememberCoroutineScope()

    var ticket by remember(ticketInicial.ticketId) { mutableStateOf(ticketInicial) }
    var imagenUrl by remember(ticketInicial.ticketId) { mutableStateOf<String?>(null) }
    var cargandoImagen by remember(ticketInicial.ticketId) { mutableStateOf(true) }
    var errorImagen by remember(ticketInicial.ticketId) { mutableStateOf("") }

    var estadoSeleccionado by remember(ticket.ticketId, ticket.ticketEstado) {
        mutableStateOf(ticket.ticketEstado?.trim()?.lowercase() ?: "no revisado")
    }
    var prioridadSeleccionada by remember(ticket.ticketId, ticket.ticketPrioridad) {
        mutableIntStateOf(ticket.ticketPrioridad ?: 0)
    }
    var actualizando by remember { mutableStateOf(false) }
    var mensajeGestion by remember { mutableStateOf("") }
    var errorGestion by remember { mutableStateOf("") }
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }
    var eliminando by remember { mutableStateOf(false) }

    fun eliminarTicket() {
        val id = ticket.ticketId ?: return
        eliminando = true
        mensajeGestion = ""
        errorGestion = ""
        scope.launch {
            try {
                if (!Conectividad.hayInternet(contexto)) {
                    errorGestion = "Se necesita conexión a internet para eliminar un ticket"
                } else {
                    val response = RetrofitClient.getTicketsApiService().eliminarTicket(id, usuarioId)
                    when {
                        response.isSuccessful || response.code() == 404 -> {
                            Toast.makeText(contexto, "Ticket eliminado", Toast.LENGTH_SHORT).show()
                            onEliminado()
                        }
                        response.code() == 403 ->
                            errorGestion = "No tienes permisos de administrador para eliminar tickets"
                        else ->
                            errorGestion = "No se pudo eliminar el ticket: HTTP ${response.code()}"
                    }
                }
            } catch (e: Exception) {
                errorGestion = "No se pudo eliminar el ticket: ${e.localizedMessage}"
            } finally {
                eliminando = false
            }
        }
    }

    // Cargar imagen desde /api/imagenes/{id}
    LaunchedEffect(ticketInicial.ticketId, ticketInicial.imagenId) {
        if (ticketInicial.imagenId > 0) {
            cargandoImagen = true
            errorImagen = ""
            try {
                val img = RetrofitClient.getTicketsApiService().getImagen(ticketInicial.imagenId)
                imagenUrl = img.imagenUrl
            } catch (e: Exception) {
                errorImagen = "No se pudo obtener la imagen: ${e.localizedMessage ?: "Error de red"}"
            } finally {
                cargandoImagen = false
            }
        } else {
            cargandoImagen = false
            errorImagen = "Este ticket no tiene una imagen asociada"
        }
    }

    // Si es admin y el ticket está en "no revisado", pasarlo automáticamente a "revisado"
    LaunchedEffect(ticketInicial.ticketId, esAdmin) {
        val id = ticketInicial.ticketId
        val esNoRevisado = ticketInicial.ticketEstado.isNullOrBlank() ||
            ticketInicial.ticketEstado.equals("no revisado", ignoreCase = true)
        if (esAdmin && id != null && esNoRevisado) {
            actualizando = true
            errorGestion = ""
            try {
                val actualizado = ticketInicial.copy(ticketEstado = "revisado")
                val resultado = gestor.encolarActualizacion(actualizado)
                ticket = actualizado
                estadoSeleccionado = "revisado"
                mensajeGestion = mensajeSegunResultado(
                    "El ticket pasó automáticamente a estado Revisado",
                    resultado,
                )
                onTicketActualizado(actualizado)
            } catch (e: Exception) {
                errorGestion = "No se pudo marcar automáticamente como revisado: ${e.localizedMessage}"
            } finally {
                actualizando = false
            }
        }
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
                        eliminarTicket()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        OutlinedButton(onClick = onVolver) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            Spacer(Modifier.width(8.dp))
            Text("Volver a tickets")
        }

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(ticket.ticketTitulo, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Estado: ${formatearEstadoTicket(ticket.ticketEstado)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Prioridad: ${formatearPrioridadTicket(ticket.ticketPrioridad)}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                Text("Ubicación", style = MaterialTheme.typography.labelMedium)
                Text(ticket.ticketUbicacion, style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(12.dp))

                Text("Descripción", style = MaterialTheme.typography.labelMedium)
                Text(ticket.ticketDescripcion, style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(16.dp))

                Text("Imagen adjunta", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))

                when {
                    cargandoImagen -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    errorImagen.isNotEmpty() -> {
                        Text(errorImagen, color = MaterialTheme.colorScheme.error)
                    }
                    !imagenUrl.isNullOrBlank() -> {
                        SubcomposeAsyncImage(
                            model = imagenUrl,
                            contentDescription = "Imagen del ticket",
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 400.dp),
                            contentScale = ContentScale.Fit,
                            loading = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            },
                            error = {
                                Text(
                                    "No se pudo cargar la imagen desde la URL.",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                        )
                    }
                }
            }
        }

        if (esAdmin) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Gestión de administrador", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))

                    Text("Estado del ticket", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("no revisado", "revisado").forEach { estado ->
                            FilterChip(
                                selected = estadoSeleccionado == estado,
                                onClick = { estadoSeleccionado = estado },
                                label = { Text(formatearEstadoTicket(estado)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("en proceso", "resuelto").forEach { estado ->
                            FilterChip(
                                selected = estadoSeleccionado == estado,
                                onClick = { estadoSeleccionado = estado },
                                label = { Text(formatearEstadoTicket(estado)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Prioridad", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0 to "Sin asignar (0)", 1 to "Baja (1)").forEach { (valor, texto) ->
                            FilterChip(
                                selected = prioridadSeleccionada == valor,
                                onClick = { prioridadSeleccionada = valor },
                                label = { Text(texto) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(2 to "Media (2)", 3 to "Alta (3)").forEach { (valor, texto) ->
                            FilterChip(
                                selected = prioridadSeleccionada == valor,
                                onClick = { prioridadSeleccionada = valor },
                                label = { Text(texto) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val id = ticket.ticketId ?: return@Button
                            actualizando = true
                            mensajeGestion = ""
                            errorGestion = ""
                            scope.launch {
                                try {
                                    val ticketActualizado = ticket.copy(
                                        ticketEstado = estadoSeleccionado,
                                        ticketPrioridad = prioridadSeleccionada,
                                    )
                                    val resultado = gestor.encolarActualizacion(ticketActualizado)
                                    ticket = ticketActualizado
                                    mensajeGestion = mensajeSegunResultado(
                                        "Cambios guardados correctamente",
                                        resultado,
                                    )
                                    onTicketActualizado(ticketActualizado)
                                } catch (e: Exception) {
                                    errorGestion = "No se pudieron guardar los cambios: ${e.localizedMessage}"
                                } finally {
                                    actualizando = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !actualizando && ticket.ticketId != null,
                    ) {
                        Text(if (actualizando) "Guardando..." else "Guardar cambios")
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { mostrarDialogoEliminar = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !actualizando && !eliminando && ticket.ticketId != null,
                    ) {
                        Text(if (eliminando) "Eliminando..." else "Eliminar ticket")
                    }

                    if (mensajeGestion.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = mensajeGestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (errorGestion.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errorGestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
