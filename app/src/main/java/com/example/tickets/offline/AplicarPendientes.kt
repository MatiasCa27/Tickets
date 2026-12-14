package com.example.tickets.offline

import com.example.tickets.network.TicketDTO

fun aplicarActualizacionesPendientes(
    tickets: List<TicketDTO>,
    pendientes: List<OperacionPendiente>,
): List<TicketDTO> {
    val ultimasVersiones = HashMap<Int, TicketDTO>()
    pendientes
        .filter { it.tipo == TipoOperacion.ACTUALIZAR_TICKET }
        .forEach { operacion ->
            operacion.ticket.ticketId?.let { ultimasVersiones[it] = operacion.ticket }
        }
    return tickets.map { ticket ->
        ticket.ticketId?.let { ultimasVersiones[it] } ?: ticket
    }
}