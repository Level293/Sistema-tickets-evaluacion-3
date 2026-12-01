package com.sistema.sistematicket.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun requerido_vacio_devuelve_error() {
        assertEquals("Nombre es obligatorio", Validators.requerido("  ", "Nombre"))
    }

    @Test
    fun requerido_con_texto_es_valido() {
        assertNull(Validators.requerido("Ana", "Nombre"))
    }

    @Test
    fun nombre_vacio_corto_y_valido() {
        assertEquals("El nombre es obligatorio", Validators.nombre(""))
        assertEquals("Mínimo 3 caracteres", Validators.nombre("Al"))
        assertNull(Validators.nombre("Ana"))
    }

    @Test
    fun correo_vacio_invalido_y_valido() {
        assertEquals("El correo es obligatorio", Validators.correo(""))
        assertEquals("Correo no válido", Validators.correo("ana.correo.cl"))
        assertNull(Validators.correo("ana@correo.cl"))
    }

    @Test
    fun clave_cumple_cada_regla() {
        assertEquals("Mínimo 8 caracteres", Validators.clave("Abc123"))
        assertEquals("Debe incluir un número", Validators.clave("Abcdefgh"))
        assertEquals("Debe incluir una mayúscula", Validators.clave("abcdefg1"))
        assertNull(Validators.clave("Abcdefg1"))
    }

    @Test
    fun confirmar_clave() {
        assertEquals("Confirma tu contraseña", Validators.confirmar("Abcdefg1", ""))
        assertEquals("Las contraseñas no coinciden", Validators.confirmar("Abcdefg1", "Abcdefg2"))
        assertNull(Validators.confirmar("Abcdefg1", "Abcdefg1"))
    }

    @Test
    fun titulo_del_ticket() {
        assertEquals("El título es obligatorio", Validators.tituloTicket(""))
        assertEquals("Mínimo 4 caracteres", Validators.tituloTicket("abc"))
        assertEquals("Máximo 120 caracteres", Validators.tituloTicket("a".repeat(121)))
        assertNull(Validators.tituloTicket("Fuga de agua"))
    }

    @Test
    fun descripcion_del_ticket() {
        assertEquals("La descripción es obligatoria", Validators.descripcionTicket(""))
        assertEquals("Mínimo 10 caracteres", Validators.descripcionTicket("corta"))
        assertEquals("Máximo 3000 caracteres", Validators.descripcionTicket("a".repeat(3001)))
        assertNull(Validators.descripcionTicket("Hay una fuga en los baños"))
    }
}