package com.sistema.sistematicket.network

import org.junit.Assert.assertEquals
import org.junit.Test

class DescribirClimaTest {

    @Test
    fun describe_los_codigos_conocidos() {
        assertEquals("Despejado", describirClima(0))
        assertEquals("Parcialmente nublado", describirClima(2))
        assertEquals("Neblina", describirClima(45))
        assertEquals("Llovizna", describirClima(53))
        assertEquals("Lluvia", describirClima(61))
        assertEquals("Nieve", describirClima(73))
        assertEquals("Chubascos", describirClima(80))
        assertEquals("Tormenta eléctrica", describirClima(95))
    }

    @Test
    fun codigo_desconocido_devuelve_condicion_variable() {
        assertEquals("Condición variable", describirClima(999))
    }
}