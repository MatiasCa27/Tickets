@file:Suppress("unused")

package com.example.tickets.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Header

interface TicketsApiService {

    // Imágenes
    @GET("api/imagenes")
    suspend fun getImagenes(): List<ImagenDTO>

    @GET("api/imagenes/{id}")
    suspend fun getImagen(@Path("id") id: Int): ImagenDTO

    @POST("api/imagenes")
    suspend fun crearImagen(@Body imagen: ImagenDTO): ImagenDTO

    @PUT("api/imagenes/{id}")
    suspend fun actualizarImagen(@Path("id") id: Int, @Body imagen: ImagenDTO): ImagenDTO

    @DELETE("api/imagenes/{id}")
    suspend fun eliminarImagen(@Path("id") id: Int): Response<Unit>

    // Tickets
    @GET("api/tickets")
    suspend fun getTickets(): List<TicketDTO>

    @GET("api/tickets/{id}")
    suspend fun getTicket(@Path("id") id: Int): TicketDTO

    @GET("api/tickets/usuario/{usuarioId}")
    suspend fun getTicketsPorUsuario(@Path("usuarioId") usuarioId: Int): List<TicketDTO>

    @POST("api/tickets")
    suspend fun crearTicket(@Body ticket: TicketDTO): TicketDTO

    @PUT("api/tickets/{id}")
    suspend fun actualizarTicket(@Path("id") id: Int, @Body ticket: TicketDTO): TicketDTO

    @DELETE("api/tickets/{id}")
    suspend fun eliminarTicket(@Path("id") id: Int, @Header("X-Usuario-Id") usuarioId: Int, ): Response<Unit>
}
