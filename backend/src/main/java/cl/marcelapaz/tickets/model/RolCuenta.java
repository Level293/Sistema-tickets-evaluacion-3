package cl.marcelapaz.tickets.model;

public enum RolCuenta {
    SOLICITANTE, RESPONSABLE, COORDINADOR, ADMINISTRADOR;

    public boolean veBandejaCompleta() {
        return this == COORDINADOR || this == ADMINISTRADOR;
    }
}
