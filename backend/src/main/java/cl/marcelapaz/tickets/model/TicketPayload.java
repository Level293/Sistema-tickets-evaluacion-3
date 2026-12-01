package cl.marcelapaz.tickets.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TicketPayload(
        @NotBlank String codigo,
        @NotBlank String solicitanteCorreo,
        @NotBlank String solicitanteNombre,
        @NotBlank @Size(min = 4, max = 120) String titulo,
        @NotBlank @Size(min = 10, max = 3000) String descripcion,
        @NotBlank String categoria,
        @NotBlank String ubicacion,
        @Size(max = 400000) String fotoBase64,
        @NotBlank String prioridad,
        @NotBlank String estado,
        String asignadoA,
        String comentario,
        @NotNull Long creadoEn,
        @NotNull Long actualizadoEn,
        List<TicketEventPayload> historial,
        @Size(max = 400000) String evidenciaBase64
) { }
