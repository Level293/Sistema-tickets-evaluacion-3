package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.network.SpringTicketApi
import com.sistema.sistematicket.network.TicketPayloadDto
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException


class SincronizadorTicketsTest {

    // Objetos falsos: no usan base de datos ni internet reales
    private val dao = mockk<TicketDAO>(relaxed = true)
    private val api = mockk<SpringTicketApi>()

    private val correo = "ana@correo.cl"

    private fun ticket(
        codigo: String,
        sincronizado: Boolean = false,
        eliminado: Boolean = false
    ) = Ticket(
        id = 1,
        codigo = codigo,
        solicitanteCorreo = correo,
        solicitanteNombre = "Ana",
        titulo = "Fuga de agua",
        descripcion = "Hay una fuga en los baños",
        categoria = "Infraestructura",
        ubicacion = "Baños",
        creadoEn = 1000L,
        actualizadoEn = 1000L,
        sincronizado = sincronizado,
        eliminado = eliminado
    )

    private fun payload(codigo: String): TicketPayloadDto =
        ticket(codigo, sincronizado = true).aPayload("evento", "Ana")

    private fun sincronizar(rol: String = "SOLICITANTE") = runBlocking {
        SincronizadorTickets.sincronizar(dao, rol, correo, "Ana", api)
    }

    @Test
    fun ticket_pendiente_se_envia_y_se_marca_sincronizado() {
        val t = ticket("MP-1")
        coEvery { dao.listarPendientes() } returns listOf(t)
        coEvery { api.crearTicket(any()) } returns payload("MP-1")
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar()

        coVerify { api.crearTicket(any()) }
        coVerify { dao.marcarSincronizado("MP-1", 1000L) }
    }

    @Test
    fun sin_conexion_no_marca_sincronizado_ni_descarga() {
        coEvery { dao.listarPendientes() } returns listOf(ticket("MP-1"))
        coEvery { api.crearTicket(any()) } throws IOException("sin red")

        sincronizar()

        coVerify(exactly = 0) { dao.marcarSincronizado(any(), any()) }
        coVerify(exactly = 0) { api.listarTickets(any(), any()) }
    }

    @Test
    fun si_el_servidor_tiene_version_mas_nueva_se_queda_con_esa() {
        coEvery { dao.listarPendientes() } returns listOf(ticket("MP-1"))
        coEvery { api.crearTicket(any()) } returns payload("MP-1").copy(actualizadoEn = 5000L)
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar()

        coVerify { dao.actualizar(any()) }
        coVerify(exactly = 0) { dao.marcarSincronizado(any(), any()) }
    }

    @Test
    fun ticket_eliminado_se_borra_en_el_servidor_y_en_el_telefono() {
        coEvery { dao.listarPendientes() } returns listOf(ticket("MP-1", eliminado = true))
        coEvery { api.eliminarTicket("MP-1") } just Runs
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar()

        coVerify { api.eliminarTicket("MP-1") }
        coVerify { dao.eliminarPorCodigo("MP-1") }
    }

    @Test
    fun ticket_nuevo_del_servidor_se_guarda_en_el_telefono() {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns listOf(payload("MP-9"))
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar()

        coVerify { dao.insertar(match { it.codigo == "MP-9" && it.sincronizado }) }
    }

