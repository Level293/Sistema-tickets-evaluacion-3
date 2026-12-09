package cl.marcelapaz.tickets.model;

import jakarta.persistence.*;

@Entity
@Table(name = "cuentas")
public class CuentaEntity {
    @Id
    @Column(length = 254)
    public String correo;

    @Column(nullable = false, length = 120)
    public String nombre;

    @Column(nullable = false, length = 160)
    public String claveHash;

    @Column(length = 64)
    public String recuperacionHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public RolCuenta rol;

    @Column(unique = true, length = 12)
    public String administradorInicial;

    @Version
    private Long version;

    protected CuentaEntity() { }

    public CuentaEntity(String correo, String nombre, String claveHash, boolean inicial) {
        this.correo = correo;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.rol = inicial ? RolCuenta.ADMINISTRADOR : RolCuenta.SOLICITANTE;
        this.administradorInicial = inicial ? "MPAZ" : null;
    }
}
