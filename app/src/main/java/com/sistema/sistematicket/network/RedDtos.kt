package com.sistema.sistematicket.network

data class TicketEventDto(
    val id: Long? = null,
    val estado: String,
    val descripcion: String,
    val autor: String,
    val fecha: Long
)

data class TicketPayloadDto(
    val codigo: String,
    val solicitanteCorreo: String,
    val solicitanteNombre: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val fotoBase64: String? = null,
    val prioridad: String,
    val estado: String,
    val asignadoA: String? = null,
    // Nullable porque el servidor puede enviarlo como null (Gson no respeta los tipos no nulos de Kotlin)
    val comentario: String? = "",
    val creadoEn: Long,
    val actualizadoEn: Long,
    val historial: List<TicketEventDto> = emptyList(),
    val evidenciaBase64: String? = null
)
