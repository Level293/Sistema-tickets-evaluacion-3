package com.sistema.sistematicket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.sistema.sistematicket.data.AppDatabase
import com.sistema.sistematicket.data.CuentasRepository
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.CuentasNube
import com.sistema.sistematicket.ui.theme.MarcelaPazTicketTheme
import com.sistema.sistematicket.ui.theme.PantallaBase
import com.sistema.sistematicket.ui.theme.PerfilScreen
import com.sistema.sistematicket.ui.theme.cerrarSesion
import com.sistema.sistematicket.utils.Sesion
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import java.io.IOException

class PerfilActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val base = AppDatabase.obtener(this)
        val dao = base.usuarioDao()
        val cuentas = CuentasRepository(base, CuentasNube(this))

        setContent {
            MarcelaPazTicketTheme {
                var usuario by remember { mutableStateOf<Usuario?>(null) }

                LaunchedEffect(Unit) {
                    usuario = dao.buscarPorId(Sesion.obtener(this@PerfilActivity))
                }

                PantallaBase("Perfil", PerfilActivity::class.java) { padding ->
                    Box(Modifier.padding(padding)) {
                        PerfilScreen(
                            usuario = usuario,
                            cuentas = cuentas,
                            onNombreCambiado = { nombre -> usuario = usuario?.copy(nombre = nombre) },
                            onCuentaVinculada = {
                                lifecycleScope.launch { usuario = dao.buscarPorId(Sesion.obtener(this@PerfilActivity)) }
                            },
                            onCerrarSesion = {
                                lifecycleScope.launch {
                                    try {
                                        withTimeoutOrNull(2_000) { usuario?.let { cuentas.cerrarSesionRemota(it) } }
                                    } catch (_: IOException) {
                                        // Después de una desconexión se limpia la sesión local.
                                    } catch (_: HttpException) {
                                        // El servidor puede haber cerrado ya la sesión.
                                    }
                                    cerrarSesion(this@PerfilActivity)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
