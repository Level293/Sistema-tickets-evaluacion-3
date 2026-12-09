package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.CuentasRepository
import com.sistema.sistematicket.network.CuentasNube
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.RegistroScreen

class RegistroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val cuentas = CuentasRepository(AppDatabase.obtener(this), CuentasNube(this))

        setContent {
            MarcelaPazTicketTheme {
                Scaffold { padding ->
                    Box(Modifier.padding(padding)) {
                        RegistroScreen(cuentas = cuentas, onVolver = { finish() })
                    }
                }
            }
        }
    }
}
