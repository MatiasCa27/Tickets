package com.example.tickets

import android.os.Bundle
import android.util.Patterns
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.UsuarioDTO
import kotlinx.coroutines.launch
import java.util.Locale

class RegistroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            Scaffold { padding ->
                PantallaRegistro(Modifier.padding(padding)) { finish() }
            }
        }
    }
}

@Composable
fun PantallaRegistro(modifier: Modifier = Modifier, onVolver: () -> Unit) {
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var guardando by remember { mutableStateOf(value = false) }

    val ejecutarRegistro = {
        val nombreFinal = nombre.trim()
        val correoFinal = correo.trim().lowercase(Locale.ROOT)
        val clave = password
        guardando = true
        mensaje = ""
        scope.launch {
            try {
                val apiService = RetrofitClient.getUsuariosApiService()
                val usuarios = apiService.getUsuarios()
                val yaExiste = usuarios.any {
                    it.usuarioCorreo.lowercase(Locale.ROOT) == correoFinal
                }

                if (yaExiste) {
                    mensaje = "Este correo ya está registrado"
                } else {
                    val nuevoUsuario = UsuarioDTO(
                        usuarioNombre = nombreFinal,
                        usuarioCorreo = correoFinal,
                        usuarioPassword = clave,
                        rolId = 1,
                    )
                    apiService.crearUsuario(nuevoUsuario)

                    nombre = ""
                    correo = ""
                    password = ""
                    confirmar = ""
                    mensaje = "Usuario registrado correctamente en la API"
                }
            } catch (e: Exception) {
                mensaje = "No se pudo registrar el usuario: ${e.localizedMessage ?: "Error de red"}"
            } finally {
                guardando = false
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Registro de usuarios")
        Spacer(Modifier.height(20.dp))

        TextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre completo (4-120 caracteres)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        TextField(
            value = correo,
            onValueChange = { correo = it },
            label = { Text("Correo electrónico") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        TextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña (4-20 caracteres)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))

        TextField(
            value = confirmar,
            onValueChange = { confirmar = it },
            label = { Text("Confirmar contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                when {
                    nombre.isBlank() || correo.isBlank() || password.isBlank() || confirmar.isBlank() ->
                        mensaje = "Complete todos los campos"
                    (nombre.trim().length !in 4..120) ->
                        mensaje = "El nombre debe tener entre 4 y 120 caracteres"
                    (!Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches() || correo.trim().length > 60) ->
                        mensaje = "Ingrese un correo válido (máx 60 caracteres)"
                    (password.length !in 4..20) ->
                        mensaje = "La contraseña debe tener entre 4 y 20 caracteres"
                    password != confirmar ->
                        mensaje = "Las contraseñas no coinciden"
                    else -> {
                        ejecutarRegistro()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !guardando,
        ) {
            Text(if (guardando) "Guardando en API..." else "Registrarse")
        }

        Spacer(Modifier.height(12.dp))
        Text(mensaje)
        Spacer(Modifier.height(20.dp))

        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}
