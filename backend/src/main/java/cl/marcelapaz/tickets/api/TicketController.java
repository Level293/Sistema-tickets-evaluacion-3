package cl.marcelapaz.tickets.api;

import cl.marcelapaz.tickets.model.TicketEventPayload;
import cl.marcelapaz.tickets.model.TicketPayload;
import cl.marcelapaz.tickets.model.RolCuenta;
import cl.marcelapaz.tickets.service.CuentasService.Perfil;
import cl.marcelapaz.tickets.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class TicketController {
    private final TicketService service;
    private final JdbcTemplate base;

    public TicketController(TicketService service, JdbcTemplate base) {
        this.service = service;
        this.base = base;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> salud() {
        try {
            base.queryForObject("select 1", Integer.class);
            return ResponseEntity.ok(Map.of("estado", "ok", "servicio", "MPAZ Ticket API"));
        } catch (DataAccessException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("estado", "base no disponible"));
        }
    }

    @GetMapping("/tickets")
    public List<TicketPayload> listar(
            @RequestParam(name = "solicitanteCorreo", required = false) String solicitanteCorreo,
            @RequestParam(name = "asignadoA", required = false) String asignadoA,
            @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta
    ) {
        return service.listar(solicitanteCorreo, asignadoA).stream()
                .filter(ticket -> TicketService.puedeVer(ticket, cuenta)).toList();
    }

    @GetMapping("/tickets/{codigo}")
    public TicketPayload buscar(@PathVariable("codigo") String codigo,
                                @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta) {
        TicketPayload ticket = service.buscar(codigo);
        if (!TicketService.puedeVer(ticket, cuenta)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return ticket;
    }

    @GetMapping("/tickets/{codigo}/historial")
    public List<TicketEventPayload> historial(@PathVariable("codigo") String codigo,
                                              @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta) {
        return buscar(codigo, cuenta).historial();
    }

    @PostMapping("/tickets")
    public ResponseEntity<TicketPayload> crear(@Valid @RequestBody TicketPayload datos,
                                               @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.guardar(datos, cuenta));
    }

    @PutMapping("/tickets/{codigo}")
    public TicketPayload actualizar(@PathVariable("codigo") String codigo, @Valid @RequestBody TicketPayload datos,
                                    @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta) {
        return service.actualizar(codigo, datos, cuenta);
    }

    @DeleteMapping("/tickets/{codigo}")
    public ResponseEntity<Void> eliminar(@PathVariable("codigo") String codigo,
                                         @RequestAttribute(name = AccesoTickets.CUENTA, required = false) Perfil cuenta) {
        if (cuenta != null && cuenta.rol() != RolCuenta.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        service.eliminar(codigo);
        return ResponseEntity.noContent().build();
    }
}
