package com.example.tickets

private val REGEX_CORREO =
    Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

fun esCorreoValido(correo: String): Boolean = REGEX_CORREO.matches(correo.trim())

fun validarRegistro(
    nombre: String,
    correo: String,
    password: String,
    confirmar: String,
): String? = when {
    nombre.isBlank() || correo.isBlank() || password.isBlank() || confirmar.isBlank() ->
        "Complete todos los campos"
    nombre.trim().length !in 4..120 ->
        "El nombre debe tener entre 4 y 120 caracteres"
    !esCorreoValido(correo) || correo.trim().length > 60 ->
        "Ingrese un correo válido (máx 60 caracteres)"
    password.length !in 4..20 ->
        "La contraseña debe tener entre 4 y 20 caracteres"
    password != confirmar ->
        "Las contraseñas no coinciden"
    else -> null
}

fun validarLogin(correo: String, password: String): String? = when {
    correo.isBlank() || password.isBlank() -> "Complete todos los campos"
    !esCorreoValido(correo) -> "Ingrese un correo válido"
    else -> null
}

fun validarNombrePerfil(nombre: String): String? = when {
    nombre.isBlank() -> "El nombre no puede estar vacío"
    nombre.trim().length !in 4..120 -> "El nombre debe tener entre 4 y 120 caracteres"
    else -> null
}