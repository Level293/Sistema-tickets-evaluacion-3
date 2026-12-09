package cl.marcelapaz.tickets.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sesiones_cuenta")
public class SesionCuentaEntity {
    @Id
    @Column(length = 64)
    public String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_correo", nullable = false)
    public CuentaEntity cuenta;

    @Column(nullable = false)
    public Instant venceEn;

    protected SesionCuentaEntity() { }

    public SesionCuentaEntity(String tokenHash, CuentaEntity cuenta, Instant venceEn) {
        this.tokenHash = tokenHash;
        this.cuenta = cuenta;
        this.venceEn = venceEn;
    }
}
