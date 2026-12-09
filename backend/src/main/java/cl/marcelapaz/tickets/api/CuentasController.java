package cl.marcelapaz.tickets.api;

import cl.marcelapaz.tickets.model.RolCuenta;
import cl.marcelapaz.tickets.service.CuentasService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cuentas")
public class CuentasController {
    public record Registro(@NotBlank @Email @Size(max = 254) String correo,
                           @NotBlank @Size(min = 3, max = 120) String nombre,
                           @NotBlank @Size(max = 128) String clave,
                           @Size(max = 160) String invitacion, boolean administrador) { }
    public record Login(@NotBlank @Email @Size(max = 254) String correo, @NotBlank @Size(max = 128) String clave) { }
    public record Nombre(@NotBlank @Size(min = 3, max = 120) String nombre) { }
    public record CambioRol(@NotBlank @Email @Size(max = 254) String correo, @NotNull RolCuenta rol) { }
    public record Clave(@NotBlank @Size(max = 128) String clave) { }
    public record Recuperacion(@NotBlank @Email @Size(max = 254) String correo,
                               @NotBlank @Size(min = 22, max = 22) String codigo,
                               @NotBlank @Size(max = 128) String clave) { }
    public record Codigo(String codigo) { }

    private final CuentasService cuentas;

    public CuentasController(CuentasService cuentas) {
        this.cuentas = cuentas;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public CuentasService.Perfil registrar(@Valid @RequestBody Registro datos) {
        return cuentas.registrar(datos.correo(), datos.nombre(), datos.clave(), datos.invitacion(), datos.administrador());
    }

    @PostMapping("/sesion")
    public CuentasService.Acceso entrar(@Valid @RequestBody Login datos) {
        return cuentas.iniciar(datos.correo(), datos.clave());
    }

    @GetMapping("/perfil")
    public CuentasService.Perfil perfil(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        return cuentas.autenticar(token);
    }

    @DeleteMapping("/sesion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        cuentas.cerrar(token);
    }

    @PutMapping("/perfil")
    public CuentasService.Perfil editar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token,
                                       @Valid @RequestBody Nombre datos) {
        return cuentas.cambiarNombre(token, datos.nombre());
    }

    @PutMapping("/roles")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rol(@RequestHeader(HttpHeaders.AUTHORIZATION) String token, @Valid @RequestBody CambioRol datos) {
        cuentas.cambiarRol(token, datos.correo(), datos.rol());
    }

    @PostMapping("/codigo")
    public Codigo generar(@RequestHeader(HttpHeaders.AUTHORIZATION) String token, @Valid @RequestBody Clave datos) {
        return new Codigo(cuentas.generarRecuperacion(token, datos.clave()));
    }

    @PostMapping("/recuperar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recuperar(@Valid @RequestBody Recuperacion datos) {
        cuentas.recuperar(datos.correo(), datos.codigo(), datos.clave());
    }
}
