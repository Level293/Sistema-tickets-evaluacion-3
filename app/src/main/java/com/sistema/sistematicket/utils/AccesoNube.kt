package com.sistema.sistematicket.utils

import android.content.Context

object AccesoNube {
    fun obtener(contexto: Context): String =
        contexto.getSharedPreferences("nube_mpaz", Context.MODE_PRIVATE).getString("acceso", "").orEmpty()

    fun guardar(contexto: Context, valor: String) {
        contexto.getSharedPreferences("nube_mpaz", Context.MODE_PRIVATE).edit()
            .putString("acceso", valor.trim()).apply()
    }

    fun valido(valor: String): Boolean = valor.trim().let { clave ->
        clave.isEmpty() || (clave.length in 24..160 && clave.all { it.code in 33..126 })
    }
}
