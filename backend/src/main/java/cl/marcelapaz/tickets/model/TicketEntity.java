package cl.marcelapaz.tickets.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tickets", uniqueConstraints = @UniqueConstraint(name = "uk_ticket_codigo", columnNames = "codigo"))
public class TicketEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String codigo;
    private String solicitanteCorreo;
    private String solicitanteNombre;
    private String titulo;
    @Column(length = 3000)
    private String descripcion;
    private String categoria;
    private String ubicacion;
    @Column(columnDefinition = "text")
    private String fotoBase64;
    @Column(columnDefinition = "text")
    private String evidenciaBase64;
    private String prioridad;
    private String estado;
    private String asignadoA;
    @Column(length = 2000)
    private String comentario;
    private long creadoEn;
    private long actualizadoEn;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("fecha DESC")
    private List<TicketEventEntity> historial = new ArrayList<>();

    public TicketEntity() { }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getSolicitanteCorreo() { return solicitanteCorreo; }
    public String getSolicitanteNombre() { return solicitanteNombre; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public String getCategoria() { return categoria; }
    public String getUbicacion() { return ubicacion; }
    public String getFotoBase64() { return fotoBase64; }
    public String getEvidenciaBase64() { return evidenciaBase64; }
    public String getPrioridad() { return prioridad; }
    public String getEstado() { return estado; }
    public String getAsignadoA() { return asignadoA; }
    public String getComentario() { return comentario; }
    public long getCreadoEn() { return creadoEn; }
    public long getActualizadoEn() { return actualizadoEn; }
    public List<TicketEventEntity> getHistorial() { return historial; }

    public void actualizarDatos(TicketPayload datos) {
        codigo = datos.codigo();
        solicitanteCorreo = datos.solicitanteCorreo();
        solicitanteNombre = datos.solicitanteNombre();
        titulo = datos.titulo();
        descripcion = datos.descripcion();
        categoria = datos.categoria();
        ubicacion = datos.ubicacion();
        if (datos.fotoBase64() != null) fotoBase64 = datos.fotoBase64();
        if (datos.evidenciaBase64() != null) evidenciaBase64 = datos.evidenciaBase64();
        prioridad = datos.prioridad();
        estado = datos.estado();
        asignadoA = datos.asignadoA();
        comentario = datos.comentario() == null ? "" : datos.comentario();
        creadoEn = datos.creadoEn();
        actualizadoEn = datos.actualizadoEn();
    }

    public void agregarEvento(String estado, String descripcion, String autor, long fecha) {
        historial.add(new TicketEventEntity(this, estado, descripcion, autor, fecha));
    }
}
