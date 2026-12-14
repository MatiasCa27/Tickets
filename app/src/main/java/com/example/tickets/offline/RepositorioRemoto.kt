package com.example.tickets.offline

import com.example.tickets.network.ImagenDTO
import com.example.tickets.network.ImgBbApiService
import com.example.tickets.network.TicketDTO
import com.example.tickets.network.TicketsApiService
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.HttpException
import java.io.File
import java.io.IOException

class ErrorPermanente(mensaje: String) : Exception(mensaje)

interface RepositorioRemoto {
    suspend fun subirFoto(archivo: File): String
    suspend fun crearImagen(url: String): Int
    suspend fun crearTicket(ticket: TicketDTO): TicketDTO
    suspend fun actualizarTicket(id: Int, ticket: TicketDTO): TicketDTO
}

class RepositorioRemotoRetrofit(
    private val tickets: TicketsApiService,
    private val imgBb: ImgBbApiService,
    private val apiKey: String,
) : RepositorioRemoto {

    override suspend fun subirFoto(archivo: File): String {
        if (apiKey.isBlank()) {
            throw IOException("Falta configurar IMGBB_API_KEY en local.properties")
        }
        val cuerpo = archivo.asRequestBody("image/jpeg".toMediaType())
        val parte = MultipartBody.Part.createFormData("image", archivo.name, cuerpo)
        val respuesta = try {
            imgBb.subirImagen(apiKey, parte)
        } catch (e: HttpException) {
            throw IOException("ImgBB respondió HTTP ${e.code()}", e)
        }
        val url = respuesta.data?.url ?: respuesta.data?.displayUrl
        if (!respuesta.success || url.isNullOrBlank()) {
            throw IOException("ImgBB no devolvió un enlace válido")
        }
        return url
    }

    override suspend fun crearImagen(url: String): Int {
        return tickets.crearImagen(ImagenDTO(imagenUrl = url)).imagenId
            ?: throw IOException("La API no retornó un imagen_id válido")
    }

    override suspend fun crearTicket(ticket: TicketDTO): TicketDTO = tickets.crearTicket(ticket)

    override suspend fun actualizarTicket(id: Int, ticket: TicketDTO): TicketDTO =
        tickets.actualizarTicket(id, ticket)
}