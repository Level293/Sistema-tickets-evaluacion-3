package cl.marcelapaz.tickets.model;

public record TicketEventPayload(Long id, String estado, String descripcion, String autor, long fecha) { }
