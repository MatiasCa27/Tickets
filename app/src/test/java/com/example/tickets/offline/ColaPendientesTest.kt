package com.example.tickets.offline

import com.example.tickets.offline.DatosPrueba.actualizarOp
import com.example.tickets.offline.DatosPrueba.crearOp
import com.example.tickets.offline.DatosPrueba.ticketDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ColaPendientesTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var archivo: File
    private lateinit var cola: ColaPendientes

    @Before
    fun preparar() {
        archivo = File(carpeta.root, "cola.json")
        cola = ColaPendientes(archivo)
    }

    @Test
    fun colaNueva_estaVacia() {
        assertTrue(cola.listar().isEmpty())
        assertEquals(0, cola.cantidad())
    }

    @Test
    fun agregar_guardaLasOperacionesEnOrden() {
        val a = crearOp(ticketDePrueba(titulo = "Primero"))
        val b = actualizarOp(ticketDePrueba(id = 5))

        cola.agregar(a)
        cola.agregar(b)

        assertEquals(listOf(a.id, b.id), cola.listar().map { it.id })
        assertEquals(2, cola.cantidad())
    }

    @Test
    fun losDatosSePersistenEnDisco() {
        val op = crearOp(
            ticket = ticketDePrueba(titulo = "Persistente"),
            rutaFoto = "/ruta/foto.jpg",
            imagenUrl = "https://i.ibb.co/x.jpg",
        )
        cola.agregar(op)

        val otraInstancia = ColaPendientes(archivo)

        assertEquals(op, otraInstancia.listar().single())
    }

    @Test
    fun agregarReemplazandoActualizacion_reemplazaLaDelMismoTicket() {
        cola.agregar(actualizarOp(ticketDePrueba(id = 1, estado = "revisado")))
        val nueva = actualizarOp(ticketDePrueba(id = 1, estado = "resuelto"))

        cola.agregarReemplazandoActualizacion(nueva)

        val lista = cola.listar()
        assertEquals(1, lista.size)
        assertEquals("resuelto", lista.single().ticket.ticketEstado)
    }

    @Test
    fun agregarReemplazandoActualizacion_noToca_otrosTicketsNiCreaciones() {
        val otraActualizacion = actualizarOp(ticketDePrueba(id = 2))
        val creacion = crearOp(ticketDePrueba(id = 1))
        cola.agregar(otraActualizacion)
        cola.agregar(creacion)

        cola.agregarReemplazandoActualizacion(actualizarOp(ticketDePrueba(id = 1)))

        assertEquals(3, cola.cantidad())
        assertTrue(cola.listar().any { it.id == otraActualizacion.id })
        assertTrue(cola.listar().any { it.id == creacion.id })
    }

    @Test
    fun eliminar_quitaSoloLaOperacionIndicada() {
        val a = crearOp(ticketDePrueba(titulo = "A tarea"))
        val b = crearOp(ticketDePrueba(titulo = "B tarea"))
        cola.agregar(a)
        cola.agregar(b)

        cola.eliminar(a.id)

        assertEquals(listOf(b.id), cola.listar().map { it.id })
    }

    @Test
    fun actualizar_reemplazaLaOperacionConElMismoId() {
        val original = crearOp(ticketDePrueba())
        cola.agregar(original)

        cola.actualizar(original.copy(imagenId = 42, imagenUrl = "https://i.ibb.co/y.jpg"))

        val guardada = cola.listar().single()
        assertEquals(42, guardada.imagenId)
        assertEquals("https://i.ibb.co/y.jpg", guardada.imagenUrl)
        assertEquals(original.id, guardada.id)
    }

    @Test
    fun archivoCorrupto_seTrataComoColaVacia() {
        archivo.writeText("[{ esto no es json")

        assertTrue(cola.listar().isEmpty())
    }
}