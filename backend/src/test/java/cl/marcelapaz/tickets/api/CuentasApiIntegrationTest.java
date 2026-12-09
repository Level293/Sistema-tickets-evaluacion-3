package cl.marcelapaz.tickets.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:mpaz-cuentas",
        "mpaz.access-key=equipo-ficticio-para-pruebas"
})
class CuentasApiIntegrationTest {
    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate base;

    @Test
    void iniciaSesionEnUnaInstalacionNuevaRecuperaLaCuentaYRespetaLosRoles() throws Exception {
        String admin = "admin@example.test";
        String solicitante = "solicitante@example.test";
        String clave = "SoloPrueba123";
        assertEquals(403, registrar(admin, clave, "incorrecta", true).statusCode());
        assertEquals(201, registrar(admin, clave, "equipo-ficticio-para-pruebas", true).statusCode());
        assertEquals(409, registrar(admin, "OtraClave123", "equipo-ficticio-para-pruebas", true).statusCode());
        assertEquals(201, registrar(solicitante, clave, "equipo-ficticio-para-pruebas", true).statusCode());
        assertNotEquals(clave, base.queryForObject("select clave_hash from cuentas where correo = ?", String.class, admin));

        String tokenAdmin = campo(entrar(admin, clave), "token");
        assertEquals(401, entrar(admin, "OtraClave123").statusCode());
        var accesoSolicitante = entrar(solicitante, clave);
        assertTrue(accesoSolicitante.body().contains("SOLICITANTE"));
        String tokenSolicitante = campo(accesoSolicitante, "token");
        assertEquals(403, enviar("PUT", "/api/cuentas/roles",
                "{\"correo\":\"" + admin + "\",\"rol\":\"SOLICITANTE\"}", tokenSolicitante).statusCode());
        assertEquals(204, enviar("PUT", "/api/cuentas/roles",
                "{\"correo\":\"" + solicitante + "\",\"rol\":\"RESPONSABLE\"}", tokenAdmin).statusCode());

        String reporte = """
                {"codigo":"MP-CUENTA-PRUEBA","solicitanteCorreo":"admin@example.test","solicitanteNombre":"Cuenta Prueba",
                "titulo":"Prueba de acceso","descripcion":"Ticket de otra cuenta","categoria":"Infraestructura",
                "ubicacion":"Sala de prueba","prioridad":"Media","estado":"Pendiente","creadoEn":100,"actualizadoEn":100}
                """;
        assertEquals(403, enviar("POST", "/api/tickets", reporte, tokenSolicitante).statusCode());
        assertEquals(201, enviar("POST", "/api/tickets", reporte, tokenAdmin).statusCode());
        assertEquals("[]", enviar("GET", "/api/tickets", null, tokenSolicitante).body());
        assertEquals(403, enviar("GET", "/api/tickets/MP-CUENTA-PRUEBA", null, tokenSolicitante).statusCode());
        assertEquals(200, enviar("GET", "/api/tickets/MP-CUENTA-PRUEBA", null, tokenAdmin).statusCode());

        var nuevoPerfil = enviar("PUT", "/api/cuentas/perfil", "{\"nombre\":\"Nombre actualizado\"}", tokenAdmin);
        assertEquals(200, nuevoPerfil.statusCode());
        assertTrue(entrar(admin, clave).body().contains("Nombre actualizado"));
        String codigo = campo(enviar("POST", "/api/cuentas/codigo", "{\"clave\":\"" + clave + "\"}", tokenAdmin), "codigo");
        String restablecer = "{\"correo\":\"" + admin + "\",\"codigo\":\"" + codigo + "\",\"clave\":\"ClaveNueva456\"}";
        assertEquals(204, enviar("POST", "/api/cuentas/recuperar", restablecer, null).statusCode());
        assertEquals(401, enviar("POST", "/api/cuentas/recuperar", restablecer, null).statusCode());
        assertEquals(401, enviar("GET", "/api/tickets", null, tokenAdmin).statusCode());
        assertEquals(401, entrar(admin, clave).statusCode());
        assertEquals(200, entrar(admin, "ClaveNueva456").statusCode());
    }

    private HttpResponse<String> registrar(String correo, String clave, String invitacion, boolean administrador) throws Exception {
        return enviar("POST", "/api/cuentas/registro",
                "{\"correo\":\"" + correo + "\",\"nombre\":\"Cuenta Prueba\",\"clave\":\"" + clave +
                  "\",\"invitacion\":\"" + invitacion + "\",\"administrador\":" + administrador + "}", null);
    }

    private HttpResponse<String> entrar(String correo, String clave) throws Exception {
        return enviar("POST", "/api/cuentas/sesion", "{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}", null);
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo, String token) throws Exception {
        var solicitud = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo));
        if (token != null) solicitud.header("Authorization", "Bearer " + token);
        try (var cliente = HttpClient.newHttpClient()) {
            return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private static String campo(HttpResponse<String> respuesta, String campo) {
        assertEquals(200, respuesta.statusCode(), respuesta.body());
        var coincidencia = Pattern.compile("\"" + campo + "\"\\s*:\\s*\"([^\"]+)\"").matcher(respuesta.body());
        assertTrue(coincidencia.find());
        return coincidencia.group(1);
    }
}
