package com.example.tickets.offline

import com.example.tickets.offline.DatosPrueba.actualizarOp
import com.example.tickets.offline.DatosPrueba.crearOp
import com.example.tickets.offline.DatosPrueba.ticketDePrueba
import org.junit.Assert.assertEquals
import org.junit.Test

class AplicarPendientesTest {

    @Test
    fun sinPendientes_devuelveLosTicketsIgual() {
        val tickets = listOf(ticketDePrueba(id = 1), ticketDePrueba(id = 2))
        assertEquals(tickets, aplicarActualizacionesPendientes(tickets, emptyList()))
    }

    @Test
    fun actualizacionPendiente_reemplazaAlTicketDelServidor() {
        val servidor = listOf(ticketDePrueba(id = 1, estado = "no revisado"), ticketDePrueba(id = 2))
        val pendiente = actualizarOp(ticketDePrueba(id = 1, estado = "resuelto", prioridad = 3))

        val resultado = aplicarActualizacionesPendientes(servidor, listOf(pendiente))

        assertEquals("resuelto", resultado[0].ticketEstado)
        assertEquals(3, resultado[0].ticketPrioridad)
        assertEquals(servidor[1], resultado[1])
    }

    @Test
    fun conVariasActualizaciones_gananLasUltimas() {
        val servidor = listOf(ticketDePrueba(id = 1))
        val pendientes = listOf(
            actualizarOp(ticketDePrueba(id = 1, estado = "revisado")),
            actualizarOp(ticketDePrueba(id = 1, estado = "en proceso")),
        )

        val resultado = aplicarActualizacionesPendientes(servidor, pendientes)

        assertEquals("en proceso", resultado[0].ticketEstado)
    }

    @Test
    fun creacionesPendientes_noModificanLaLista() {
        val servidor = listOf(ticketDePrueba(id = 1))
        val pendientes = listOf(crearOp(ticketDePrueba(id = 1, titulo = "Otro título")))

        assertEquals(servidor, aplicarActualizacionesPendientes(servidor, pendientes))
    }

    @Test
    fun actualizacionDeTicketQueNoEstaEnLaLista_seIgnora() {
        val servidor = listOf(ticketDePrueba(id = 1))
        val pendientes = listOf(actualizarOp(ticketDePrueba(id = 99, estado = "resuelto")))

        assertEquals(servidor, aplicarActualizacionesPendientes(servidor, pendientes))
    }

    @Test
    fun ticketsSinId_noSeModifican() {
        val servidor = listOf(ticketDePrueba(id = null))
        val pendientes = listOf(actualizarOp(ticketDePrueba(id = 1, estado = "resuelto")))

        assertEquals(servidor, aplicarActualizacionesPendientes(servidor, pendientes))
    }
}