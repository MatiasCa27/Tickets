package com.example.tickets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionUsuarioTest {

    // ---------- esCorreoValido ----------

    @Test
    fun correosValidos_sonAceptados() {
        listOf(
            "ana@duoc.cl",
            "juan.perez+tickets@correo.com",
            "a_b-c@sub.dominio.cl",
            "  ana@duoc.cl  ",
        ).forEach { assertTrue("$it debería ser válido", esCorreoValido(it)) }
    }

    @Test
    fun correosInvalidos_sonRechazados() {
        listOf(
            "",
            "ana",
            "ana@",
            "@duoc.cl",
            "ana@duoc",
            "ana@duoc.c",
            "ana duoc@duoc.cl",
            "ana@@duoc.cl",
        ).forEach { assertFalse("$it debería ser inválido", esCorreoValido(it)) }
    }

    // ---------- validarRegistro ----------

    private fun registro(
        nombre: String = "Ana Pérez",
        correo: String = "ana@duoc.cl",
        password: String = "clave123",
        confirmar: String = password,
    ) = validarRegistro(nombre, correo, password, confirmar)

    @Test
    fun registroValido_noRetornaError() {
        assertNull(registro())
    }

    @Test
    fun registro_camposVacios() {
        val esperado = "Complete todos los campos"
        assertEquals(esperado, registro(nombre = "  "))
        assertEquals(esperado, registro(correo = ""))
        assertEquals(esperado, registro(password = "", confirmar = "x"))
        assertEquals(esperado, registro(confirmar = ""))
    }

    @Test
    fun registro_nombreFueraDeRango() {
        val esperado = "El nombre debe tener entre 4 y 120 caracteres"
        assertEquals(esperado, registro(nombre = "abc"))
        assertEquals(esperado, registro(nombre = " ab "))
        assertEquals(esperado, registro(nombre = "a".repeat(121)))
        assertNull(registro(nombre = "a".repeat(4)))
        assertNull(registro(nombre = "a".repeat(120)))
    }

    @Test
    fun registro_correoInvalidoOMuyLargo() {
        val esperado = "Ingrese un correo válido (máx 60 caracteres)"
        assertEquals(esperado, registro(correo = "sin-arroba"))
        assertEquals(esperado, registro(correo = "a".repeat(53) + "@duoc.cl")) // 61 caracteres
        assertNull(registro(correo = "a".repeat(52) + "@duoc.cl")) // exactamente 60
    }

    @Test
    fun registro_passwordFueraDeRango() {
        val esperado = "La contraseña debe tener entre 4 y 20 caracteres"
        assertEquals(esperado, registro(password = "abc"))
        assertEquals(esperado, registro(password = "a".repeat(21)))
        assertNull(registro(password = "abcd"))
        assertNull(registro(password = "a".repeat(20)))
    }

    @Test
    fun registro_passwordNoSeRecorta() {
        // La contraseña se compara tal cual: los espacios cuentan.
        assertNull(registro(password = "  ab  "))
    }

    @Test
    fun registro_contrasenasDistintas() {
        assertEquals(
            "Las contraseñas no coinciden",
            registro(password = "clave123", confirmar = "clave124"),
        )
    }

    @Test
    fun registro_elPrimerErrorTienePrioridad() {
        assertEquals(
            "El nombre debe tener entre 4 y 120 caracteres",
            registro(nombre = "ab", correo = "mal", password = "x", confirmar = "y"),
        )
    }

    // ---------- validarLogin ----------

    @Test
    fun loginValido_noRetornaError() {
        assertNull(validarLogin("ana@duoc.cl", "x"))
    }

    @Test
    fun login_camposVacios() {
        assertEquals("Complete todos los campos", validarLogin("", "clave"))
        assertEquals("Complete todos los campos", validarLogin("ana@duoc.cl", "  "))
    }

    @Test
    fun login_correoInvalido() {
        assertEquals("Ingrese un correo válido", validarLogin("ana", "clave"))
    }

    // ---------- validarNombrePerfil ----------

    @Test
    fun perfil_nombreVacio() {
        assertEquals("El nombre no puede estar vacío", validarNombrePerfil("   "))
    }

    @Test
    fun perfil_nombreFueraDeRango() {
        val esperado = "El nombre debe tener entre 4 y 120 caracteres"
        assertEquals(esperado, validarNombrePerfil("abc"))
        assertEquals(esperado, validarNombrePerfil("a".repeat(121)))
    }

    @Test
    fun perfil_nombreValido() {
        assertNull(validarNombrePerfil("Anas"))
        assertNull(validarNombrePerfil("a".repeat(120)))
    }
}