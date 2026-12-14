package com.example.tickets.offline

import android.annotation.SuppressLint
import android.content.Context
import com.example.tickets.BuildConfig
import com.example.tickets.network.RetrofitClient
import com.example.tickets.network.TicketDTO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ResultadoEnvio {
    ENVIADO,
    GUARDADO_PARA_DESPUES,
    RECHAZADO,
}

class GestorOffline private constructor(private val contexto: Context) {

    private val cola = ColaPendientes(File(contexto.filesDir, "cola_pendientes.json"))
    private val cache = CacheTickets(File(contexto.filesDir, "cache_tickets.json"))
    private val sincronizador = SincronizadorPendientes(
        cola,
        RepositorioRemotoRetrofit(
            RetrofitClient.getTicketsApiService(),
            RetrofitClient.getImgBbApiService(),
            BuildConfig.IMGBB_API_KEY,
        ),
    )

    fun pendientes(): List<OperacionPendiente> = cola.listar()

    fun guardarEnCache(clave: String, tickets: List<TicketDTO>) = cache.guardar(clave, tickets)

    fun leerDeCache(clave: String): List<TicketDTO>? = cache.leer(clave)

    fun conPendientesAplicados(tickets: List<TicketDTO>): List<TicketDTO> =
        aplicarActualizacionesPendientes(tickets, cola.listar())

    suspend fun sincronizar(programarSiQuedan: Boolean = true): ResultadoSincronizacion {
        val resultado = withContext(Dispatchers.IO) { sincronizador.sincronizar() }
        if (programarSiQuedan && (resultado.pendientes > 0)) {
            SincronizacionWorker.programar(contexto)
        }
        return resultado
    }

    suspend fun encolarCreacion(
        ticket: TicketDTO,
        rutaFoto: String?,
        imagenUrl: String?,
    ): ResultadoEnvio {
        val operacion = OperacionPendiente(
            tipo = TipoOperacion.CREAR_TICKET,
            ticket = ticket,
            rutaFoto = rutaFoto,
            imagenUrl = imagenUrl,
        )
        withContext(Dispatchers.IO) { cola.agregar(operacion) }
        return enviarAhora(operacion.id)
    }

    suspend fun encolarActualizacion(ticket: TicketDTO): ResultadoEnvio {
        val operacion = OperacionPendiente(
            tipo = TipoOperacion.ACTUALIZAR_TICKET,
            ticket = ticket,
        )
        withContext(Dispatchers.IO) { cola.agregarReemplazandoActualizacion(operacion) }
        return enviarAhora(operacion.id)
    }

    private suspend fun enviarAhora(id: String): ResultadoEnvio {
        if (!Conectividad.hayInternet(contexto)) {
            SincronizacionWorker.programar(contexto)
            return ResultadoEnvio.GUARDADO_PARA_DESPUES
        }
        val (_, _, _, _, idsDescartados) = sincronizar()
        return when {
            id in idsDescartados -> ResultadoEnvio.RECHAZADO
            cola.listar().any { it.id == id } -> ResultadoEnvio.GUARDADO_PARA_DESPUES
            else -> ResultadoEnvio.ENVIADO
        }
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var instancia: GestorOffline? = null

        fun obtener(contexto: Context): GestorOffline =
            instancia ?: synchronized(this) {
                instancia ?: GestorOffline(contexto.applicationContext).also { instancia = it }
            }
    }
}