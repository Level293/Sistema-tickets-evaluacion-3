package com.sistema.sistematicket.utils

import com.sistema.sistematicket.viewmodel.TicketsViewModel
import org.junit.Assert.*
import org.junit.Test

class FormularioTicketTest {
    @Test
    fun reportaErroresEnLosTresCampos() {
        val errores = TicketsViewModel.validar("", "corta", " ")
        assertTrue(errores.hayErrores)
        assertNotNull(errores.titulo)
        assertNotNull(errores.descripcion)
        assertNotNull(errores.ubicacion)
    }

    @Test
    fun aceptaUnReporteValidoConEspaciosYPuedeValidarLimites() {
        assertFalse(TicketsViewModel.validar(" Cerradura dañada ", " La puerta no permite cerrar ", " Entrada ").hayErrores)
        assertNotNull(Validators.ubicacionTicket("x".repeat(121)))
        assertNotNull(Validators.tituloTicket("x".repeat(121)))
        assertNotNull(Validators.descripcionTicket("x".repeat(3001)))
    }
}
