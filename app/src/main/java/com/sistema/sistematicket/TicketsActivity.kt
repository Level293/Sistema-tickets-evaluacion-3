package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.PantallaBase
import com.sistema.sistematicket.ui.theme.TicketsScreen
import com.sistema.sistematicket.ui.theme.cerrarSesion
import com.sistema.sistematicket.utils.Sesion

class TicketsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Sesion.obtener(this) == -1) {
            cerrarSesion(this)
            finish()
            return
        }

        enableEdgeToEdge()
        val db = AppDatabase.obtener(this)

        setContent {
            MarcelaPazTicketTheme {
                var usuario by remember { mutableStateOf<Usuario?>(null) }

                LaunchedEffect(Unit) {
                    usuario = db.usuarioDao().buscarPorId(Sesion.obtener(this@TicketsActivity))
                }

                PantallaBase(
                    titulo = "Tickets MPAZ",
                    actual = TicketsActivity::class.java
                ) { padding ->
                    val u = usuario
                    if (u != null) {
                        TicketsScreen(
                            dao = db.ticketDao(),
                            usuarioCorreo = u.correo,
                            usuarioNombre = u.nombre,
                            rolUsuario = u.rol,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }
}