    @Test
    fun ticket_con_cambios_pendientes_no_se_pisa_con_el_del_servidor() {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns listOf(payload("MP-1"))
        coEvery { dao.listarTodosConEliminados() } returns listOf(ticket("MP-1", sincronizado = false))

        sincronizar()

        coVerify(exactly = 0) { dao.actualizar(any()) }
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun ticket_sincronizado_se_actualiza_con_el_del_servidor() {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns listOf(payload("MP-1").copy(estado = "Solucionado"))
        coEvery { dao.listarTodosConEliminados() } returns listOf(ticket("MP-1", sincronizado = true))

        sincronizar()

        coVerify { dao.actualizar(match { it.estado == "Solucionado" }) }
    }

    @Test
    fun ticket_que_el_servidor_ya_no_tiene_se_borra_del_telefono() {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns listOf(ticket("MP-5", sincronizado = true))

        sincronizar()

        coVerify { dao.eliminarPorCodigo("MP-5") }
    }

    @Test
    fun administrador_descarga_todos_los_tickets() {
        coEvery { dao.listarPendientes() } returns emptyList()
        coEvery { api.listarTickets(any(), any()) } returns emptyList()
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar(rol = "ADMINISTRADOR")

        coVerify { api.listarTickets(null, null) }
    }

    @Test
    fun responsable_junta_asignados_y_creados_sin_repetir() {
        coEvery { dao.listarPendientes() } returns emptyList()
        // Las dos consultas devuelven el mismo ticket: debe guardarse una sola vez
        coEvery { api.listarTickets(any(), any()) } returns listOf(payload("MP-3"))
        coEvery { dao.listarTodosConEliminados() } returns emptyList()

        sincronizar(rol = "RESPONSABLE")

        coVerify(exactly = 1) { dao.insertar(any()) }
    }

    @Test
    fun losCambiosPendientesDeOtroSolicitanteQuedanEnRoom() {
        val ajeno = ticket("MP-OTRO").copy(solicitanteCorreo = "otro@example.test")
        coEvery { dao.listarPendientes() } returns listOf(ajeno)
        coEvery { api.listarTickets(any(), any()) } returns emptyList()

        assertEquals(ResultadoSync.AL_DIA, sincronizar())

        coVerify(exactly = 0) { api.crearTicket(any()) }
        coVerify(exactly = 0) { dao.marcarSincronizado(any(), any()) }
        coVerify(exactly = 0) { dao.eliminarPorCodigo("MP-OTRO") }
    }

    @Test
    fun unaSesionVencidaYPersistenciaRechazadaDanRespuestasDistintas() {
        coEvery { dao.listarPendientes() } returns listOf(ticket("MP-1"))
        coEvery { api.crearTicket(any()) } throws errorHttp(401)
        assertEquals(ResultadoSync.SIN_ACCESO, sincronizar())

        coEvery { api.crearTicket(any()) } throws errorHttp(403)
        assertEquals(ResultadoSync.ERROR, sincronizar())
        coVerify(exactly = 0) { dao.marcarSincronizado(any(), any()) }
    }

    @Test
    fun siFaltaElTicketAlEditarEnviaElReporteCompleto() {
        val editado = ticket("MP-1").copy(actualizadoEn = 2000L, estado = "Revisado")
        coEvery { dao.listarPendientes() } returns listOf(editado)
        coEvery { api.actualizarTicket("MP-1", any()) } throws errorHttp(404)
        coEvery { api.crearTicket(any()) } returns payload("MP-1").copy(actualizadoEn = 2000L)
        coEvery { api.listarTickets(any(), any()) } returns emptyList()

        assertEquals(ResultadoSync.AL_DIA, sincronizar())

        coVerify { api.crearTicket(match { it.estado == "Revisado" }) }
        coVerify { dao.marcarSincronizado("MP-1", 2000L) }
    }

    @Test
    fun siElTicketYaFueEliminadoEnNeonFinalizaElBorradoLocal() {
        coEvery { dao.listarPendientes() } returns listOf(ticket("MP-1", eliminado = true))
        coEvery { api.eliminarTicket("MP-1") } throws errorHttp(404)
        coEvery { api.listarTickets(any(), any()) } returns emptyList()

        assertEquals(ResultadoSync.AL_DIA, sincronizar(rol = "ADMINISTRADOR"))

        coVerify { dao.eliminarPorCodigo("MP-1") }
    }

    @Test
    fun aPayload_copia_los_datos_y_agrega_un_evento_al_historial() {
        val p = ticket("MP-1").aPayload("Ticket creado", "Ana")

        assertEquals("MP-1", p.codigo)
        assertEquals(1, p.historial.size)
        assertEquals("Ticket creado", p.historial[0].descripcion)
    }

    @Test
    fun aTicketLocal_queda_sincronizado_y_comentario_null_pasa_a_vacio() {
        val t = payload("MP-1").copy(comentario = null).aTicketLocal()

        assertTrue(t.sincronizado)
        assertEquals("", t.comentario)
    }

    private fun errorHttp(codigo: Int) = HttpException(Response.error<Unit>(codigo, "Respuesta de prueba".toResponseBody()))
}
