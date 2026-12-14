package com.example.tickets.offline

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import java.io.File

class ColaPendientes(
    private val archivo: File,
    private val gson: Gson = Gson(),
) {
    private val tipoLista = object : TypeToken<List<OperacionPendiente>>() {}.type

    @Synchronized
    fun listar(): List<OperacionPendiente> = leer()

    @Synchronized
    fun cantidad(): Int = leer().size

    @Synchronized
    fun agregar(operacion: OperacionPendiente) {
        guardar(leer() + operacion)
    }

    @Synchronized
    fun agregarReemplazandoActualizacion(operacion: OperacionPendiente) {
        val ticketId = operacion.ticket.ticketId
        val base = if (operacion.tipo == TipoOperacion.ACTUALIZAR_TICKET && ticketId != null) {
            leer().filterNot {
                it.tipo == TipoOperacion.ACTUALIZAR_TICKET && it.ticket.ticketId == ticketId
            }
        } else {
            leer()
        }
        guardar(base + operacion)
    }

    @Synchronized
    fun actualizar(operacion: OperacionPendiente) {
        guardar(leer().map { if (it.id == operacion.id) operacion else it })
    }

    @Synchronized
    fun eliminar(id: String) {
        guardar(leer().filterNot { it.id == id })
    }

    private fun leer(): List<OperacionPendiente> {
        if (!archivo.exists()) return emptyList()
        return try {
            gson.fromJson<List<OperacionPendiente>>(archivo.readText(), tipoLista) ?: emptyList()
        } catch (e: JsonParseException) {
            emptyList()
        }
    }

    private fun guardar(operaciones: List<OperacionPendiente>) {
        archivo.parentFile?.mkdirs()
        val temporal = File(archivo.parentFile, archivo.name + ".tmp")
        temporal.writeText(gson.toJson(operaciones))
        if (!temporal.renameTo(archivo)) {
            archivo.writeText(gson.toJson(operaciones))
            temporal.delete()
        }
    }
}
