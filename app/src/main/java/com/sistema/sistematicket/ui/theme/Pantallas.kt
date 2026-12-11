package com.sistema.sistematicket.ui.theme

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sistema.sistematicket.R
import com.sistema.sistematicket.data.CuentasRepository
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Usuario
import com.sistema.sistematicket.network.ClienteRed
import com.sistema.sistematicket.network.describirClima
import com.sistema.sistematicket.utils.AccesoNube
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

// Muestra ícono, mensaje de error e ícono de error
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    esClave: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            if (error != null) {
                Icon(
                    Icons.Filled.Error,
                    contentDescription = "Error",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        singleLine = true,
        visualTransformation = if (esClave) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (esClave) KeyboardType.Password else teclado),
        modifier = Modifier.fillMaxWidth()
    )
}

// Login
@Composable
fun LoginScreen(
    cuentas: CuentasRepository,
    onLoginExitoso: (Usuario) -> Unit,
    onIrRegistro: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val contextoParaToast = LocalContext.current

    var correo by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf("") }
    var recuperar by remember { mutableStateOf(false) }
    var entrando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Logo del colegio
        Image(
            painter = painterResource(id = R.drawable.img),
            contentDescription = "Logo",
            modifier = Modifier.size(120.dp)
        )
        Text("Marcela Paz Ticket", style = MaterialTheme.typography.headlineMedium)
        Text("Inicia sesión para continuar")
        Spacer(Modifier.height(16.dp))

        CampoTexto(
            valor = correo,
            onCambio = { correo = it; errorCorreo = Validators.correo(it); mensaje = "" },
            etiqueta = "Correo",
            icono = Icons.Filled.Email,
            error = errorCorreo,
            teclado = KeyboardType.Email
        )
        CampoTexto(
            valor = clave,
            onCambio = { clave = it; errorClave = Validators.requerido(it, "La contraseña"); mensaje = "" },
            etiqueta = "Contraseña",
            icono = Icons.Filled.Lock,
            error = errorClave,
            esClave = true
        )

        if (mensaje.isNotEmpty()) {
            Text(mensaje, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                errorCorreo = Validators.correo(correo)
                errorClave = Validators.requerido(clave, "La contraseña")

                if (errorCorreo == null && errorClave == null) {
                    // Corrutina para no bloquear la interfaz.
                    scope.launch {
                        entrando = true
                        try {
                            val usuario = cuentas.iniciarSesion(correo, clave)
                            if (usuario != null) onLoginExitoso(usuario)
                            else mensaje = "Correo o contraseña incorrectos"
                        } catch (_: SocketTimeoutException) {
                            mensaje = "El servidor está tardando. Vuelve a intentar en unos segundos."
                        } catch (_: IOException) {
                            mensaje = "No se pudo conectar. Intenta de nuevo con Internet."
                        } catch (_: HttpException) {
                            mensaje = "No se pudo iniciar sesión. Intenta de nuevo."
                        } finally {
                            entrando = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = !entrando
        ) {
            Text(if (entrando) "Comprobando…" else "Iniciar sesión")
        }
        if (entrando && cuentas.requiereInvitacion) {
            Text("La primera conexión puede tardar mientras se inicia el servidor.")
        }
        TextButton(onClick = { recuperar = true }) { Text("Recuperar contraseña") }
        TextButton(onClick = onIrRegistro) {
            Text("¿No tienes cuenta? Regístrate")
        }
    }
    if (recuperar) RecuperarCuentaDialog(cuentas, correo) {
        recuperar = false
        if (it) Toast.makeText(contextoParaToast, "Contraseña actualizada", Toast.LENGTH_SHORT).show()
    }
}

// Registro
@Composable
fun RegistroScreen(cuentas: CuentasRepository, onVolver: () -> Unit) {
    val scope = rememberCoroutineScope()
    val contexto = LocalContext.current

    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var invitacion by remember { mutableStateOf(cuentas.invitacionGuardada) }
    var administrador by rememberSaveable { mutableStateOf(false) }
    var registrando by remember { mutableStateOf(false) }

    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorCorreo by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorConfirmar by remember { mutableStateOf<String?>(null) }
    var errorInvitacion by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        CampoTexto(
            valor = nombre,
            onCambio = { nombre = it; errorNombre = Validators.nombre(it) },
            etiqueta = "Nombre completo",
            icono = Icons.Filled.Person,
            error = errorNombre
        )
        CampoTexto(
            valor = correo,
            onCambio = { correo = it; errorCorreo = Validators.correo(it); mensaje = "" },
            etiqueta = "Correo",
            icono = Icons.Filled.Email,
            error = errorCorreo,
            teclado = KeyboardType.Email
        )
        CampoTexto(
            valor = clave,
            onCambio = {
                clave = it
                errorClave = Validators.clave(it)
                if (confirmar.isNotEmpty()) errorConfirmar = Validators.confirmar(it, confirmar)
            },
            etiqueta = "Contraseña",
            icono = Icons.Filled.Lock,
            error = errorClave,
            esClave = true
        )
        CampoTexto(
            valor = confirmar,
            onCambio = { confirmar = it; errorConfirmar = Validators.confirmar(clave, it) },
            etiqueta = "Confirmar contraseña",
            icono = Icons.Filled.Lock,
            error = errorConfirmar,
            esClave = true
        )
        if (cuentas.requiereInvitacion) {
            CampoTexto(invitacion, { invitacion = it; errorInvitacion = null }, "Clave del equipo",
                Icons.Filled.Lock, errorInvitacion, esClave = true)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = administrador, onCheckedChange = { administrador = it })
            Text("Configurar la primera cuenta administradora")
        }

        if (mensaje.isNotEmpty()) {
            Text(mensaje, color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = {
                errorNombre = Validators.nombre(nombre)
                errorCorreo = Validators.correo(correo)
                errorClave = Validators.clave(clave)
                errorConfirmar = Validators.confirmar(clave, confirmar)
                errorInvitacion = if (cuentas.requiereInvitacion &&
                    (invitacion.isBlank() || !AccesoNube.valido(invitacion))) "Ingresa la clave del equipo" else null

                val hayErrores = errorNombre != null || errorCorreo != null ||
                        errorClave != null || errorConfirmar != null || errorInvitacion != null

                if (!hayErrores) {
                    registrando = true
                    scope.launch {
                        try {
                            if (!cuentas.registrar(nombre, correo, clave, invitacion, administrador)) {
                                mensaje = "Ese correo ya está registrado"
                            } else {
                                Toast.makeText(contexto, "Cuenta creada. Inicia sesión", Toast.LENGTH_SHORT).show()
                                onVolver()
                            }
                        } catch (_: SocketTimeoutException) {
                            mensaje = "El servidor está tardando. Vuelve a intentar en unos segundos."
                        } catch (_: IOException) {
                            mensaje = "No se pudo conectar. Intenta de nuevo con Internet."
                        } catch (e: HttpException) {
                            if (e.code() == 403) errorInvitacion = "La clave del equipo es incorrecta"
                            else mensaje = "No se pudo completar el registro. Revisa tus datos e inténtalo otra vez."
                        } finally {
                            registrando = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = !registrando
        ) {
            Text(if (registrando) "Guardando…" else "Registrarme")
        }
        if (registrando && cuentas.requiereInvitacion) {
            Text("La primera conexión puede tardar mientras se inicia el servidor.")
        }
        TextButton(onClick = onVolver) {
            Text("¿Ya tienes cuenta? Inicia sesión")
        }
    }
}

// Inicio
@Composable
fun HomeScreen(nombre: String, onDocumentos: () -> Unit, onPerfil: () -> Unit) {
    var estadoClima by remember { mutableStateOf("Cargando clima...") }

    LaunchedEffect(Unit) {
        try {
            val res = ClienteRed.openMeteoApi.obtenerClimaActual()
            val actual = res.current
            estadoClima = if (actual != null) {
                "${actual.temperature_2m}°C · ${describirClima(actual.weather_code)}"
            } else {
                "Clima no disponible"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: java.io.IOException) {
            estadoClima = "Clima no disponible sin conexión"
        } catch (_: retrofit2.HttpException) {
            estadoClima = "Open-Meteo no está disponible"
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Hola, $nombre", style = MaterialTheme.typography.headlineSmall)
        Text("¿Qué quieres hacer hoy?")

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Clima actual (Open-Meteo)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = estadoClima,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        TarjetaAcceso(
            titulo = "Mis documentos",
            detalle = "Carga, visualiza y elimina archivos",
            icono = Icons.Filled.Description,
            onClick = onDocumentos
        )
        TarjetaAcceso(
            titulo = "Mi perfil",
            detalle = "Edita tus datos y revisa la configuración",
            icono = Icons.Filled.Person,
            onClick = onPerfil
        )
    }
}

@Composable
fun TarjetaAcceso(titulo: String, detalle: String, icono: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(40.dp))
            Column {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle)
            }
        }
    }
}

// Perfil
@Composable
fun PerfilScreen(
    usuario: Usuario?,
    cuentas: CuentasRepository,
    onNombreCambiado: (String) -> Unit,
    onCuentaVinculada: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(
            Icons.Filled.AccountCircle,
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(usuario?.nombre ?: "", style = MaterialTheme.typography.headlineSmall)
        Text(usuario?.correo ?: "")
        if (usuario != null) {
            Text(RolUsuario.leer(usuario.rol).etiqueta)
            OpcionesPerfil(usuario, cuentas, onNombreCambiado, onCuentaVinculada)
        }
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onCerrarSesion,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Cerrar sesión")
        }
    }
}
