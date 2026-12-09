package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.network.ClienteRed
import com.sistema.sistematicket.network.TicketEventDto
import com.sistema.sistematicket.network.TicketPayloadDto
import com.sistema.sistematicket.network.SpringTicketApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

// Convierte un ticket de Room al formato que espera el backend
fun Ticket.aPayload(eventoDescripcion: String, autorEvento: String): TicketPayloadDto {
    return TicketPayloadDto(
        codigo = codigo,
        solicitanteCorreo = solicitanteCorreo,
        solicitanteNombre = solicitanteNombre,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        ubicacion = ubicacion,
        fotoBase64 = fotoBase64,
        prioridad = prioridad,
        estado = estado,
        asignadoA = asignadoA,
        comentario = comentario,
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
        evidenciaBase64 = evidenciaBase64,
        historial = listOf(
            TicketEventDto(
                estado = estado,
                descripcion = eventoDescripcion,
                autor = autorEvento,
                fecha = actualizadoEn
            )
        )
    )
}

// Convierte un ticket que viene del backend al formato de Room
fun TicketPayloadDto.aTicketLocal(): Ticket {
    return Ticket(
        codigo = codigo,
        solicitanteCorreo = solicitanteCorreo,
        solicitanteNombre = solicitanteNombre,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        ubicacion = ubicacion,
        prioridad = prioridad,
        estado = estado,
        asignadoA = asignadoA,
        comentario = comentario ?: "",
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
        sincronizado = true,
        fotoBase64 = fotoBase64,
        evidenciaBase64 = evidenciaBase64
    )
}

enum class ResultadoSync { AL_DIA, SIN_RED, SIN_ACCESO, ERROR }

object SincronizadorTickets {

    private val candado = Mutex()

    suspend fun sincronizar(
        dao: TicketDAO, rol: String, correo: String, autor: String,
        api: SpringTicketApi? = null
    ): ResultadoSync = candado.withLock {
        val servicio = api ?: ClienteRed.springTicketApi
        val perfil = RolUsuario.leer(rol)
        try {
            enviarPendientes(dao, perfil, correo, autor, servicio)
            descargar(dao, perfil, correo, servicio)
            ResultadoSync.AL_DIA
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401) ResultadoSync.SIN_ACCESO else ResultadoSync.ERROR
        } catch (_: IOException) {
            ResultadoSync.SIN_RED
        }
    }

    private suspend fun enviarPendientes(dao: TicketDAO, rol: RolUsuario, correo: String, autor: String, api: SpringTicketApi) {
        for (t in dao.listarPendientes()) {
                if (!rol.puedeVer(t, correo)) continue
                if (t.eliminado) {
                    try {
                        api.eliminarTicket(t.codigo)
                    } catch (e: HttpException) {
                        if (e.code() != 404) throw e
                    }
                    dao.eliminarPorCodigo(t.codigo)
                } else {
                    val esNuevo = t.creadoEn == t.actualizadoEn
                    val evento = if (esNuevo) "Ticket creado"
                    else t.comentario.ifBlank { "Actualización de ticket" }
                    val quien = if (esNuevo) t.solicitanteNombre else autor

                    val payload = t.aPayload(evento, quien)
                    val respuesta = if (esNuevo) api.crearTicket(payload) else {
                        try {
                            api.actualizarTicket(t.codigo, payload)
                        } catch (e: HttpException) {
                            if (e.code() != 404) throw e
                            api.crearTicket(payload)
                        }
                    }

                    if (respuesta.actualizadoEn > t.actualizadoEn) {
                        dao.actualizar(respuesta.aTicketLocal().copy(id = t.id))
                    } else {
                        dao.marcarSincronizado(t.codigo, t.actualizadoEn)
                    }
                }
        }
    }

    private suspend fun descargar(dao: TicketDAO, rol: RolUsuario, correo: String, api: SpringTicketApi) {
        val remotos = when (rol) {
            RolUsuario.ADMINISTRADOR, RolUsuario.COORDINADOR -> api.listarTickets()
            RolUsuario.RESPONSABLE ->
                (api.listarTickets(asignadoA = correo) + api.listarTickets(solicitanteCorreo = correo))
                    .distinctBy { it.codigo }
            else -> api.listarTickets(solicitanteCorreo = correo)
        }

        val locales = dao.listarTodosConEliminados().associateBy { it.codigo }
        val codigosRemotos = remotos.map { it.codigo }.toSet()

        for (dto in remotos) {
            val local = locales[dto.codigo]
            when {
                local == null -> dao.insertar(dto.aTicketLocal())
                !local.sincronizado -> {}
                else -> dao.actualizar(dto.aTicketLocal().copy(id = local.id))
            }
        }

        for (local in locales.values) {
            if (local.sincronizado && local.codigo !in codigosRemotos && rol.puedeVer(local, correo)) {
                dao.eliminarPorCodigo(local.codigo)
            }
        }
    }

}
