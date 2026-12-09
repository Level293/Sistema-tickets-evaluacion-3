package cl.marcelapaz.tickets.api;

import cl.marcelapaz.tickets.service.CuentasService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class AccesoTickets extends OncePerRequestFilter {
    static final String CUENTA = "mpaz.cuenta";
    private final byte[] clave;
    private final CuentasService cuentas;

    public AccesoTickets(@Value("${mpaz.access-key}") String clave, CuentasService cuentas,
                        @Value("${spring.profiles.active:}") String perfil) {
        if (clave.isBlank() && java.util.Arrays.asList(perfil.split(",")).contains("render")) {
            throw new IllegalArgumentException("Falta configurar MPAZ_ACCESS_KEY");
        }
        this.clave = clave.getBytes(StandardCharsets.UTF_8);
        this.cuentas = cuentas;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath();
        return !ruta.equals("/api/tickets") && !ruta.startsWith("/api/tickets/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String autorizacion = request.getHeader("Authorization");
        if (autorizacion != null) {
            try {
                request.setAttribute(CUENTA, cuentas.autenticar(autorizacion));
            } catch (ResponseStatusException e) {
                response.setStatus(e.getStatusCode().value());
                return;
            }
        } else if (clave.length > 0 && !claveValida(request.getHeader("X-MPAZ-Access"))) {
            response.setStatus(401);
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean claveValida(String enviada) {
        return enviada != null && MessageDigest.isEqual(clave, enviada.getBytes(StandardCharsets.UTF_8));
    }
}
