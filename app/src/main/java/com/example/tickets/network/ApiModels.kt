@file:Suppress("unused")

package com.example.tickets.network

import com.google.gson.annotations.SerializedName

// DTOs para el microservicio de usuarios y roles (https://api-mpaz.onrender.com)
data class RolDTO(
    @SerializedName("rol_id")
    val rolId: Int? = null,
    @SerializedName("rol_nombre")
    val rolNombre: String,
    @SerializedName("usuarios_id")
    val usuariosId: List<Int>? = null,
)

data class UsuarioDTO(
    @SerializedName("usuario_id")
    val usuarioId: Int? = null,
    @SerializedName("usuario_nombre")
    val usuarioNombre: String,
    @SerializedName("usuario_correo")
    val usuarioCorreo: String,
    @SerializedName("usuario_password")
    val usuarioPassword: String,
    @SerializedName("rol_Id")
    val rolId: Int? = null,
)

// DTOs para el microservicio de tickets e imágenes (https://api-mpaz-1.onrender.com)
data class ImagenDTO(
    @SerializedName("imagen_id")
    val imagenId: Int? = null,
    @SerializedName("imagen_url")
    val imagenUrl: String,
    @SerializedName("ticket_id")
    val ticketId: Int? = null,
)

data class TicketDTO(
    @SerializedName("ticket_id")
    val ticketId: Int? = null,
    @SerializedName("ticket_titulo")
    val ticketTitulo: String,
    @SerializedName("ticket_descripcion")
    val ticketDescripcion: String,
    @SerializedName("ticket_estado")
    val ticketEstado: String? = "no revisado",
    @SerializedName("ticket_prioridad")
    val ticketPrioridad: Int? = 0,
    @SerializedName("ticket_ubicacion")
    val ticketUbicacion: String,
    @SerializedName("imagen_id")
    val imagenId: Int,
    @SerializedName("usuario_id")
    val usuarioId: Int? = null,
)

// DTOs para la API de ImgBB
data class ImgBbResponseDTO(
    @SerializedName("data")
    val data: ImgBbDataDTO? = null,
    @SerializedName("success")
    val success: Boolean = false,
    @SerializedName("status")
    val status: Int = 0,
)

data class ImgBbDataDTO(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("url")
    val url: String? = null,
    @SerializedName("display_url")
    val displayUrl: String? = null,
)
