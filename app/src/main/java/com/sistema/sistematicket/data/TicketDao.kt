package com.sistema.sistematicket.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.sistema.sistematicket.model.Ticket

@Dao
interface TicketDAO {
    @Insert
    suspend fun insertar(ticket: Ticket): Long

    @Update
    suspend fun actualizar(ticket: Ticket)

    // ---- Listas para la pantalla ----

    @Query("SELECT * FROM tickets WHERE eliminado = 0 ORDER BY creadoEn DESC")
    suspend fun listarTodos(): List<Ticket>

    @Query(
        "SELECT * FROM tickets WHERE eliminado = 0 " +
                "AND lower(solicitanteCorreo) = lower(:correo) ORDER BY creadoEn DESC"
    )
    suspend fun listarPorSolicitante(correo: String): List<Ticket>

    // El responsable ve los tickets que tiene asignados y los que él mismo creó
    @Query(
        "SELECT * FROM tickets WHERE eliminado = 0 AND " +
                "(lower(asignadoA) = lower(:correo) OR lower(solicitanteCorreo) = lower(:correo)) " +
                "ORDER BY creadoEn DESC"
    )
    suspend fun listarParaResponsable(correo: String): List<Ticket>

    // ---- Consultas para la sincronización ----

    @Query("SELECT * FROM tickets ORDER BY creadoEn DESC")
    suspend fun listarTodosConEliminados(): List<Ticket>

    @Query("SELECT * FROM tickets WHERE sincronizado = 0 ORDER BY actualizadoEn ASC")
    suspend fun listarPendientes(): List<Ticket>

    @Query("SELECT * FROM tickets WHERE codigo = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): Ticket?

    // Solo marca como sincronizado si el ticket no cambió mientras se enviaba
    @Query("UPDATE tickets SET sincronizado = 1 WHERE codigo = :codigo AND actualizadoEn = :actualizadoEn")
    suspend fun marcarSincronizado(codigo: String, actualizadoEn: Long)

    @Query("UPDATE tickets SET eliminado = 1, sincronizado = 0, actualizadoEn = :ahora WHERE codigo = :codigo")
    suspend fun marcarEliminado(codigo: String, ahora: Long)

    @Query("DELETE FROM tickets WHERE codigo = :codigo")
    suspend fun eliminarPorCodigo(codigo: String)
}