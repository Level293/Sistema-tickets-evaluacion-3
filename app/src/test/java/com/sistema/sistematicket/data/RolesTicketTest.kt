package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Ticket
import org.junit.Assert.*
import org.junit.Test

class RolesTicketTest {
    private val ticket = Ticket(
        codigo = "MP-1", solicitanteCorreo = "docente@example.test", solicitanteNombre = "Docente",
        titulo = "Lámpara rota", descripcion = "La lámpara dejó de encender", categoria = "Infraestructura",
        ubicacion = "Sala", asignadoA = "responsable@example.test"
    )

    @Test
    fun distingueLosCuatroPerfiles() {
        val propio = ticket.solicitanteCorreo
        val responsable = "RESPONSABLE@example.test"
        assertTrue(RolUsuario.SOLICITANTE.puedeVer(ticket, propio))
        assertFalse(RolUsuario.SOLICITANTE.puedeEditar(ticket, propio))
        assertFalse(RolUsuario.SOLICITANTE.puedeVer(ticket, responsable))
        assertTrue(RolUsuario.RESPONSABLE.puedeEditar(ticket, responsable))
        assertFalse(RolUsuario.RESPONSABLE.puedeEditar(ticket, propio))
        assertFalse(RolUsuario.RESPONSABLE.asigna)
        assertTrue(RolUsuario.COORDINADOR.asigna)
        assertFalse(RolUsuario.COORDINADOR.elimina)
        assertTrue(RolUsuario.ADMINISTRADOR.elimina)
    }

    @Test
    fun mantieneLosRolesDeInstalacionesAnteriores() {
        assertEquals(RolUsuario.ADMINISTRADOR, RolUsuario.leer("ADMIN_TI"))
        assertEquals(RolUsuario.RESPONSABLE, RolUsuario.leer("MANTENCION"))
        assertEquals(RolUsuario.COORDINADOR, RolUsuario.leer("COORDINADOR"))
        assertEquals(RolUsuario.SOLICITANTE, RolUsuario.leer("otro"))
    }
}
