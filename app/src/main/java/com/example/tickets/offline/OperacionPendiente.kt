package com.example.tickets.offline

import com.example.tickets.network.TicketDTO
import java.util.UUID

enum class TipoOperacion {
    CREAR_TICKET,
    ACTUALIZAR_TICKET,
}

data class OperacionPendiente(
    val id: String = UUID.randomUUID().toString(),
    val tipo: TipoOperacion,
    val ticket: TicketDTO,
    val rutaFoto: String? = null,
    val imagenUrl: String? = null,
    val imagenId: Int? = null,
    val creadoEn: Long = System.currentTimeMillis(),
)