package com.sistema.sistematicket.utils

import java.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Claves {

    private const val PREFIJO = "pbkdf2:"
    private const val ITERACIONES = 120_000
    private const val BITS = 256

    fun hashear(clave: String): String {
        val sal = ByteArray(16)
        SecureRandom().nextBytes(sal)
        val hash = derivar(clave, sal)
        return PREFIJO + codificar(sal) + ":" + codificar(hash)
    }

    fun verificar(clave: String, guardada: String): Boolean {
        if (!guardada.startsWith(PREFIJO)) return clave == guardada

        val partes = guardada.removePrefix(PREFIJO).split(":")
        if (partes.size != 2) return false
        return try {
            val sal = Base64.getDecoder().decode(partes[0])
            val esperado = Base64.getDecoder().decode(partes[1])
            sal.size == 16 && esperado.size == BITS / 8 && MessageDigest.isEqual(esperado, derivar(clave, sal))
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    fun necesitaActualizar(guardada: String): Boolean = !guardada.startsWith(PREFIJO)

    private fun derivar(clave: String, sal: ByteArray): ByteArray {
        val spec = PBEKeySpec(clave.toCharArray(), sal, ITERACIONES, BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
    }

    private fun codificar(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)
}
