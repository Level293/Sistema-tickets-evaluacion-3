package com.sistema.sistematicket.model

enum class RolUsuario(val etiqueta: String) {
    SOLICITANTE("Solicitante"),
    RESPONSABLE("Responsable"),
    COORDINADOR("Coordinador TI"),
    ADMINISTRADOR("Administrador");

    val veTodos: Boolean get() = this == COORDINADOR || this == ADMINISTRADOR
    val asigna: Boolean get() = veTodos
    val elimina: Boolean get() = this == ADMINISTRADOR

    fun puedeEditar(ticket: Ticket, correo: String): Boolean =
        veTodos || (this == RESPONSABLE && ticket.asignadoA.equals(correo, ignoreCase = true))

    fun puedeVer(ticket: Ticket, correo: String): Boolean =
        puedeEditar(ticket, correo) || ticket.solicitanteCorreo.equals(correo, ignoreCase = true)

    companion object {
        fun leer(valor: String): RolUsuario = when (valor.uppercase()) {
            "ADMIN_TI", "ADMINISTRADOR" -> ADMINISTRADOR
            "MANTENCION", "RESPONSABLE" -> RESPONSABLE
            "COORDINADOR" -> COORDINADOR
            else -> SOLICITANTE
        }
    }
}
