package com.sistema.sistematicket

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.CuentasRepository
import com.sistema.sistematicket.network.CuentasNube
import com.sistema.sistematicket.ui.theme.LoginScreen
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.abrir
import com.sistema.sistematicket.utils.Sesion
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        val base = AppDatabase.obtener(this)
        val cuentas = CuentasRepository(base, CuentasNube(this))

        setContent {
            MarcelaPazTicketTheme {
                var preparando by remember { mutableStateOf(true) }
                var error by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    try {
                        val id = Sesion.obtener(this@MainActivity)
                        if (id != -1 && base.usuarioDao().buscarPorId(id) != null) {
                            startActivity(Intent(this@MainActivity, HomeActivity::class.java))
                            finish()
                        } else {
                            Sesion.cerrar(this@MainActivity)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: android.database.sqlite.SQLiteException) {
                        error = true
                    } catch (e: IllegalStateException) {
                        error = true
                    } finally {
                        preparando = false
                    }
                }
                Scaffold { padding ->
                    Box(Modifier.padding(padding)) {
                        when {
                            preparando -> Text("Preparando MPAZ Ticket…")
                            error -> Text("No se pudieron abrir los datos locales. Cierra la app y vuelve a intentarlo.")
                            else -> LoginScreen(
                            cuentas = cuentas,
                            onLoginExitoso = { usuario ->
                                // Guarda la sesión y abre el inicio
                                Sesion.guardar(this@MainActivity, usuario.id)
                                abrir(this@MainActivity, HomeActivity::class.java)
                                finish()
                            },
                            onIrRegistro = {
                                abrir(this@MainActivity, RegistroActivity::class.java)
                            }
                            )
                        }
                    }
                }
            }
        }
    }
}
