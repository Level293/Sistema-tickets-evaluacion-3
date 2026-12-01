package cl.marcelapaz.tickets.service;

import cl.marcelapaz.tickets.data.TicketJpaRepository;
import cl.marcelapaz.tickets.model.TicketEntity;
import cl.marcelapaz.tickets.model.TicketPayload;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketServiceTest {
    private final TicketJpaRepository repository = mock(TicketJpaRepository.class);
    private final TicketService service = new TicketService(repository);

    @Test
    void creaTicketYAgregaUnEventoInicial() {
        TicketPayload datos = payload("PENDIENTE", "", "Ana Pérez", 100L);
        when(repository.findByCodigo(datos.codigo())).thenReturn(Optional.empty());
        when(repository.save(any(TicketEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketPayload guardado = service.guardar(datos);

        assertEquals("MPZ-1", guardado.codigo());
        assertEquals(1, guardado.historial().size());
        assertEquals("Ticket creado", guardado.historial().get(0).descripcion());
    }

    @Test
    void actualizaEstadoYGuardaElCambioEnElHistorial() {
        TicketPayload inicial = payload("PENDIENTE", "", "Ana Pérez", 100L);
        TicketEntity existente = new TicketEntity();
        existente.actualizarDatos(inicial);
        when(repository.findByCodigo("MPZ-1")).thenReturn(Optional.of(existente));
        when(repository.save(any(TicketEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketPayload actualizado = service.actualizar("MPZ-1", payload("EN_PROCESO", "Revisión iniciada", "Luis Soto", 200L));

        assertEquals("EN_PROCESO", actualizado.estado());
        assertTrue(actualizado.historial().stream().anyMatch(evento -> evento.descripcion().contains("EN_PROCESO")));
    }

    @Test
    void noActualizaUnCodigoDistintoAlDeLaRuta() {
        TicketPayload otro = payload("PENDIENTE", "", "Ana Pérez", 100L);
        assertThrows(ResponseStatusException.class, () -> service.actualizar("MPZ-2", otro));
    }

    @Test
    void filtraLaBandejaYEliminaTickets() {
        TicketPayload datos = payload("PENDIENTE", "", "Ana Pérez", 100L);
        TicketEntity entity = new TicketEntity();
        entity.actualizarDatos(datos);
        when(repository.listar("ana@example.test", null)).thenReturn(List.of(entity));
        when(repository.findByCodigo("MPZ-1")).thenReturn(Optional.of(entity));

        assertEquals(1, service.listar("ana@example.test", null).size());
        service.eliminar("MPZ-1");
        verify(repository).delete(entity);
    }

    private static TicketPayload payload(String estado, String comentario, String responsable, long fecha) {
        return new TicketPayload("MPZ-1", "ana@example.test", "Ana Pérez", "Fuga de agua", "Agua junto a la ventana de la sala",
                "Infraestructura", "Sala 4", null, "MEDIA", estado, responsable, comentario,
                100L, fecha, List.of(), null);
    }
}
