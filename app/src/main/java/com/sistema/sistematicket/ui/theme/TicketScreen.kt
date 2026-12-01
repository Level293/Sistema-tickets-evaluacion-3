package com.sistema.sistematicket.ui.theme

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sistema.sistematicket.data.SincronizadorTickets
import com.sistema.sistematicket.data.TicketDAO
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.launch
import java.util.UUID

private val categoriasTicket = listOf("Infraestructura", "Tecnología", "Mobiliario", "Otra")
private val ubicacionesEscuela = listOf(
    "Sala de clases", "Biblioteca", "Laboratorio", "Sala sensorial",
    "CIEMP", "Patio", "Baños", "Oficina / Administración", "Huerto"
)
private val estadosTicket = listOf(
    "Pendiente", "Revisado", "Asignado", "En proceso", "Solucionado", "Cerrado", "Cancelado"
)
private val prioridadesTicket = listOf("Baja", "Media", "Alta")

@Composable
fun TicketsScreen(
    dao: TicketDAO,
    usuarioCorreo: String,
    usuarioNombre: String,
    rolUsuario: String = "SOLICITANTE",
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    val rol = rolUsuario.uppercase()
    val puedeGestionar = rol == "ADMINISTRADOR" || rol == "RESPONSABLE"
    val puedeEliminar = rol == "ADMINISTRADOR"

    var tickets by remember { mutableStateOf(listOf<Ticket>()) }
    var filtroEstado by rememberSaveable { mutableStateOf("Todos") }

    var mostrarFormulario by rememberSaveable { mutableStateOf(false) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(categoriasTicket.first()) }
    var ubicacion by rememberSaveable { mutableStateOf(ubicacionesEscuela.first()) }
    var prioridad by rememberSaveable { mutableStateOf("Media") }
    var guardando by remember { mutableStateOf(false) }

    var ticketEditando by remember { mutableStateOf<Ticket?>(null) }
    var ticketPorEliminar by remember { mutableStateOf<Ticket?>(null) }

    // Lee los tickets desde Room según el rol del usuario
    suspend fun cargarLocal() {
        tickets = when (rol) {
            "ADMINISTRADOR" -> dao.listarTodos()
            "RESPONSABLE" -> dao.listarParaResponsable(usuarioCorreo)
            else -> dao.listarPorSolicitante(usuarioCorreo)
        }
    }

    // Sube los cambios pendientes al backend y luego descarga lo que haya allá
    suspend fun sincronizar() {
        SincronizadorTickets.sincronizar(
            dao = dao,
            rol = rol,
            correo = usuarioCorreo,
            autor = usuarioNombre.ifBlank { usuarioCorreo }
        )
        cargarLocal()
    }

    // Al abrir la pantalla
    LaunchedEffect(usuarioCorreo, rol) {
        cargarLocal()
        sincronizar()
    }

    // Cuando vuelve la conexión a internet, envía lo que quedó pendiente
    DisposableEffect(usuarioCorreo, rol) {
        val cm = contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch { sincronizar() }
            }
        }
        try {
            cm?.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {
            // Sin el permiso ACCESS_NETWORK_STATE solo se sincroniza al abrir la pantalla
        }
        onDispose {
            try {
                cm?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }

    val ticketsFiltrados = if (filtroEstado == "Todos") {
        tickets
    } else {
        tickets.filter { it.estado.equals(filtroEstado, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = { mostrarFormulario = !mostrarFormulario },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (mostrarFormulario) "Ocultar formulario" else "Nuevo ticket",
                maxLines = 1,
                softWrap = false
            )
        }

        if (mostrarFormulario) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título (mín. 4 caracteres)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it },
                        label = { Text("Descripción (mín. 10 caracteres)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Categoria Problema", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoriasTicket.take(2).forEach { cat ->
                            FilterChip(
                                selected = categoria == cat,
                                onClick = { categoria = cat },
                                label = { Text(cat, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoriasTicket.drop(2).forEach { cat ->
                            FilterChip(
                                selected = categoria == cat,
                                onClick = { categoria = cat },
                                label = { Text(cat, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Text("Prioridad Problema", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        prioridadesTicket.forEach { prio ->
                            FilterChip(
                                selected = prioridad == prio,
                                onClick = { prioridad = prio },
                                label = { Text(prio, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Text("Ubicación en la escuela", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ubicacionesEscuela) { lugar ->
                            FilterChip(
                                selected = ubicacion == lugar,
                                onClick = { ubicacion = lugar },
                                label = { Text(lugar, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = ubicacion,
                        onValueChange = { ubicacion = it },
                        label = { Text("Ubicación manual en la escuela") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !guardando,
                        onClick = {
                            val errTitulo = Validators.tituloTicket(titulo)
                            val errDesc = Validators.descripcionTicket(descripcion)
                            if (errTitulo != null || errDesc != null || ubicacion.isBlank()) {
                                Toast.makeText(
                                    contexto,
                                    errTitulo ?: errDesc ?: "La ubicación es obligatoria",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            guardando = true
                            scope.launch {
                                try {
                                    val ahora = System.currentTimeMillis()
                                    val codigo = "MP-" + UUID.randomUUID().toString().take(8).uppercase()
                                    dao.insertar(
                                        Ticket(
                                            codigo = codigo,
                                            solicitanteCorreo = usuarioCorreo,
                                            solicitanteNombre = usuarioNombre.ifBlank { "Funcionario" },
                                            titulo = titulo.trim(),
                                            descripcion = descripcion.trim(),
                                            categoria = categoria,
                                            ubicacion = ubicacion.trim(),
                                            prioridad = prioridad,
                                            estado = "Pendiente",
                                            creadoEn = ahora,
                                            actualizadoEn = ahora,
                                            sincronizado = false
                                        )
                                    )
                                    titulo = ""
                                    descripcion = ""
                                    prioridad = "Media"
                                    mostrarFormulario = false
                                    cargarLocal()

                                    //intenta cargar, si no hay conexion queda pendiente
                                    sincronizar()
                                    val enviado = dao.buscarPorCodigo(codigo)?.sincronizado == true
                                    Toast.makeText(
                                        contexto,
                                        if (enviado) "Ticket $codigo enviado"
                                        else "Guardado en el teléfono. Se enviará cuando haya conexión",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } finally {
                                    guardando = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar ticket", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Todos") + estadosTicket) { estado ->
                FilterChip(
                    selected = filtroEstado == estado,
                    onClick = { filtroEstado = estado },
                    label = {
                        Text(
                            text = estado,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(ticketsFiltrados, key = { it.codigo }) { ticket ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("${ticket.codigo} · ${ticket.titulo}", style = MaterialTheme.typography.titleMedium)
                        Text("${ticket.categoria} · ${ticket.ubicacion}")
                        Text("Estado: ${ticket.estado} · Prioridad: ${ticket.prioridad}")
                        if (!ticket.asignadoA.isNullOrBlank()) {
                            Text("Asignado a: ${ticket.asignadoA}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (ticket.comentario.isNotBlank()) {
                            Text("Comentario: ${ticket.comentario}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (!ticket.sincronizado) {
                            Text(
                                "Pendiente de enviar al servidor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (puedeGestionar || puedeEliminar) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (puedeGestionar) {
                                    OutlinedButton(onClick = { ticketEditando = ticket }) {
                                        Text("Gestionar", maxLines = 1, softWrap = false)
                                    }
                                }
                                if (puedeEliminar) {
                                    TextButton(onClick = { ticketPorEliminar = ticket }) {
                                        Text("Eliminar", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmación antes de eliminar
    val porEliminar = ticketPorEliminar
    if (porEliminar != null && puedeEliminar) {
        AlertDialog(
            onDismissRequest = { ticketPorEliminar = null },
            title = { Text("Eliminar ticket") },
            text = { Text("¿Seguro que quieres eliminar ${porEliminar.codigo}?") },
            confirmButton = {
                TextButton(onClick = {
                    ticketPorEliminar = null
                    scope.launch {
                        dao.marcarEliminado(porEliminar.codigo, System.currentTimeMillis())
                        cargarLocal()
                        sincronizar()
                    }
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { ticketPorEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val actual = ticketEditando
    if (actual != null && puedeGestionar) {
        var estadoEdit by remember(actual.codigo) { mutableStateOf(actual.estado) }
        var prioridadEdit by remember(actual.codigo) { mutableStateOf(actual.prioridad) }
        var asignadoEdit by remember(actual.codigo) { mutableStateOf(actual.asignadoA ?: "") }
        var comentarioEdit by remember(actual.codigo) { mutableStateOf(actual.comentario) }

        AlertDialog(
            onDismissRequest = { ticketEditando = null },
            title = { Text("Actualizar ${actual.codigo}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Estado", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(estadosTicket) { estado ->
                            FilterChip(
                                selected = estadoEdit.equals(estado, ignoreCase = true),
                                onClick = { estadoEdit = estado },
                                label = { Text(estado, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Text("Prioridad", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        prioridadesTicket.forEach { prio ->
                            FilterChip(
                                selected = prioridadEdit.equals(prio, ignoreCase = true),
                                onClick = { prioridadEdit = prio },
                                label = { Text(prio, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = asignadoEdit,
                        onValueChange = { asignadoEdit = it },
                        label = { Text("Asignado a (correo)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = comentarioEdit,
                        onValueChange = { comentarioEdit = it },
                        label = { Text("Comentario") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val editado = actual.copy(
                        estado = estadoEdit,
                        prioridad = prioridadEdit,
                        asignadoA = asignadoEdit.trim().ifBlank { null },
                        comentario = comentarioEdit.trim(),
                        actualizadoEn = System.currentTimeMillis(),
                        sincronizado = false
                    )
                    scope.launch {
                        dao.actualizar(editado)
                        ticketEditando = null
                        cargarLocal()
                        sincronizar()
                    }
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { ticketEditando = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}