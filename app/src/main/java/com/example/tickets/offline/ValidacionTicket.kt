package com.example.tickets

fun validarNuevoTicket(
    titulo: String,
    descripcion: String,
    ubicacion: String,
    imagenUrl: String,
    tieneFotoPendiente: Boolean,
): String? = when {
    titulo.trim().length !in 4..40 ->
        "El título debe tener entre 4 y 40 caracteres"
    descripcion.trim().length !in 4..200 ->
        "La descripción debe tener entre 4 y 200 caracteres"
    ubicacion.trim().length !in 4..200 ->
        "La ubicación debe tener entre 4 y 200 caracteres"
    imagenUrl.length > 500 ->
        "La URL de la imagen no puede superar 500 caracteres"
    imagenUrl.isBlank() && !tieneFotoPendiente ->
        "Debe tomar una fotografía (o ingresar una URL válida de máx 500 caracteres)"
    else -> null
}