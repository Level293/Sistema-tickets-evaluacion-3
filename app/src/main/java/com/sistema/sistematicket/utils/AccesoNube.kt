package com.sistema.sistematicket.utils

import android.content.Context

object AccesoNube {
    private fun preferencias(contexto: Context) =
        contexto.getSharedPreferences("nube_mpaz", Context.MODE_PRIVATE)

    fun obtener(contexto: Context): String =
        preferencias(contexto).getString("acceso", "").orEmpty()

    fun guardar(contexto: Context, valor: String) {
        preferencias(contexto).edit()
            .putString("acceso", valor.trim()).apply()
    }

    fun token(contexto: Context, correo: String): String? {
        val datos = preferencias(contexto)
        return if (datos.getString("correoActivo", null) == correo) datos.getString("token", null) else null
    }

    fun guardarToken(contexto: Context, correo: String, token: String) {
        preferencias(contexto).edit().putString("correoActivo", correo).putString("token", token)
            .putBoolean("cuenta:$correo", true).apply()
    }

    fun quitarToken(contexto: Context) {
        preferencias(contexto).edit().remove("correoActivo").remove("token").apply()
    }

    fun vinculada(contexto: Context, correo: String): Boolean =
        preferencias(contexto).getBoolean("cuenta:$correo", false)

    fun marcarVinculada(contexto: Context, correo: String) {
        preferencias(contexto).edit().putBoolean("cuenta:$correo", true).apply()
    }

    fun valido(valor: String): Boolean = valor.trim().let { clave ->
        clave.isEmpty() || (clave.length in 24..160 && clave.all { it.code in 33..126 })
    }
}
