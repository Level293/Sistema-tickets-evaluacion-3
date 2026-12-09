package com.sistema.sistematicket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewModelScope
import com.sistema.sistematicket.data.ResultadoSync
import com.sistema.sistematicket.data.TicketRepository
import com.sistema.sistematicket.model.Ticket
import com.sistema.sistematicket.network.TicketEventDto
import com.sistema.sistematicket.utils.Validators
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import retrofit2.HttpException

data class ErroresTicket(val titulo: String?, val descripcion: String?, val ubicacion: String?) {
    val hayErrores get() = titulo != null || descripcion != null || ubicacion != null
}

data class BandejaUi(
    val tickets: List<Ticket> = emptyList(),
    val trabajando: Boolean = false,
    val mensaje: String = "",
    val detalle: Ticket? = null,
    val historial: List<TicketEventDto> = emptyList(),
    val estadoHistorial: String = ""
)

class TicketsViewModel(private val repositorio: TicketRepository) : ViewModel() {
    private val _ui = MutableStateFlow(BandejaUi())
    val ui = _ui.asStateFlow()
    val rol = repositorio.rol

    fun puedeEditar(ticket: Ticket) = repositorio.puedeEditar(ticket)

    fun recargar() = ejecutar { sincronizar() }

    fun crear(titulo: String, descripcion: String, categoria: String, ubicacion: String, prioridad: String, foto: String?): ErroresTicket {
        val errores = validar(titulo, descripcion, ubicacion)
        if (!errores.hayErrores) ejecutar {
            val codigo = repositorio.crear(titulo, descripcion, categoria, ubicacion, prioridad, foto)
            sincronizar(codigo)
        }
        return errores
    }

    fun actualizar(ticket: Ticket, estado: String, prioridad: String, asignado: String?, comentario: String) = ejecutar {
        repositorio.actualizar(ticket, estado, prioridad, asignado, comentario)
        sincronizar()
    }

    fun eliminar(ticket: Ticket) = ejecutar {
        repositorio.eliminar(ticket)
        sincronizar()
    }

    fun abrirDetalle(ticket: Ticket) {
        _ui.update { it.copy(detalle = ticket, historial = emptyList(), estadoHistorial = "Cargando historial…") }
        viewModelScope.launch {
            try {
                val eventos = repositorio.historial(ticket)
                _ui.update { if (it.detalle?.codigo == ticket.codigo) it.copy(historial = eventos, estadoHistorial = "") else it }
            } catch (_: IOException) {
                avisarHistorial(ticket, "Historial no disponible sin conexión.")
            } catch (_: HttpException) {
                avisarHistorial(ticket, "El historial estará disponible al sincronizar.")
            }
        }
    }

    fun cerrarDetalle() {
        _ui.update { it.copy(detalle = null, historial = emptyList(), estadoHistorial = "") }
    }

    private fun avisarHistorial(ticket: Ticket, texto: String) {
        _ui.update { if (it.detalle?.codigo == ticket.codigo) it.copy(estadoHistorial = texto) else it }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (_ui.value.trabajando) return
        _ui.update { it.copy(trabajando = true) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update { it.copy(mensaje = "No se pudo completar la operación. Vuelve a intentarlo.") }
            } finally {
                _ui.update { it.copy(trabajando = false) }
            }
        }
    }

    private suspend fun sincronizar(codigo: String? = null) {
        val locales = repositorio.listar()
        _ui.update { it.copy(tickets = locales) }
        val resultado = repositorio.sincronizar()
        val actual = repositorio.listar()
        val mensaje = when (resultado) {
            ResultadoSync.AL_DIA -> if (codigo == null) "Bandeja actualizada" else "Ticket $codigo registrado"
            ResultadoSync.SIN_RED -> "Sin conexión. Tus cambios quedan guardados en el teléfono."
            ResultadoSync.SIN_ACCESO -> "Vuelve a iniciar sesión o verifica la clave de conexión en Perfil."
            ResultadoSync.ERROR -> "El servidor no aceptó todos los cambios. Reintenta más tarde."
        }
        _ui.update { it.copy(tickets = actual, mensaje = mensaje) }
    }

    companion object {
        fun validar(titulo: String, descripcion: String, ubicacion: String) = ErroresTicket(
            Validators.tituloTicket(titulo), Validators.descripcionTicket(descripcion), Validators.ubicacionTicket(ubicacion)
        )

        fun factory(repositorio: TicketRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
                TicketsViewModel(repositorio) as T
        }
    }
}
