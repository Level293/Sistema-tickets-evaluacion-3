package cl.marcelapaz.tickets.service;

import cl.marcelapaz.tickets.data.TicketJpaRepository;
import cl.marcelapaz.tickets.model.TicketEntity;
import cl.marcelapaz.tickets.model.TicketEventEntity;
import cl.marcelapaz.tickets.model.TicketEventPayload;
import cl.marcelapaz.tickets.model.TicketPayload;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class TicketService {
    private final TicketJpaRepository tickets;

    public TicketService(TicketJpaRepository tickets) {
        this.tickets = tickets;
    }

    @Transactional
    public TicketPayload guardar(TicketPayload datos) {
        TicketEntity entity = tickets.findByCodigo(datos.codigo()).orElseGet(TicketEntity::new);
        boolean nuevo = entity.getCodigo() == null;
        if (!nuevo && datos.actualizadoEn() < entity.getActualizadoEn()) return respuesta(entity);
        String estadoAnterior = entity.getEstado();
        String prioridadAnterior = entity.getPrioridad();
        String responsableAnterior = entity.getAsignadoA();
        String comentarioAnterior = entity.getComentario();

        entity.actualizarDatos(datos);
        int eventosAgregados = combinarHistorial(entity, datos.historial());
        if (nuevo && eventosAgregados == 0) {
            entity.agregarEvento(entity.getEstado(), "Ticket creado", entity.getSolicitanteNombre(), entity.getCreadoEn());
        } else if (!nuevo && eventosAgregados == 0) {
            String detalle = detalleCambio(estadoAnterior, prioridadAnterior, responsableAnterior, comentarioAnterior, entity);
            if (!detalle.isBlank()) {
                entity.agregarEvento(entity.getEstado(), detalle, entity.getSolicitanteNombre(), entity.getActualizadoEn());
            }
        }
        return respuesta(tickets.save(entity));
    }

    @Transactional
    public TicketPayload actualizar(String codigo, TicketPayload datos) {
        if (!codigo.equals(datos.codigo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código del ticket no coincide");
        }
        TicketEntity entity = tickets.findByCodigo(codigo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
        if (datos.actualizadoEn() < entity.getActualizadoEn()) return respuesta(entity);
        String estadoAnterior = entity.getEstado();
        String prioridadAnterior = entity.getPrioridad();
        String responsableAnterior = entity.getAsignadoA();
        String comentarioAnterior = entity.getComentario();
        entity.actualizarDatos(datos);

        int eventosAgregados = combinarHistorial(entity, datos.historial());
        if (eventosAgregados == 0) {
            String detalle = detalleCambio(estadoAnterior, prioridadAnterior, responsableAnterior, comentarioAnterior, entity);
            if (!detalle.isBlank()) {
                entity.agregarEvento(entity.getEstado(), detalle, entity.getSolicitanteNombre(), entity.getActualizadoEn());
            }
        }
        return respuesta(tickets.save(entity));
    }

    @Transactional(readOnly = true)
    public List<TicketPayload> listar(String solicitanteCorreo, String asignadoA) {
        return tickets.listar(solicitanteCorreo, asignadoA).stream().map(TicketService::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public TicketPayload buscar(String codigo) {
        return tickets.findByCodigo(codigo).map(TicketService::respuesta)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
    }

    @Transactional
    public void eliminar(String codigo) {
        TicketEntity entity = tickets.findByCodigo(codigo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
        tickets.delete(entity);
    }

    private static int combinarHistorial(TicketEntity ticket, List<TicketEventPayload> recibidos) {
        if (recibidos == null || recibidos.isEmpty()) return 0;
        int agregados = 0;
        for (TicketEventPayload evento : recibidos) {
            boolean existe = ticket.getHistorial().stream().anyMatch(actual ->
                    actual.getFecha() == evento.fecha() &&
                    java.util.Objects.equals(actual.getDescripcion(), evento.descripcion()) &&
                    java.util.Objects.equals(actual.getAutor(), evento.autor()));
            if (!existe) {
                ticket.agregarEvento(evento.estado(), evento.descripcion(), evento.autor(), evento.fecha());
                agregados++;
            }
        }
        return agregados;
    }

    private static String detalleCambio(String estado, String prioridad, String responsable,
                                        String comentario, TicketEntity ticket) {
        var cambios = new java.util.ArrayList<String>();
        if (!java.util.Objects.equals(estado, ticket.getEstado())) cambios.add("Estado: " + ticket.getEstado());
        if (!java.util.Objects.equals(prioridad, ticket.getPrioridad())) cambios.add("Prioridad: " + ticket.getPrioridad());
        if (!java.util.Objects.equals(responsable, ticket.getAsignadoA())) cambios.add("Asignado a: " + ticket.getAsignadoA());
        if (!java.util.Objects.equals(comentario, ticket.getComentario()) && ticket.getComentario() != null && !ticket.getComentario().isBlank()) {
            cambios.add(ticket.getComentario());
        }
        return String.join(" · ", cambios);
    }

    private static TicketPayload respuesta(TicketEntity ticket) {
        List<TicketEventPayload> historial = ticket.getHistorial().stream()
                .map(evento -> new TicketEventPayload(evento.getId(), evento.getEstado(), evento.getDescripcion(),
                        evento.getAutor(), evento.getFecha()))
                .toList();
        return new TicketPayload(ticket.getCodigo(), ticket.getSolicitanteCorreo(), ticket.getSolicitanteNombre(),
                ticket.getTitulo(), ticket.getDescripcion(), ticket.getCategoria(), ticket.getUbicacion(),
                ticket.getFotoBase64(), ticket.getPrioridad(), ticket.getEstado(), ticket.getAsignadoA(),
                ticket.getComentario(), ticket.getCreadoEn(), ticket.getActualizadoEn(), historial,
                ticket.getEvidenciaBase64());
    }
}
