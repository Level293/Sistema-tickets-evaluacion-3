package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.network.ClienteRed
import com.sistema.sistematicket.network.TicketEventDto
import com.sistema.sistematicket.network.TicketPayloadDto
import com.sistema.sistematicket.network.SpringTicketApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import android.util.Log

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
        prioridad = prioridad,
        estado = estado,
        asignadoA = asignadoA,
        comentario = comentario,
        creadoEn = creadoEn,
        actualizadoEn = actualizadoEn,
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
        sincronizado = true
    )
}

object SincronizadorTickets {

    private val candado = Mutex()

    suspend fun sincronizar(
        dao: TicketDAO, rol: String, correo: String, autor: String,
        api: SpringTicketApi? = null
    ) {
        candado.withLock {
            val servicio = api ?: try {
                ClienteRed.springTicketApi
            } catch (e: Exception) {
                Log.e("SYNC", "No se pudo crear el cliente Retrofit", e)
                return
            }
            Log.d("SYNC", "sincronizar() iniciado para $correo")
            val hayConexion = enviarPendientes(dao, autor, servicio)
            if (hayConexion) {
                try {
                    descargar(dao, rol, correo, servicio)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("SYNC", "Falló la descarga", e)
                }
            }
        }
    }

    private suspend fun enviarPendientes(dao: TicketDAO, autor: String, api: SpringTicketApi): Boolean {
        for (t in dao.listarPendientes()) {
            try {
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

                    val respuesta = api.crearTicket(t.aPayload(evento, quien))

                    if (respuesta.actualizadoEn > t.actualizadoEn) {
                        dao.actualizar(respuesta.aTicketLocal().copy(id = t.id))
                    } else {
                        dao.marcarSincronizado(t.codigo, t.actualizadoEn)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Log.e("SYNC", "Sin conexión: ${e.javaClass.simpleName}: ${e.message}")
                return false
            } catch (e: Exception) {
                if (e is HttpException) {
                    Log.e("SYNC", "Servidor rechazó ${t.codigo}: HTTP ${e.code()} ${e.response()?.errorBody()?.string()}")
                } else {
                    Log.e("SYNC", "Error enviando ${t.codigo}", e)
                }
            }
        }
        return true
    }

    private suspend fun descargar(dao: TicketDAO, rol: String, correo: String, api: SpringTicketApi) {
        val remotos = when (rol) {
            "ADMINISTRADOR" -> api.listarTickets()
            "RESPONSABLE" ->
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
            if (local.sincronizado && local.codigo !in codigosRemotos && local.enAlcance(rol, correo)) {
                dao.eliminarPorCodigo(local.codigo)
            }
        }
    }

    private fun Ticket.enAlcance(rol: String, correo: String): Boolean = when (rol) {
        "ADMINISTRADOR" -> true
        "RESPONSABLE" -> asignadoA.equals(correo, ignoreCase = true) ||
                solicitanteCorreo.equals(correo, ignoreCase = true)
        else -> solicitanteCorreo.equals(correo, ignoreCase = true)
    }
}