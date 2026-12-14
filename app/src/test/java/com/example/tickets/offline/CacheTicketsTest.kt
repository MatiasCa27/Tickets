package com.example.tickets.offline

import com.example.tickets.offline.DatosPrueba.ticketDePrueba
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CacheTicketsTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var archivo: File
    private lateinit var cache: CacheTickets

    @Before
    fun preparar() {
        archivo = File(carpeta.root, "cache.json")
        cache = CacheTickets(archivo)
    }

    @Test
    fun claveInexistente_devuelveNull() {
        assertNull(cache.leer("admin"))
    }

    @Test
    fun guardarYLeer_devuelveLosMismosTickets() {
        val tickets = listOf(ticketDePrueba(id = 1), ticketDePrueba(id = 2, estado = "resuelto"))

        cache.guardar("admin", tickets)

        assertEquals(tickets, cache.leer("admin"))
    }

    @Test
    fun clavesDistintas_noSePisan() {
        val deAdmin = listOf(ticketDePrueba(id = 1))
        val deUsuario = listOf(ticketDePrueba(id = 2))

        cache.guardar("admin", deAdmin)
        cache.guardar("usuario_5", deUsuario)

        assertEquals(deAdmin, cache.leer("admin"))
        assertEquals(deUsuario, cache.leer("usuario_5"))
    }

    @Test
    fun guardarDeNuevo_sobrescribeLaClave() {
        cache.guardar("admin", listOf(ticketDePrueba(id = 1)))
        cache.guardar("admin", listOf(ticketDePrueba(id = 9)))

        assertEquals(listOf(ticketDePrueba(id = 9)), cache.leer("admin"))
    }

    @Test
    fun listaVacia_seGuardaComoListaVacia_noComoNull() {
        cache.guardar("usuario_1", emptyList())

        assertEquals(emptyList<Any>(), cache.leer("usuario_1"))
    }

    @Test
    fun sePersisteEntreInstancias() {
        cache.guardar("admin", listOf(ticketDePrueba(id = 3)))

        assertEquals(listOf(ticketDePrueba(id = 3)), CacheTickets(archivo).leer("admin"))
    }

    @Test
    fun archivoCorrupto_devuelveNull() {
        archivo.writeText("{{ no es json")

        assertNull(cache.leer("admin"))
    }
}