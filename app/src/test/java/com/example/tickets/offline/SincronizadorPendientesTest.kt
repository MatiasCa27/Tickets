package com.example.tickets.offline

import com.example.tickets.offline.DatosPrueba.actualizarOp
import com.example.tickets.offline.DatosPrueba.crearOp
import com.example.tickets.offline.DatosPrueba.ticketDePrueba
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

private fun errorHttp(codigo: Int) =
    HttpException(Response.error<Any>(codigo, "".toResponseBody()))

class EsFalloPermanenteTest {

    @Test
    fun erroresDeCliente_sonPermanentes() {
        listOf(400, 401, 403, 404, 409, 422).forEach {
            assertTrue("HTTP $it debería ser permanente", esFalloPermanente(errorHttp(it)))
        }
    }

    @Test
    fun timeoutYDemasiadasPeticiones_sonTemporales() {
        assertFalse(esFalloPermanente(errorHttp(408)))
        assertFalse(esFalloPermanente(errorHttp(429)))
    }

    @Test
    fun erroresDeServidor_sonTemporales() {
        listOf(500, 502, 503, 504).forEach {
            assertFalse("HTTP $it debería ser temporal", esFalloPermanente(errorHttp(it)))
        }
    }

    @Test
    fun erroresDeRed_sonTemporales() {
        assertFalse(esFalloPermanente(IOException("sin red")))
        assertFalse(esFalloPermanente(RuntimeException("otro")))
    }

    @Test
    fun errorPermanenteYArchivoInexistente_sonPermanentes() {
        assertTrue(esFalloPermanente(ErrorPermanente("datos inválidos")))
        assertTrue(esFalloPermanente(FileNotFoundException("/x.jpg")))
    }
}

class SincronizadorPendientesTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var cola: ColaPendientes
    private lateinit var remoto: RepositorioFalso
    private lateinit var archivosBorrados: MutableList<String>
    private lateinit var sincronizador: SincronizadorPendientes

    @Before
    fun preparar() {
        cola = ColaPendientes(File(carpeta.root, "cola.json"))
        remoto = RepositorioFalso()
        archivosBorrados = mutableListOf()
        sincronizador = SincronizadorPendientes(cola, remoto) { archivosBorrados += it }
    }

    @Test
    fun colaVacia_noHaceNada() = runBlocking {
        val resultado = sincronizador.sincronizar()

        assertEquals(0, resultado.enviadas)
        assertEquals(0, resultado.pendientes)
        assertFalse(resultado.falloTemporal)
        assertTrue(remoto.llamadas.isEmpty())
    }

    @Test
    fun actualizacion_seEnviaYSeQuitaDeLaCola() = runBlocking {
        val ticket = ticketDePrueba(id = 5, estado = "resuelto", prioridad = 2)
        cola.agregar(actualizarOp(ticket))

        val resultado = sincronizador.sincronizar()

        assertEquals(1, resultado.enviadas)
        assertEquals(0, resultado.pendientes)
        assertEquals(listOf(5 to ticket), remoto.ticketsActualizados)
        assertEquals(0, cola.cantidad())
    }

    @Test
    fun actualizacionSinTicketId_seDescarta() = runBlocking {
        val op = actualizarOp(ticketDePrueba(id = null))
        cola.agregar(op)

        val resultado = sincronizador.sincronizar()

        assertEquals(setOf(op.id), resultado.idsDescartados)
        assertEquals(1, resultado.descartadas)
        assertEquals(0, resultado.pendientes)
        assertTrue(remoto.llamadas.isEmpty())
    }

    @Test
    fun creacionConUrl_noSubeFoto_ycreaImagenYTicket() = runBlocking {
        cola.agregar(crearOp(ticketDePrueba(titulo = "Con URL"), imagenUrl = "https://i.ibb.co/a.jpg"))

        val resultado = sincronizador.sincronizar()

        assertEquals(listOf("crearImagen", "crearTicket"), remoto.llamadas)
        assertEquals(listOf("https://i.ibb.co/a.jpg"), remoto.urlsImagenCreadas)
        assertEquals(7, remoto.ticketsCreados.single().imagenId)
        assertEquals(1, resultado.enviadas)
        assertEquals(0, resultado.pendientes)
    }

    @Test
    fun creacionConFoto_subeLaFoto_yLuegoLaBorra() = runBlocking {
        val foto = carpeta.newFile("foto.jpg").apply { writeText("jpg") }
        cola.agregar(crearOp(ticketDePrueba(), rutaFoto = foto.absolutePath))

        val resultado = sincronizador.sincronizar()

        assertEquals(listOf("subirFoto", "crearImagen", "crearTicket"), remoto.llamadas)
        assertEquals(listOf(remoto.urlSubida), remoto.urlsImagenCreadas)
        assertEquals(listOf(foto.absolutePath), archivosBorrados)
        assertEquals(1, resultado.enviadas)
    }

    @Test
    fun falloTemporal_dejaLaOperacionEnCola() = runBlocking {
        val op = crearOp(ticketDePrueba(), imagenUrl = "https://i.ibb.co/a.jpg")
        cola.agregar(op)
        remoto.errorCrearTicket = IOException("sin conexión")

        val resultado = sincronizador.sincronizar()

        assertTrue(resultado.falloTemporal)
        assertEquals(0, resultado.enviadas)
        assertEquals(1, resultado.pendientes)
        assertTrue(archivosBorrados.isEmpty())
        assertEquals(op.id, cola.listar().single().id)
    }

    @Test
    fun siFallaElTicket_noSeDuplicaLaImagenEnElReintento() = runBlocking {
        cola.agregar(crearOp(ticketDePrueba(), imagenUrl = "https://i.ibb.co/a.jpg"))
        remoto.errorCrearTicket = IOException("sin conexión")
        sincronizador.sincronizar()
        // La imagen ya se creó: su id debe haber quedado guardado en la cola.
        assertEquals(7, cola.listar().single().imagenId)

        remoto.errorCrearTicket = null
        remoto.llamadas.clear()
        val resultado = sincronizador.sincronizar()

        assertEquals(listOf("crearTicket"), remoto.llamadas)
        assertEquals(1, resultado.enviadas)
        assertEquals(0, resultado.pendientes)
    }

    @Test
    fun siFallaLaImagen_noSeVuelveASubirLaFoto() = runBlocking {
        val foto = carpeta.newFile("foto.jpg").apply { writeText("jpg") }
        cola.agregar(crearOp(ticketDePrueba(), rutaFoto = foto.absolutePath))
        remoto.errorCrearImagen = IOException("sin conexión")
        sincronizador.sincronizar()
        // La URL de ImgBB debe haber quedado guardada.
        assertEquals(remoto.urlSubida, cola.listar().single().imagenUrl)

        remoto.errorCrearImagen = null
        remoto.llamadas.clear()
        sincronizador.sincronizar()

        assertEquals(listOf("crearImagen", "crearTicket"), remoto.llamadas)
    }

    @Test
    fun falloTemporal_detieneElProcesamientoDeLasSiguientes() = runBlocking {
        cola.agregar(actualizarOp(ticketDePrueba(id = 1)))
        cola.agregar(actualizarOp(ticketDePrueba(id = 2)))
        remoto.errorActualizar = IOException("sin conexión")

        val resultado = sincronizador.sincronizar()

        assertEquals(1, remoto.llamadas.size)
        assertEquals(2, resultado.pendientes)
        assertTrue(resultado.falloTemporal)
    }

    @Test
    fun falloPermanente_descartaYContinuaConLaSiguiente() = runBlocking {
        val mala = actualizarOp(ticketDePrueba(id = 1))
        val buena = actualizarOp(ticketDePrueba(id = 2))
        cola.agregar(mala)
        cola.agregar(buena)
        remoto.errorPorTicketId[1] = errorHttp(400)

        val resultado = sincronizador.sincronizar()

        assertEquals(setOf(mala.id), resultado.idsDescartados)
        assertEquals(1, resultado.descartadas)
        assertEquals(1, resultado.enviadas)
        assertEquals(0, resultado.pendientes)
        assertFalse(resultado.falloTemporal)
        assertEquals(listOf(2), remoto.ticketsActualizados.map { it.first })
    }

    @Test
    fun http500_esTemporal_yConservaLaOperacion() = runBlocking {
        cola.agregar(actualizarOp(ticketDePrueba(id = 1)))
        remoto.errorActualizar = errorHttp(500)

        val resultado = sincronizador.sincronizar()

        assertTrue(resultado.falloTemporal)
        assertEquals(1, resultado.pendientes)
        assertTrue(resultado.idsDescartados.isEmpty())
    }

    @Test
    fun fotoInexistente_seDescartaYNoSeIntentaSubir() = runBlocking {
        val op = crearOp(ticketDePrueba(), rutaFoto = File(carpeta.root, "no_existe.jpg").absolutePath)
        cola.agregar(op)

        val resultado = sincronizador.sincronizar()

        assertEquals(setOf(op.id), resultado.idsDescartados)
        assertTrue(remoto.llamadas.isEmpty())
        assertEquals(0, resultado.pendientes)
    }

    @Test
    fun creacionSinFotoNiUrl_seDescarta() = runBlocking {
        val op = crearOp(ticketDePrueba())
        cola.agregar(op)

        val resultado = sincronizador.sincronizar()

        assertEquals(setOf(op.id), resultado.idsDescartados)
        assertTrue(remoto.llamadas.isEmpty())
    }

    @Test
    fun descartarUnaOperacion_tambienBorraSuFoto() = runBlocking {
        val foto = carpeta.newFile("foto.jpg").apply { writeText("jpg") }
        cola.agregar(crearOp(ticketDePrueba(), rutaFoto = foto.absolutePath))
        remoto.errorSubirFoto = errorHttp(400)

        sincronizador.sincronizar()

        assertEquals(listOf(foto.absolutePath), archivosBorrados)
        assertEquals(0, cola.cantidad())
    }

    @Test
    fun cancelacion_sePropaga_yNoPierdeLaOperacion() {
        cola.agregar(actualizarOp(ticketDePrueba(id = 1)))
        remoto.errorActualizar = CancellationException("cancelado")

        try {
            runBlocking { sincronizador.sincronizar() }
            fail("Debía propagar la cancelación")
        } catch (_: CancellationException) {
            // esperado
        }

        assertEquals(1, cola.cantidad())
    }
}