package com.example.tickets.offline

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.File
import java.io.FileNotFoundException

data class ResultadoSincronizacion(
    val enviadas: Int,
    val descartadas: Int,
    val pendientes: Int,
    val falloTemporal: Boolean,
    val idsDescartados: Set<String> = emptySet(),
)

fun esFalloPermanente(error: Throwable): Boolean = when (error) {
    is ErrorPermanente, is FileNotFoundException -> true
    is HttpException -> {
        val codigo = error.code()
        codigo in 400..499 && codigo != 408 && codigo != 429
    }
    else -> false
}

class SincronizadorPendientes(
    private val cola: ColaPendientes,
    private val remoto: RepositorioRemoto,
    private val borrarArchivo: (String) -> Unit = { File(it).delete() },
) {
    private val mutex = Mutex()

    suspend fun sincronizar(): ResultadoSincronizacion = mutex.withLock {
        var enviadas = 0
        var falloTemporal = false
        val descartados = mutableSetOf<String>()

        for (operacion in cola.listar()) {
            try {
                procesar(operacion)
                finalizar(operacion)
                enviadas++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (esFalloPermanente(e)) {
                    finalizar(operacion)
                    descartados += operacion.id
                } else {
                    falloTemporal = true
                    break
                }
            }
        }

        ResultadoSincronizacion(
            enviadas = enviadas,
            descartadas = descartados.size,
            pendientes = cola.cantidad(),
            falloTemporal = falloTemporal,
            idsDescartados = descartados,
        )
    }

    private fun finalizar(operacion: OperacionPendiente) {
        cola.eliminar(operacion.id)
        operacion.rutaFoto?.let(borrarArchivo)
    }

    private suspend fun procesar(operacion: OperacionPendiente) {
        when (operacion.tipo) {
            TipoOperacion.CREAR_TICKET -> procesarCreacion(operacion)
            TipoOperacion.ACTUALIZAR_TICKET -> {
                val id = operacion.ticket.ticketId
                    ?: throw ErrorPermanente("La actualización no tiene ticket_id")
                remoto.actualizarTicket(id, operacion.ticket)
            }
        }
    }

    private suspend fun procesarCreacion(inicial: OperacionPendiente) {
        var operacion = inicial

        if (operacion.imagenId == null) {
            val urlExistente = operacion.imagenUrl
            val url: String = if (!urlExistente.isNullOrBlank()) {
                urlExistente
            } else {
                val ruta = operacion.rutaFoto
                    ?: throw ErrorPermanente("La operación no tiene fotografía ni URL de imagen")
                val archivo = File(ruta)
                if (!archivo.exists()) throw FileNotFoundException(ruta)
                val subida = remoto.subirFoto(archivo)
                operacion = operacion.copy(imagenUrl = subida)
                cola.actualizar(operacion)
                subida
            }

            val imagenId = remoto.crearImagen(url)
            operacion = operacion.copy(imagenId = imagenId)
            cola.actualizar(operacion)
        }

        val imagenId = operacion.imagenId
            ?: throw ErrorPermanente("No se pudo obtener el imagen_id")
        remoto.crearTicket(operacion.ticket.copy(imagenId = imagenId))
    }
}