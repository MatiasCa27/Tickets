package com.example.tickets.offline

import com.example.tickets.network.TicketDTO
import java.io.File

object DatosPrueba {
    fun ticketDePrueba(
        id: Int? = null,
        titulo: String = "Ticket de prueba",
        estado: String = "no revisado",
        prioridad: Int = 0,
        imagenId: Int = 0,
    ) = TicketDTO(
        ticketId = id,
        ticketTitulo = titulo,
        ticketDescripcion = "Descripción de prueba",
        ticketEstado = estado,
        ticketPrioridad = prioridad,
        ticketUbicacion = "Sala 101",
        imagenId = imagenId,
        usuarioId = 1,
    )

    fun crearOp(ticket: TicketDTO, rutaFoto: String? = null, imagenUrl: String? = null) =
        OperacionPendiente(
            tipo = TipoOperacion.CREAR_TICKET,
            ticket = ticket,
            rutaFoto = rutaFoto,
            imagenUrl = imagenUrl,
        )

    fun actualizarOp(ticket: TicketDTO) =
        OperacionPendiente(tipo = TipoOperacion.ACTUALIZAR_TICKET, ticket = ticket)
}

/** Repositorio falso: registra las llamadas y permite simular errores. */
class RepositorioFalso : RepositorioRemoto {
    val llamadas = mutableListOf<String>()
    val ticketsCreados = mutableListOf<TicketDTO>()
    val ticketsActualizados = mutableListOf<Pair<Int, TicketDTO>>()
    val urlsImagenCreadas = mutableListOf<String>()

    var errorSubirFoto: Throwable? = null
    var errorCrearImagen: Throwable? = null
    var errorCrearTicket: Throwable? = null
    var errorActualizar: Throwable? = null
    val errorPorTicketId = mutableMapOf<Int, Throwable>()
    var urlSubida = "https://i.ibb.co/subida.jpg"
    var imagenIdDevuelto = 7

    override suspend fun subirFoto(archivo: File): String {
        llamadas += "subirFoto"
        errorSubirFoto?.let { throw it }
        return urlSubida
    }

    override suspend fun crearImagen(url: String): Int {
        llamadas += "crearImagen"
        errorCrearImagen?.let { throw it }
        urlsImagenCreadas += url
        return imagenIdDevuelto
    }

    override suspend fun crearTicket(ticket: TicketDTO): TicketDTO {
        llamadas += "crearTicket"
        errorCrearTicket?.let { throw it }
        ticketsCreados += ticket
        return ticket.copy(ticketId = 100)
    }

    override suspend fun actualizarTicket(id: Int, ticket: TicketDTO): TicketDTO {
        llamadas += "actualizarTicket"
        errorPorTicketId[id]?.let { throw it }
        errorActualizar?.let { throw it }
        ticketsActualizados += id to ticket
        return ticket
    }
}