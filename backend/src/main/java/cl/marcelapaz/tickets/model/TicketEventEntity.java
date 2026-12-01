package cl.marcelapaz.tickets.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "ticket_historial")
public class TicketEventEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private TicketEntity ticket;

    private String estado;
    private String descripcion;
    private String autor;
    private long fecha;

    protected TicketEventEntity() { }

    public TicketEventEntity(TicketEntity ticket, String estado, String descripcion, String autor, long fecha) {
        this.ticket = ticket;
        this.estado = estado;
        this.descripcion = descripcion;
        this.autor = autor;
        this.fecha = fecha;
    }

    public Long getId() { return id; }
    public TicketEntity getTicket() { return ticket; }
    public String getEstado() { return estado; }
    public String getDescripcion() { return descripcion; }
    public String getAutor() { return autor; }
    public long getFecha() { return fecha; }
}
