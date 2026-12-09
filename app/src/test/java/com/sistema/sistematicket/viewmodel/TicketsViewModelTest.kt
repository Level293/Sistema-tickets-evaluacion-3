package com.sistema.sistematicket.viewmodel

import com.sistema.sistematicket.data.ResultadoSync
import com.sistema.sistematicket.data.TicketRepository
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.network.TicketEventDto
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TicketsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo = mockk<TicketRepository>(relaxed = true)
    private val ticket = Ticket(
        codigo = "MP-3", solicitanteCorreo = "ana@example.test", solicitanteNombre = "Ana",
        titulo = "Puerta dañada", descripcion = "La puerta no cierra bien", categoria = "Infraestructura", ubicacion = "Sala"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { repo.rol } returns RolUsuario.ADMINISTRADOR
        coEvery { repo.listar() } returns listOf(ticket)
        coEvery { repo.sincronizar() } returns ResultadoSync.AL_DIA
    }

    @After
    fun terminar() = Dispatchers.resetMain()

    @Test
    fun muestraFasesDeCargaYConservaDatosVisiblesSinRed() = runTest(dispatcher) {
        val modelo = TicketsViewModel(repo)
        coEvery { repo.sincronizar() } returns ResultadoSync.SIN_RED
        modelo.recargar()
        assertTrue(modelo.ui.value.trabajando)
        modelo.recargar()
        advanceUntilIdle()
        assertFalse(modelo.ui.value.trabajando)
        assertEquals(listOf(ticket), modelo.ui.value.tickets)
        assertTrue(modelo.ui.value.mensaje.contains("Sin conexión"))
        coVerify(exactly = 1) { repo.sincronizar() }
    }

    @Test
    fun validaAntesDeGuardarYNotificaElCodigoDelTicketValido() = runTest(dispatcher) {
        val modelo = TicketsViewModel(repo)
        assertTrue(modelo.crear("", "", "", "", "Media", null).hayErrores)
        coVerify(exactly = 0) { repo.crear(any(), any(), any(), any(), any(), any()) }
        coEvery { repo.crear(any(), any(), any(), any(), any(), any()) } returns ticket.codigo
        assertFalse(modelo.crear(ticket.titulo, ticket.descripcion, ticket.categoria, ticket.ubicacion, "Media", null).hayErrores)
        advanceUntilIdle()
        assertEquals("Ticket ${ticket.codigo} registrado", modelo.ui.value.mensaje)
    }

    @Test
    fun guardaCambiosYDaRetroalimentacionSiFaltaLaClave() = runTest(dispatcher) {
        val modelo = TicketsViewModel(repo)
        coEvery { repo.sincronizar() } returns ResultadoSync.SIN_ACCESO
        modelo.actualizar(ticket, "Asignado", "Alta", "responsable@example.test", "En revisión")
        advanceUntilIdle()
        assertTrue(modelo.ui.value.mensaje.contains("clave de conexión"))
        coVerify { repo.actualizar(ticket, "Asignado", "Alta", "responsable@example.test", "En revisión") }
        modelo.eliminar(ticket)
        advanceUntilIdle()
        coVerify { repo.eliminar(ticket) }
    }

    @Test
    fun presentaHistorialYExplicaSiNoHayConexion() = runTest(dispatcher) {
        val modelo = TicketsViewModel(repo)
        coEvery { repo.historial(ticket) } throws IOException("sin red")
        modelo.abrirDetalle(ticket)
        advanceUntilIdle()
        assertTrue(modelo.ui.value.estadoHistorial.contains("sin conexión"))
        coEvery { repo.historial(ticket) } returns listOf(TicketEventDto(1, "Asignado", "Revisión", "Ana", 10))
        modelo.abrirDetalle(ticket)
        advanceUntilIdle()
        assertEquals("Revisión", modelo.ui.value.historial.single().descripcion)
        modelo.cerrarDetalle()
        assertNull(modelo.ui.value.detalle)
        assertTrue(modelo.ui.value.historial.isEmpty())
    }
}
