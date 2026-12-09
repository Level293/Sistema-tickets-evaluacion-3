package com.sistema.sistematicket.utils

import org.junit.Assert.*
import org.junit.Test

class ClavesTest {
    @Test
    fun usaSalYRechazaUnaClaveDistinta() {
        val hash = Claves.hashear("Cuenta123")
        assertNotEquals(hash, Claves.hashear("Cuenta123"))
        assertTrue(Claves.verificar("Cuenta123", hash))
        assertFalse(Claves.verificar("Otra1234", hash))
        assertFalse(Claves.necesitaActualizar(hash))
    }

    @Test
    fun permiteActualizarUnaCuentaAnteriorYRechazaHashMalformado() {
        assertTrue(Claves.necesitaActualizar("Clave123"))
        assertTrue(Claves.verificar("Clave123", "Clave123"))
        assertFalse(Claves.verificar("Clave123", "pbkdf2:?!:?!"))
        assertFalse(Claves.verificar("Clave123", "pbkdf2:AA==:AAA="))
    }
}
