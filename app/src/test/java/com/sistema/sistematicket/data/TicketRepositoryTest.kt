package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.SpringTicketApi
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class TicketRepositoryTest {
    private val dao = mockk<TicketDAO>(relaxed = true)
    private val api = mockk<SpringTicketApi>(relaxed = true)
    private val usuario = Usuario(id = 7, nombre = "Ana", correo = "ana@example.test", clave = "variable-prueba")
    private val ticket = Ticket(
        codigo = "MP-2", solicitanteCorreo = usuario.correo, solicitanteNombre = usuario.nombre,
        titulo = "Luz rota", descripcion = "No prende la luz del taller", categoria = "Infraestructura",
        ubicacion = "Taller", asignadoA = usuario.correo
    )

    private fun repo(rol: String) = TicketRepository(dao, api, usuario.copy(rol = rol))

    @Test
    fun cadaPerfilUsaLaConsultaDeRoomQueLeCorresponde() = runTest {
        repo("SOLICITANTE").listar()
        repo("RESPONSABLE").listar()
        repo("COORDINADOR").listar()
        repo("ADMINISTRADOR").listar()
        coVerify(exactly = 1) { dao.listarPorSolicitante(usuario.correo) }
        coVerify(exactly = 1) { dao.listarParaResponsable(usuario.correo) }
        coVerify(exactly = 2) { dao.listarTodos() }
    }

    @Test
    fun creaUnTicketLocalConFotoYDatosDelSolicitante() = runTest {
        val nuevo = slot<Ticket>()
        coEvery { dao.insertar(capture(nuevo)) } returns 2
        val codigo = repo("SOLICITANTE").crear(" Luz rota ", " No prende la luz del taller ", "Infraestructura", " Taller ", "Media", "foto")
        assertEquals(codigo, nuevo.captured.codigo)
        assertEquals(usuario.correo, nuevo.captured.solicitanteCorreo)
        assertEquals("Taller", nuevo.captured.ubicacion)
        assertEquals("foto", nuevo.captured.fotoBase64)
        assertFalse(nuevo.captured.sincronizado)
    }

    @Test
    fun responsablePuedeAvanzarPeroConservaLaAsignacionYPrioridad() = runTest {
        val cambios = slot<Ticket>()
        coEvery { dao.actualizar(capture(cambios)) } just Runs
        val responsable = repo("RESPONSABLE")
        assertTrue(responsable.puedeEditar(ticket))
        responsable.actualizar(ticket, "Cerrado", "Alta", "otro@example.test", "Prueba")
        coVerify(exactly = 0) { dao.actualizar(any()) }
        responsable.actualizar(ticket, "En proceso", "Alta", "otro@example.test", "En revisión")
        assertEquals("En proceso", cambios.captured.estado)
        assertEquals(ticket.asignadoA, cambios.captured.asignadoA)
        assertEquals(ticket.prioridad, cambios.captured.prioridad)
    }

    @Test
    fun coordinadorAsignaYAdministradorElimina() = runTest {
        val cambios = slot<Ticket>()
        coEvery { dao.actualizar(capture(cambios)) } just Runs
        val coordinador = repo("COORDINADOR")
        coordinador.actualizar(ticket, "Asignado", "Alta", "otro@example.test", "")
        assertEquals("otro@example.test", cambios.captured.asignadoA)
        coordinador.eliminar(ticket)
        repo("ADMINISTRADOR").eliminar(ticket)
        coVerify(exactly = 1) { dao.marcarEliminado(ticket.codigo, any()) }
    }

    @Test
    fun sincronizaYConsultaElHistorialPorCodigo() = runTest {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { api.historial(ticket.codigo) } returns emptyList()
        val repo = repo("SOLICITANTE")
        assertEquals(ResultadoSync.AL_DIA, repo.sincronizar())
        assertTrue(repo.historial(ticket).isEmpty())
    }
}
