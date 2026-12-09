package cl.marcelapaz.tickets.service;

import cl.marcelapaz.tickets.data.CuentaJpaRepository;
import cl.marcelapaz.tickets.data.SesionCuentaJpaRepository;
import cl.marcelapaz.tickets.model.CuentaEntity;
import cl.marcelapaz.tickets.model.RolCuenta;
import cl.marcelapaz.tickets.model.SesionCuentaEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class CuentasService {
    public record Perfil(String correo, String nombre, RolCuenta rol) { }
    public record Acceso(Perfil perfil, String token) { }

    private final CuentaJpaRepository cuentas;
    private final SesionCuentaJpaRepository sesiones;
    private final String claveEquipo;
    private final String hashSinCuenta = ClavesCuenta.hashClave(ClavesCuenta.aleatoria(32));

    public CuentasService(CuentaJpaRepository cuentas, SesionCuentaJpaRepository sesiones,
                         @Value("${mpaz.access-key}") String claveEquipo) {
        this.cuentas = cuentas;
        this.sesiones = sesiones;
        this.claveEquipo = claveEquipo;
    }

    @Transactional
    public Perfil registrar(String correo, String nombre, String clave, String invitacion, boolean administrador) {
        if (!claveEquipo.isEmpty() && !ClavesCuenta.iguales(claveEquipo, invitacion)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Clave de equipo incorrecta");
        }
        String normalizado = normalizar(correo);
        if (cuentas.existsById(normalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Correo registrado");
        }
        validarClave(clave);
        boolean inicial = administrador && !cuentas.existsByAdministradorInicial("MPAZ");
        try {
            return perfil(cuentas.saveAndFlush(new CuentaEntity(normalizado, nombre.trim(),
                    ClavesCuenta.hashClave(clave), inicial)));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El registro ya existe", e);
        }
    }

    @Transactional
    public Acceso iniciar(String correo, String clave) {
        CuentaEntity cuenta = cuentas.buscarParaActualizar(normalizar(correo)).orElse(null);
        boolean coincide = ClavesCuenta.verificaClave(clave, cuenta == null ? hashSinCuenta : cuenta.claveHash);
        if (!coincide || cuenta == null) throw sinSesion();
        Instant ahora = Instant.now();
        sesiones.deleteByCuentaCorreoAndVenceEnBefore(cuenta.correo, ahora);
        String token = ClavesCuenta.aleatoria(32);
        sesiones.save(new SesionCuentaEntity(ClavesCuenta.hashToken(token), cuenta, ahora.plus(30, ChronoUnit.DAYS)));
        return new Acceso(perfil(cuenta), token);
    }

    @Transactional(readOnly = true)
    public Perfil autenticar(String autorizacion) {
        return perfil(sesion(autorizacion).cuenta);
    }

    @Transactional
    public void cerrar(String autorizacion) {
        sesiones.delete(sesion(autorizacion));
    }

    @Transactional
    public Perfil cambiarNombre(String autorizacion, String nombre) {
        CuentaEntity cuenta = cuentaActivaParaActualizar(autorizacion);
        cuenta.nombre = nombre.trim();
        return perfil(cuenta);
    }

    @Transactional
    public void cambiarRol(String autorizacion, String correo, RolCuenta rol) {
        Perfil actor = autenticar(autorizacion);
        if (actor.rol() != RolCuenta.ADMINISTRADOR || actor.correo().equals(normalizar(correo))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        CuentaEntity objetivo = cuentas.buscarParaActualizar(normalizar(correo))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (objetivo.administradorInicial != null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        objetivo.rol = rol;
    }

    @Transactional
    public String generarRecuperacion(String autorizacion, String clave) {
        CuentaEntity cuenta = cuentaActivaParaActualizar(autorizacion);
        if (!ClavesCuenta.verificaClave(clave, cuenta.claveHash)) throw sinSesion();
        String codigo = ClavesCuenta.aleatoria(16);
        cuenta.recuperacionHash = ClavesCuenta.hashToken(codigo);
        return codigo;
    }

    @Transactional
    public void recuperar(String correo, String codigo, String clave) {
        CuentaEntity cuenta = cuentas.buscarParaActualizar(normalizar(correo))
                .orElseThrow(CuentasService::sinSesion);
        if (cuenta.recuperacionHash == null ||
                !ClavesCuenta.iguales(cuenta.recuperacionHash, ClavesCuenta.hashToken(codigo))) throw sinSesion();
        validarClave(clave);
        cuenta.claveHash = ClavesCuenta.hashClave(clave);
        cuenta.recuperacionHash = null;
        sesiones.deleteByCuentaCorreo(cuenta.correo);
    }

    private SesionCuentaEntity sesion(String autorizacion) {
        if (autorizacion == null || !autorizacion.matches("Bearer [A-Za-z0-9_-]{43}")) throw sinSesion();
        return sesiones.findByTokenHashAndVenceEnAfter(ClavesCuenta.hashToken(autorizacion.substring(7)), Instant.now())
                .orElseThrow(CuentasService::sinSesion);
    }

    private CuentaEntity cuentaActivaParaActualizar(String autorizacion) {
        String correo = sesion(autorizacion).cuenta.correo;
        CuentaEntity cuenta = cuentas.buscarParaActualizar(correo).orElseThrow(CuentasService::sinSesion);
        sesion(autorizacion);
        return cuenta;
    }

    private static Perfil perfil(CuentaEntity cuenta) {
        return new Perfil(cuenta.correo, cuenta.nombre, cuenta.rol);
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static void validarClave(String clave) {
        if (clave.length() < 8 || clave.codePoints().noneMatch(Character::isDigit) ||
                clave.codePoints().noneMatch(Character::isUpperCase)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contraseña no válida");
        }
    }

    private static ResponseStatusException sinSesion() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
    }
}
