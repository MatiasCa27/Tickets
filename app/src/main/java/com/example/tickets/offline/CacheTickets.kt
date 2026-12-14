package com.example.tickets.offline

import com.example.tickets.network.TicketDTO
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import java.io.File

class CacheTickets(
    private val archivo: File,
    private val gson: Gson = Gson(),
) {
    private val tipoMapa = object : TypeToken<Map<String, List<TicketDTO>>>() {}.type

    @Synchronized
    fun guardar(clave: String, tickets: List<TicketDTO>) {
        val mapa = leerTodo().toMutableMap()
        mapa[clave] = tickets
        archivo.parentFile?.mkdirs()
        archivo.writeText(gson.toJson(mapa))
    }

    @Synchronized
    fun leer(clave: String): List<TicketDTO>? = leerTodo()[clave]

    private fun leerTodo(): Map<String, List<TicketDTO>> {
        if (!archivo.exists()) return emptyMap()
        return try {
            gson.fromJson<Map<String, List<TicketDTO>>>(archivo.readText(), tipoMapa) ?: emptyMap()
        } catch (e: JsonParseException) {
            emptyMap()
        }
    }
}
