package com.sistema.sistematicket.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tickets",
    indices = [Index(value = ["codigo"], unique = true)]
)
data class Ticket(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val codigo: String,
    val solicitanteCorreo: String,
    val solicitanteNombre: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val prioridad: String = "Media",
    val estado: String = "Pendiente",
    val asignadoA: String? = null,
    val comentario: String = "",
    val creadoEn: Long = System.currentTimeMillis(),
    val actualizadoEn: Long = System.currentTimeMillis(),
    val sincronizado: Boolean = false,
    val eliminado: Boolean = false,
    val fotoBase64: String? = null,
    val evidenciaBase64: String? = null
)
