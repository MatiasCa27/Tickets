package com.example.tickets

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.UsuarioDTO
import kotlinx.coroutines.launch

class PerfilActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val usuarioId = intent.getIntExtra("usuarioId", -1)

        setContent {
            Scaffold { padding ->
                PantallaPerfil(
                    usuarioId = usuarioId,
                    modifier = Modifier.padding(padding),
                    onVolver = { finish() },
                ) { nombre ->
                    setResult(RESULT_OK, Intent().putExtra("nombre", nombre))
                    finish()
                }
            }
        }
    }
}

@Composable
fun PantallaPerfil(
    usuarioId: Int,
    modifier: Modifier = Modifier,
    onVolver: () -> Unit,
    onGuardado: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rolId by remember { mutableStateOf<Int?>(null) }
    var mensaje by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(value = true) }
    var guardando by remember { mutableStateOf(value = false) }
    var encontrado by remember { mutableStateOf(value = false) }

    val cargarPerfil = {
        cargando = true
        mensaje = ""
        scope.launch {
            try {
                if (usuarioId <= 0) {
                    mensaje = "Usuario no válido"
                } else {
                    val apiService = RetrofitClient.getUsuariosApiService()
                    val usuario = apiService.getUsuario(usuarioId)
                    nombre = usuario.usuarioNombre
                    correo = usuario.usuarioCorreo
                    password = usuario.usuarioPassword
                    rolId = usuario.rolId
                    encontrado = true
                }
            } catch (e: Exception) {
                mensaje = "No se pudieron cargar los datos desde la API: ${e.localizedMessage}"
            } finally {
                cargando = false
            }
        }
    }

    LaunchedEffect(usuarioId) {
        cargarPerfil()
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Editar perfil de usuario")
        Spacer(Modifier.height(20.dp))

        if (cargando) {
            Text("Cargando datos...")
        } else {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre completo (4-120 caracteres)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = encontrado,
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = correo,
                onValueChange = { correo = it },
                label = { Text("Correo electrónico") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = false, // El correo se muestra como informativo
            )
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (nombre.isBlank()) {
                        mensaje = "El nombre no puede estar vacío"
                    } else if ((nombre.trim().length !in 4..120)) {
                        mensaje = "El nombre debe tener entre 4 y 120 caracteres"
                    } else {
                        guardando = true
                        scope.launch {
                            try {
                                val nombreFinal = nombre.trim()
                                val usuarioActualizado = UsuarioDTO(
                                    usuarioId = usuarioId,
                                    usuarioNombre = nombreFinal,
                                    usuarioCorreo = correo,
                                    usuarioPassword = password,
                                    rolId = rolId,
                                )
                                val apiService = RetrofitClient.getUsuariosApiService()
                                apiService.actualizarUsuario(usuarioId, usuarioActualizado)
                                onGuardado(nombreFinal)
                            } catch (e: Exception) {
                                mensaje = "No se pudieron guardar los cambios en la API: ${e.localizedMessage}"
                            } finally {
                                guardando = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = encontrado && !guardando,
            ) {
                Text(if (guardando) "Guardando..." else "Guardar cambios")
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(mensaje)
        Spacer(Modifier.height(20.dp))

        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}
