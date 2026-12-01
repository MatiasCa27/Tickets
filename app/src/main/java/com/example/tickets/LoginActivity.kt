package com.example.tickets

import android.content.Intent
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
import kotlinx.coroutines.launch
import java.util.Locale

class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            Scaffold { padding ->
                PantallaLogin(
                    modifier = Modifier.padding(padding),
                    onVolver = { finish() },
                ) { id, nombre, rolId ->
                    val intent = Intent(this, HomeActivity::class.java)
                    intent.putExtra("usuarioId", id)
                    intent.putExtra("nombre", nombre)
                    intent.putExtra("rolId", rolId)
                    startActivity(intent)
                    finish()
                }
            }
        }
    }
}

@Composable
fun PantallaLogin(
    modifier: Modifier = Modifier,
    onVolver: () -> Unit,
    onIngreso: (Int, String, Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var correo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var verificando by remember { mutableStateOf(value = false) }

    val ejecutarLogin = {
        val correoFinal = correo.trim().lowercase(Locale.ROOT)
        val clave = password
        verificando = true
        mensaje = ""
        scope.launch {
            try {
                val apiService = RetrofitClient.getUsuariosApiService()
                val usuarios = apiService.getUsuarios()
                val usuarioEncontrado = usuarios.find {
                    it.usuarioCorreo.lowercase(Locale.ROOT) == correoFinal
                }

                if (usuarioEncontrado != null) {
                    if (usuarioEncontrado.usuarioPassword == clave) {
                        onIngreso(usuarioEncontrado.usuarioId ?: -1, usuarioEncontrado.usuarioNombre, usuarioEncontrado.rolId ?: 1)
                    } else {
                        mensaje = "Contraseña incorrecta"
                    }
                } else {
                    mensaje = "Usuario no registrado"
                }
            } catch (e: Exception) {
                mensaje = "Error al conectar con la API: ${e.localizedMessage ?: "Verifique conexión"}"
            } finally {
                verificando = false
            }
        }
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        Text("Iniciar sesión")
        Spacer(Modifier.height(20.dp))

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
            label = { Text("Contraseña") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                when {
                    correo.isBlank() || password.isBlank() -> mensaje = "Complete todos los campos"
                    !Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches() -> mensaje = "Ingrese un correo válido"
                    else -> {
                        ejecutarLogin()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !verificando,
        ) {
            Text(if (verificando) "Verificando..." else "Iniciar sesión")
        }

        Spacer(Modifier.height(12.dp))
        Text(mensaje)
        Spacer(Modifier.height(20.dp))

        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}
