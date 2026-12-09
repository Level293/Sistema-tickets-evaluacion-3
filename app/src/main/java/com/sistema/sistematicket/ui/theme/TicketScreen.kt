package com.sistema.sistematicket.ui.theme

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sistema.sistematicket.model.RolUsuario
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.utils.TicketPhotoUtils
import com.sistema.sistematicket.utils.Validators
import com.sistema.sistematicket.viewmodel.TicketsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.DateFormat
import java.util.Date

private val categorias = listOf("Infraestructura", "Tecnología", "Mobiliario", "Otra")
private val prioridades = listOf("Baja", "Media", "Alta", "Urgente")
private val estados = listOf("Pendiente", "Revisado", "Asignado", "En proceso", "Solucionado", "Cerrado", "Cancelado")
private val ubicaciones = listOf("Sala de clases", "Biblioteca", "Laboratorio", "Sala sensorial",
    "CIEMP", "Patio", "Baños", "Oficina / Administración", "Huerto")

@Composable
fun TicketsScreen(modelo: TicketsViewModel, modifier: Modifier = Modifier) {
    val ui by modelo.ui.collectAsState()
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    var creando by rememberSaveable { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Ticket?>(null) }
    var eliminando by remember { mutableStateOf<Ticket?>(null) }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(modelo) { modelo.recargar() }
    DisposableEffect(modelo) {
        val conexion = contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch { modelo.recargar() }
            }
        }
        val registrado = try {
            conexion?.registerDefaultNetworkCallback(callback)
            conexion != null
        } catch (_: SecurityException) {
            false
        }
        onDispose {
            if (registrado) conexion?.unregisterNetworkCallback(callback)
        }
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Solicitudes de mantención", style = MaterialTheme.typography.titleLarge)
        Text(modelo.rol.etiqueta, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { creando = true }, enabled = !ui.trabajando) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Nuevo ticket")
            }
            OutlinedButton(onClick = modelo::recargar, enabled = !ui.trabajando) { Text("Sincronizar") }
        }
        AnimatedVisibility(ui.trabajando) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (ui.mensaje.isNotBlank()) Text(ui.mensaje, style = MaterialTheme.typography.bodySmall)
        OpcionesTicket(listOf("Todos") + estados, filtro) { filtro = it }

        val visibles = ui.tickets.filter { filtro == "Todos" || filtro.equals(it.estado, ignoreCase = true) }
        if (visibles.isEmpty() && !ui.trabajando) Text("No hay tickets para este filtro.")
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibles, key = { it.codigo }) { ticket ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ticket.titulo, style = MaterialTheme.typography.titleMedium)
                        Text("${ticket.codigo} · ${ticket.categoria} · ${ticket.ubicacion}")
                        Text("${ticket.estado} · Prioridad ${ticket.prioridad}")
                        ticket.asignadoA?.let { Text("Asignado a: $it", style = MaterialTheme.typography.bodySmall) }
                        if (!ticket.sincronizado) Text("Pendiente de sincronizar", color = MaterialTheme.colorScheme.secondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { modelo.abrirDetalle(ticket) }) { Text("Ver detalle") }
                            if (modelo.puedeEditar(ticket)) {
                                TextButton(onClick = { editando = ticket }, enabled = !ui.trabajando) { Text("Gestionar") }
                            }
                            if (modelo.rol.elimina) {
                                TextButton(onClick = { eliminando = ticket }, enabled = !ui.trabajando) { Text("Eliminar") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creando) FormularioTicket(modelo) { creando = false }
    editando?.let { ticket -> EditarTicket(ticket, modelo) { editando = null } }
    eliminando?.let { ticket ->
        AlertDialog(
            onDismissRequest = { eliminando = null },
            title = { Text("Eliminar ticket") },
            text = { Text("¿Eliminar ${ticket.codigo}?") },
            confirmButton = { TextButton(onClick = { modelo.eliminar(ticket); eliminando = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { eliminando = null }) { Text("Cancelar") } }
        )
    }
    ui.detalle?.let { ticket ->
        AlertDialog(
            onDismissRequest = modelo::cerrarDetalle,
            title = { Text(ticket.titulo) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(ticket.descripcion)
                    if (ticket.comentario.isNotBlank()) Text("Comentario: ${ticket.comentario}")
                    FotoTicket(ticket.fotoBase64)
                    FotoTicket(ticket.evidenciaBase64)
                    Text("Historial", style = MaterialTheme.typography.titleSmall)
                    if (ui.estadoHistorial.isNotBlank()) Text(ui.estadoHistorial)
                    if (ui.historial.isEmpty() && ui.estadoHistorial.isBlank()) Text("Todavía no hay movimientos.")
                    ui.historial.forEach { evento ->
                        val fecha = DateFormat.getDateTimeInstance().format(Date(evento.fecha))
                        Text("${evento.estado} · ${evento.descripcion}\n${evento.autor} · $fecha")
                    }
                }
            },
            confirmButton = { TextButton(onClick = modelo::cerrarDetalle) { Text("Cerrar") } }
        )
    }
}

