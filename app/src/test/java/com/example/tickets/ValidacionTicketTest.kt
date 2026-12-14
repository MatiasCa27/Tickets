package com.example.tickets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionTicketTest {

    private fun validar(
        titulo: String = "Fuga de agua",
        descripcion: String = "Hay una fuga en el baño del segundo piso",
        ubicacion: String = "Baño segundo piso",
        imagenUrl: String = "https://i.ibb.co/foto.jpg",
        tieneFotoPendiente: Boolean = false,
    ) = validarNuevoTicket(titulo, descripcion, ubicacion, imagenUrl, tieneFotoPendiente)

    @Test
    fun datosValidos_noRetornaError() {
        assertNull(validar())
    }

    @Test
    fun tituloEnLosLimites_esValido() {
        assertNull(validar(titulo = "a".repeat(4)))
        assertNull(validar(titulo = "a".repeat(40)))
    }

    @Test
    fun tituloMuyCortoOMuyLargo_retornaError() {
        assertEquals("El título debe tener entre 4 y 40 caracteres", validar(titulo = "abc"))
        assertEquals("El título debe tener entre 4 y 40 caracteres", validar(titulo = "a".repeat(41)))
    }

    @Test
    fun tituloSeValidaSinEspaciosALosLados() {
        assertEquals("El título debe tener entre 4 y 40 caracteres", validar(titulo = "  ab  "))
    }

    @Test
    fun descripcionFueraDeRango_retornaError() {
        val esperado = "La descripción debe tener entre 4 y 200 caracteres"
        assertEquals(esperado, validar(descripcion = "abc"))
        assertEquals(esperado, validar(descripcion = "a".repeat(201)))
        assertNull(validar(descripcion = "a".repeat(200)))
    }

    @Test
    fun ubicacionFueraDeRango_retornaError() {
        val esperado = "La ubicación debe tener entre 4 y 200 caracteres"
        assertEquals(esperado, validar(ubicacion = "abc"))
        assertEquals(esperado, validar(ubicacion = "a".repeat(201)))
        assertNull(validar(ubicacion = "a".repeat(200)))
    }

    @Test
    fun urlDeImagenMayorA500_retornaError() {
        assertEquals(
            "La URL de la imagen no puede superar 500 caracteres",
            validar(imagenUrl = "h".repeat(501)),
        )
        assertNull(validar(imagenUrl = "h".repeat(500)))
    }

    @Test
    fun sinUrlYSinFoto_retornaError() {
        assertEquals(
            "Debe tomar una fotografía (o ingresar una URL válida de máx 500 caracteres)",
            validar(imagenUrl = "", tieneFotoPendiente = false),
        )
    }

    @Test
    fun sinUrlPeroConFotoPendiente_esValido() {
        assertNull(validar(imagenUrl = "", tieneFotoPendiente = true))
    }

    @Test
    fun urlSoloConEspacios_cuentaComoVacia() {
        assertEquals(
            "Debe tomar una fotografía (o ingresar una URL válida de máx 500 caracteres)",
            validar(imagenUrl = "   ", tieneFotoPendiente = false),
        )
    }

    @Test
    fun elPrimerErrorTienePrioridadSobreLosDemas() {
        assertEquals(
            "El título debe tener entre 4 y 40 caracteres",
            validar(titulo = "a", descripcion = "b", ubicacion = "c", imagenUrl = ""),
        )
    }
}