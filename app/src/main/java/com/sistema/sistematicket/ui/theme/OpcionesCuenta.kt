package com.sistema.sistematicket.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sistema.sistematicket.data.CuentasRepository
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.utils.AccesoNube
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
fun RecuperarCuentaDialog(cuentas: CuentasRepository, correoInicial: String, onCerrar: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    var correo by remember { mutableStateOf(correoInicial) }
    var codigo by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var enviado by remember { mutableStateOf(false) }
    var errorCodigo by remember { mutableStateOf<String?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    val errorCorreo = if (enviado) Validators.correo(correo) else null
    val errorClave = if (enviado) Validators.clave(nueva) else null
    val errorConfirmar = if (enviado) Validators.confirmar(nueva, confirmar) else null

    AlertDialog(
        onDismissRequest = { if (!ocupado) onCerrar(false) },
        title = { Text("Recuperar contraseña") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Usa el código de un solo uso que guardaste desde tu perfil.")
                CampoTexto(correo, { correo = it }, "Correo", Icons.Filled.Email, errorCorreo, teclado = KeyboardType.Email)
                CampoTexto(codigo, { codigo = it; errorCodigo = null }, "Código de recuperación", Icons.Filled.Lock, errorCodigo, esClave = true)
                CampoTexto(nueva, { nueva = it }, "Nueva contraseña", Icons.Filled.Lock, errorClave, esClave = true)
                CampoTexto(confirmar, { confirmar = it }, "Confirmar contraseña", Icons.Filled.Lock, errorConfirmar, esClave = true)
            }
        },
        confirmButton = {
            TextButton(enabled = !ocupado, onClick = {
                enviado = true
                if (codigo.trim().length != 22) errorCodigo = "Ingresa el código completo"
                if (Validators.correo(correo) == null && Validators.clave(nueva) == null &&
                    Validators.confirmar(nueva, confirmar) == null && codigo.trim().length == 22
                ) {
                    ocupado = true
                    scope.launch {
                        try {
                            if (cuentas.recuperar(correo, codigo.trim(), nueva)) onCerrar(true)
                            else errorCodigo = "El correo o el código no coinciden"
                        } catch (_: IOException) {
                            errorCodigo = "Se necesita conexión para recuperar la cuenta"
                        } catch (_: HttpException) {
                            errorCodigo = "No fue posible recuperar la cuenta"
                        } finally {
                            ocupado = false
                        }
                    }
                }
            }) { Text("Restablecer") }
        },
        dismissButton = { TextButton(enabled = !ocupado, onClick = { onCerrar(false) }) { Text("Cancelar") } }
    )
}

private enum class OpcionPerfil { NOMBRE, CODIGO, ROLES, NUBE, VINCULAR }

