package com.example.tickets

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatoTicketTest {

    @Test
    fun estadoNuloOVacio_seMuestraComoNoRevisado() {
        assertEquals("No revisado", formatearEstadoTicket(null))
        assertEquals("No revisado", formatearEstadoTicket(""))
        assertEquals("No revisado", formatearEstadoTicket("no revisado"))
    }

    @Test
    fun estadosConocidos_seCapitalizan() {
        assertEquals("Revisado", formatearEstadoTicket("revisado"))
        assertEquals("En proceso", formatearEstadoTicket("en proceso"))
        assertEquals("Resuelto", formatearEstadoTicket("resuelto"))
    }

    @Test
    fun estado_ignoraMayusculasYEspacios() {
        assertEquals("Resuelto", formatearEstadoTicket("  RESUELTO "))
        assertEquals("En proceso", formatearEstadoTicket("En Proceso"))
    }

    @Test
    fun estadoDesconocido_seDevuelveTalCual() {
        assertEquals("Esperando revision", formatearEstadoTicket("Esperando revision"))
    }

    @Test
    fun prioridades_seFormatean() {
        assertEquals("Sin asignar (0)", formatearPrioridadTicket(null))
        assertEquals("Sin asignar (0)", formatearPrioridadTicket(0))
        assertEquals("Baja (1)", formatearPrioridadTicket(1))
        assertEquals("Media (2)", formatearPrioridadTicket(2))
        assertEquals("Alta (3)", formatearPrioridadTicket(3))
        assertEquals("9", formatearPrioridadTicket(9))
    }

    @Test
    fun listaDeEstados_contieneLosCuatroEstados() {
        assertEquals(
            listOf("no revisado", "revisado", "en proceso", "resuelto"),
            ESTADOS_TICKET,
        )
    }
}