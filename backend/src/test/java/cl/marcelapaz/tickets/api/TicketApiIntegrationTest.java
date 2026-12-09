package cl.marcelapaz.tickets.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:mpaz-integration")
class TicketApiIntegrationTest {
    @LocalServerPort
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void registraAsignaYEliminaUnTicketEnLaBaseDeDatos() throws Exception {
        String codigo = "MPZ-PRUEBA-CRUD";
        String ruta = "/api/tickets/" + codigo;
        String reporte = """
                {
                  "codigo": "MPZ-PRUEBA-CRUD",
                  "solicitanteCorreo": "docente@example.test",
                  "solicitanteNombre": "Docente de prueba",
                  "titulo": "Ventana dañada",
                  "descripcion": "La ventana no cierra por completo",
                  "categoria": "Infraestructura",
                  "ubicacion": "Sala de prueba",
                  "prioridad": "MEDIA",
                  "estado": "PENDIENTE",
                  "creadoEn": 100,
                  "actualizadoEn": 100
                }
                """;
        assertEquals(200, enviar("GET", "/api/health", null).statusCode());
        assertEquals(201, enviar("POST", "/api/tickets", reporte).statusCode());
        assertTrue(enviar("GET", ruta, null).body().contains("Ticket creado"));
        var bandeja = enviar("GET", "/api/tickets", null);
        assertEquals(200, bandeja.statusCode());
        assertTrue(bandeja.body().contains(codigo));
        assertTrue(enviar("GET", "/api/tickets?solicitanteCorreo=docente%40example.test", null).body().contains(codigo));
        assertFalse(enviar("GET", "/api/tickets?solicitanteCorreo=otro%40example.test", null).body().contains(codigo));

        String asignado = reporte.replace("\"PENDIENTE\"", "\"ASIGNADO\", \"asignadoA\": \"Auxiliar Demo\"")
                .replace("\"actualizadoEn\": 100", "\"actualizadoEn\": 200");
        assertEquals(200, enviar("PUT", ruta, asignado).statusCode());
        assertTrue(enviar("GET", "/api/tickets?asignadoA=Auxiliar%20Demo", null).body().contains(codigo));
        assertTrue(enviar("GET", "/api/tickets?solicitanteCorreo=docente%40example.test&asignadoA=auxiliar%20demo", null).body().contains(codigo));
        assertFalse(enviar("GET", "/api/tickets?solicitanteCorreo=otro%40example.test&asignadoA=auxiliar%20demo", null).body().contains(codigo));
        assertTrue(enviar("GET", ruta + "/historial", null).body().contains("ASIGNADO"));
        assertEquals(204, enviar("DELETE", ruta, null).statusCode());
        assertEquals(404, enviar("GET", ruta, null).statusCode());
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo) throws Exception {
        var solicitud = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + ruta))
                .header("Content-Type", "application/json")
                .method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(cuerpo))
                .build();
        return client.send(solicitud, HttpResponse.BodyHandlers.ofString());
    }
}