@Composable
fun OpcionesPerfil(usuario: Usuario, cuentas: CuentasRepository, onNombreCambiado: (String) -> Unit,
                  onCuentaVinculada: () -> Unit) {
    var opcion by remember { mutableStateOf<OpcionPerfil?>(null) }
    OutlinedButton(onClick = { opcion = OpcionPerfil.NOMBRE }, modifier = Modifier.fillMaxWidth()) { Text("Editar nombre") }
    OutlinedButton(onClick = { opcion = OpcionPerfil.CODIGO }, modifier = Modifier.fillMaxWidth()) { Text("Código de recuperación") }
    if (!cuentas.vinculada(usuario)) {
        OutlinedButton(onClick = { opcion = OpcionPerfil.VINCULAR }, modifier = Modifier.fillMaxWidth()) {
            Text("Guardar cuenta en Neon")
        }
    }
    if (RolUsuario.leer(usuario.rol) == RolUsuario.ADMINISTRADOR) {
        OutlinedButton(onClick = { opcion = OpcionPerfil.ROLES }, modifier = Modifier.fillMaxWidth()) { Text("Roles del equipo") }
        if (!cuentas.vinculada(usuario)) {
            OutlinedButton(onClick = { opcion = OpcionPerfil.NUBE }, modifier = Modifier.fillMaxWidth()) { Text("Conexión a Render") }
        }
    }
    val seleccion = opcion ?: return
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var valor by remember(seleccion) {
        mutableStateOf(
            when (seleccion) {
                OpcionPerfil.NOMBRE -> usuario.nombre
                OpcionPerfil.NUBE -> AccesoNube.obtener(contexto)
                else -> ""
            }
        )
    }
    var rol by remember(seleccion) { mutableStateOf(RolUsuario.SOLICITANTE) }
    var codigo by remember(seleccion) { mutableStateOf<String?>(null) }
    var error by remember(seleccion) { mutableStateOf<String?>(null) }
    var ocupado by remember(seleccion) { mutableStateOf(false) }
    var invitacion by remember(seleccion) { mutableStateOf(cuentas.invitacionGuardada) }
    var errorInvitacion by remember(seleccion) { mutableStateOf<String?>(null) }
    val titulo = when (seleccion) {
        OpcionPerfil.NOMBRE -> "Editar nombre"
        OpcionPerfil.CODIGO -> "Código de recuperación"
        OpcionPerfil.ROLES -> "Cambiar rol"
        OpcionPerfil.NUBE -> "Conexión a Render"
        OpcionPerfil.VINCULAR -> "Guardar cuenta en Neon"
    }
    AlertDialog(
        onDismissRequest = { if (!ocupado) opcion = null },
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (seleccion) {
                    OpcionPerfil.NOMBRE -> CampoTexto(valor, { valor = it; error = null }, "Nombre completo", Icons.Filled.Person, error)
                    OpcionPerfil.CODIGO -> {
                        if (codigo == null) {
                            Text("Confirma tu contraseña para generar un código de un solo uso.")
                            CampoTexto(valor, { valor = it; error = null }, "Contraseña actual", Icons.Filled.Lock, error, esClave = true)
                        } else {
                            Text("Copia y guarda este código en privado.")
                            SelectionContainer { Text(codigo.orEmpty(), style = MaterialTheme.typography.titleMedium) }
                        }
                    }
                    OpcionPerfil.ROLES -> {
                        CampoTexto(valor, { valor = it; error = null }, "Correo de la cuenta", Icons.Filled.Email, error, teclado = KeyboardType.Email)
                        RolUsuario.entries.forEach { candidato ->
                            FilterChip(selected = rol == candidato, onClick = { rol = candidato }, label = { Text(candidato.etiqueta) })
                        }
                    }
                    OpcionPerfil.NUBE -> {
                        Text("Usa la clave de conexión del equipo para sincronizar los tickets de este dispositivo.")
                        CampoTexto(valor, { valor = it; error = null }, "Clave de conexión", Icons.Filled.Lock, error, esClave = true)
                    }
                    OpcionPerfil.VINCULAR -> {
                        Text("Podrás entrar con el mismo correo y contraseña después de reinstalar la app.")
                        CampoTexto(valor, { valor = it; error = null }, "Contraseña actual", Icons.Filled.Lock, error, esClave = true)
                        if (cuentas.requiereInvitacion) {
                            CampoTexto(invitacion, { invitacion = it; errorInvitacion = null }, "Clave del equipo",
                                Icons.Filled.Lock, errorInvitacion, esClave = true)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !ocupado, onClick = {
                if (codigo != null) {
                    opcion = null
                } else {
                    ocupado = true
                    scope.launch {
                        try {
                            when (seleccion) {
                                OpcionPerfil.NOMBRE -> {
                                    error = Validators.nombre(valor)
                                    if (error == null) {
                                        cuentas.cambiarNombre(usuario.id, valor)
                                        onNombreCambiado(valor.trim())
                                        opcion = null
                                    }
                                }
                                OpcionPerfil.CODIGO -> {
                                    codigo = cuentas.generarCodigo(usuario.id, valor)
                                    if (codigo == null) error = "Contraseña incorrecta"
                                }
                                OpcionPerfil.ROLES -> {
                                    error = Validators.correo(valor)
                                    if (error == null) {
                                        if (cuentas.cambiarRol(usuario.id, valor, rol)) opcion = null
                                        else error = "Revisa el correo y los permisos de la cuenta"
                                    }
                                }
                                OpcionPerfil.NUBE -> {
                                    if (AccesoNube.valido(valor)) {
                                        AccesoNube.guardar(contexto, valor)
                                        opcion = null
                                    } else error = "Usa entre 24 y 160 caracteres sin espacios"
                                }
                                OpcionPerfil.VINCULAR -> {
                                    if (invitacion.isBlank() && cuentas.requiereInvitacion) {
                                        errorInvitacion = "Ingresa la clave del equipo"
                                    } else if (cuentas.vincular(usuario, valor, invitacion)) {
                                        onCuentaVinculada()
                                        opcion = null
                                    } else {
                                        error = "La contraseña no coincide con la cuenta"
                                    }
                                }
                            }
                        } catch (e: IOException) {
                            error = e.message?.takeIf { it.startsWith("Vuelve a iniciar") }
                                ?: "No se pudo conectar. Intenta de nuevo con Internet."
                        } catch (e: HttpException) {
                            if (seleccion == OpcionPerfil.VINCULAR && e.code() == 403) {
                                errorInvitacion = "La clave del equipo es incorrecta"
                            } else {
                                error = if (e.code() == 401) "Vuelve a iniciar sesión" else "No se pudo guardar el cambio"
                            }
                        } finally {
                            ocupado = false
                        }
                    }
                }
            }) { Text(if (codigo != null) "Listo" else if (seleccion == OpcionPerfil.CODIGO) "Generar" else "Guardar") }
        },
        dismissButton = { if (codigo == null) TextButton(enabled = !ocupado, onClick = { opcion = null }) { Text("Cancelar") } }
    )
}
