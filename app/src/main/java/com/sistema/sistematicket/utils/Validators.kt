package com.sistema.sistematicket.utils

object Validators {

    private val patronCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun requerido(texto: String, campo: String): String? {
        if (texto.isBlank()) return "$campo es obligatorio"
        return null
    }

    fun nombre(texto: String): String? {
        if (texto.isBlank()) return "El nombre es obligatorio"
        if (texto.trim().length < 3) return "Mínimo 3 caracteres"
        return null
    }

    fun correo(texto: String): String? {
        if (texto.isBlank()) return "El correo es obligatorio"
        if (!patronCorreo.matches(texto.trim())) return "Correo no válido"
        return null
    }

    fun clave(texto: String): String? {
        if (texto.length < 8) return "Mínimo 8 caracteres"
        if (!texto.any { it.isDigit() }) return "Debe incluir un número"
        if (!texto.any { it.isUpperCase() }) return "Debe incluir una mayúscula"
        return null
    }

    fun confirmar(clave: String, confirmacion: String): String? {
        if (confirmacion.isBlank()) return "Confirma tu contraseña"
        if (clave != confirmacion) return "Las contraseñas no coinciden"
        return null
    }

    fun tituloTicket(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return "El título es obligatorio"
        if (limpio.length < 4) return "Mínimo 4 caracteres"
        if (limpio.length > 120) return "Máximo 120 caracteres"
        return null
    }

    fun descripcionTicket(texto: String): String? {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return "La descripción es obligatoria"
        if (limpio.length < 10) return "Mínimo 10 caracteres"
        if (limpio.length > 3000) return "Máximo 3000 caracteres"
        return null
    }

    fun ubicacionTicket(texto: String): String? {
        if (texto.isBlank()) return "La ubicación es obligatoria"
        if (texto.trim().length > 120) return "Máximo 120 caracteres"
        return null
    }
}
