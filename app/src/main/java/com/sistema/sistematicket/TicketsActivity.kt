package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.TicketRepository
import com.sistema.sistematicket.network.ClienteRed
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.PantallaBase
import com.sistema.sistematicket.ui.theme.TicketsScreen
import com.sistema.sistematicket.ui.theme.cerrarSesion
import com.sistema.sistematicket.utils.Sesion
import com.sistema.sistematicket.utils.AccesoNube
import com.sistema.sistematicket.viewmodel.TicketsViewModel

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
        val contexto = applicationContext

        setContent {
            MarcelaPazTicketTheme {
                var bandeja by remember { mutableStateOf<TicketsViewModel?>(null) }

                LaunchedEffect(Unit) {
                    val usuario = db.usuarioDao().buscarPorId(Sesion.obtener(this@TicketsActivity))
                    if (usuario == null) {
                        cerrarSesion(this@TicketsActivity)
                    } else {
                        val api = ClienteRed.crearClienteTickets(
                            claveActual = { AccesoNube.obtener(contexto) },
                            tokenActual = { AccesoNube.token(contexto, usuario.correo) }
                        )
                        val repositorio = TicketRepository(db.ticketDao(), api, usuario)
                        bandeja = ViewModelProvider(this@TicketsActivity, TicketsViewModel.factory(repositorio))[TicketsViewModel::class.java]
                    }
                }

                PantallaBase(
                    titulo = "Tickets MPAZ",
                    actual = TicketsActivity::class.java
                ) { padding ->
                    bandeja?.let {
                        TicketsScreen(
                            modelo = it,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }
}