@Composable
private fun FormularioTicket(modelo: TicketsViewModel, onCerrar: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(categorias.first()) }
    var prioridad by rememberSaveable { mutableStateOf("Media") }
    var foto by remember { mutableStateOf<String?>(null) }
    var fotoError by remember { mutableStateOf<String?>(null) }
    var preparandoFoto by remember { mutableStateOf(false) }
    var revisado by rememberSaveable { mutableStateOf(false) }
    val errores = if (revisado) TicketsViewModel.validar(titulo, descripcion, ubicacion) else null
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            preparandoFoto = true
            fotoError = null
            scope.launch {
                try {
                    foto = withContext(Dispatchers.IO) { TicketPhotoUtils.comprimir(contexto, uri) }
                    if (foto == null) fotoError = "No se pudo preparar esta foto."
                } catch (_: IOException) {
                    fotoError = "No se pudo leer la imagen."
                } catch (_: SecurityException) {
                    fotoError = "El selector no pudo abrir esta imagen."
                } finally {
                    preparandoFoto = false
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo ticket") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DatoTicket("Título", titulo, { titulo = it }, errores?.titulo)
                DatoTicket("Descripción", descripcion, { descripcion = it }, errores?.descripcion, multilinea = true)
                Text("Categoría")
                OpcionesTicket(categorias, categoria) { categoria = it }
                Text("Ubicación")
                OpcionesTicket(ubicaciones, ubicacion) { ubicacion = it }
                DatoTicket("Lugar exacto", ubicacion, { ubicacion = it }, errores?.ubicacion)
                Text("Prioridad")
                OpcionesTicket(prioridades, prioridad) { prioridad = it }
                OutlinedButton(
                    enabled = !preparandoFoto,
                    onClick = { selector.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) { Text(if (foto == null) "Adjuntar foto" else "Cambiar foto") }
                fotoError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                FotoTicket(foto)
            }
        },
        confirmButton = {
            TextButton(enabled = !preparandoFoto, onClick = {
                revisado = true
                if (!modelo.crear(titulo, descripcion, categoria, ubicacion, prioridad, foto).hayErrores) onCerrar()
            }) { Text("Registrar ticket") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun EditarTicket(ticket: Ticket, modelo: TicketsViewModel, onCerrar: () -> Unit) {
    var estado by remember(ticket.codigo) { mutableStateOf(ticket.estado) }
    var prioridad by remember(ticket.codigo) { mutableStateOf(ticket.prioridad) }
    var asignado by remember(ticket.codigo) { mutableStateOf(ticket.asignadoA.orEmpty()) }
    var comentario by remember(ticket.codigo) { mutableStateOf(ticket.comentario) }
    var error by remember { mutableStateOf<String?>(null) }
    var errorComentario by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Actualizar ${ticket.codigo}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estado")
                val permitidos = if (modelo.rol.asigna) estados else listOf(ticket.estado, "En proceso", "Solucionado").distinct()
                OpcionesTicket(permitidos, estado) { estado = it; error = null }
                if (modelo.rol.asigna) {
                    Text("Prioridad")
                    OpcionesTicket(prioridades, prioridad) { prioridad = it }
                    DatoTicket("Correo del responsable", asignado, { asignado = it; error = null }, error)
                }
                DatoTicket("Comentario", comentario, { comentario = it; errorComentario = null }, errorComentario, multilinea = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = if (modelo.rol.asigna && (asignado.isNotBlank() || estado == "Asignado")) Validators.correo(asignado) else null
                errorComentario = if (comentario.length > 2000) "Máximo 2000 caracteres" else null
                if (error == null && errorComentario == null) {
                    modelo.actualizar(ticket, estado, prioridad, asignado.trim().lowercase().ifBlank { null }, comentario.trim())
                    onCerrar()
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun OpcionesTicket(opciones: List<String>, seleccion: String, onElegir: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(opciones) { valor ->
            FilterChip(seleccion.equals(valor, ignoreCase = true), { onElegir(valor) }, { Text(valor) })
        }
    }
}

@Composable
private fun DatoTicket(titulo: String, valor: String, onCambio: (String) -> Unit, error: String?, multilinea: Boolean = false) {
    OutlinedTextField(
        value = valor, onValueChange = onCambio, label = { Text(titulo) }, singleLine = !multilinea,
        isError = error != null, supportingText = { if (error != null) Text(error) },
        trailingIcon = { if (error != null) Icon(Icons.Filled.Error, contentDescription = "Error") },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun FotoTicket(foto: String?) {
    val bitmap by produceState(initialValue = null as android.graphics.Bitmap?, key1 = foto) {
        value = withContext(Dispatchers.Default) { TicketPhotoUtils.decodificar(foto) }
    }
    bitmap?.let {
        Image(it.asImageBitmap(), "Fotografía del ticket", Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Fit)
    }
}
