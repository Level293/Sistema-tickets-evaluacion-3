package com.sistema.sistematicket.data

import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.SpringTicketApi
import java.util.UUID

class TicketRepository(
    private val dao: TicketDAO,
    private val api: SpringTicketApi,
    private val usuario: Usuario
) {
    val rol = RolUsuario.leer(usuario.rol)

    fun puedeEditar(ticket: Ticket) = rol.puedeEditar(ticket, usuario.correo)

    suspend fun listar(): List<Ticket> = when {
        rol.veTodos -> dao.listarTodos()
        rol == RolUsuario.RESPONSABLE -> dao.listarParaResponsable(usuario.correo)
        else -> dao.listarPorSolicitante(usuario.correo)
    }

    suspend fun crear(
        titulo: String, descripcion: String, categoria: String, ubicacion: String, prioridad: String, foto: String?
    ): String {
        val codigo = "MP-" + UUID.randomUUID().toString().take(12).replace("-", "").uppercase()
        val ahora = System.currentTimeMillis()
        dao.insertar(Ticket(
            codigo = codigo, solicitanteCorreo = usuario.correo, solicitanteNombre = usuario.nombre,
            titulo = titulo.trim(), descripcion = descripcion.trim(), categoria = categoria,
            ubicacion = ubicacion.trim(), prioridad = prioridad, creadoEn = ahora, actualizadoEn = ahora, fotoBase64 = foto
        ))
        return codigo
    }

    suspend fun actualizar(ticket: Ticket, estado: String, prioridad: String, asignado: String?, comentario: String) {
        if (!puedeEditar(ticket)) return
        if (rol == RolUsuario.RESPONSABLE && !estado.equals(ticket.estado, ignoreCase = true) &&
            estado !in listOf("En proceso", "Solucionado")
        ) return
        dao.actualizar(ticket.copy(
            estado = estado,
            prioridad = if (rol.asigna) prioridad else ticket.prioridad,
            asignadoA = if (rol.asigna) asignado else ticket.asignadoA,
            comentario = comentario, actualizadoEn = maxOf(System.currentTimeMillis(), ticket.actualizadoEn + 1),
            sincronizado = false
        ))
    }

    suspend fun eliminar(ticket: Ticket) {
        if (rol.elimina) dao.marcarEliminado(ticket.codigo, System.currentTimeMillis())
    }

    suspend fun sincronizar(): ResultadoSync =
        SincronizadorTickets.sincronizar(dao, rol.name, usuario.correo, usuario.nombre, api)

    suspend fun historial(ticket: Ticket) = api.historial(ticket.codigo)
}
