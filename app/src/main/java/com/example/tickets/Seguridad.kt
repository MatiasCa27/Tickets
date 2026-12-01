@file:Suppress("unused", "NonAsciiCharacters")

package com.example.tickets

import android.util.Base64
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Seguridad {
    fun generarHash(clave: String, salt: ByteArray): String {
        val spec = PBEKeySpec(clave.toCharArray(), salt, 600000, 256)
        return try {
            val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
            Base64.encodeToString(hash, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun verificar(clave: String, hashGuardado: String, saltGuardado: String): Boolean {
        val salt = Base64.decode(saltGuardado, Base64.NO_WRAP)
        val hash = Base64.decode(generarHash(clave, salt), Base64.NO_WRAP)
        val hashOriginal = Base64.decode(hashGuardado, Base64.NO_WRAP)
        return MessageDigest.isEqual(hash, hashOriginal)
    }
}
