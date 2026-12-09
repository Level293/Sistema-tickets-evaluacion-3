package cl.marcelapaz.tickets.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("render")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:mpaz-render-pruebas",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "mpaz.access-key=clave-de-pruebas-del-filtro"
})
class AccesoRenderIntegrationTest {
    @LocalServerPort int port;

    @Test
    void saludPublicaYBandejaProtegida() throws Exception {
        assertEquals(200, consultar("/api/health", null));
        assertEquals(401, consultar("/api/tickets", null));
        assertEquals(401, consultar("/api/tickets", "clave-incorrecta"));
        assertEquals(200, consultar("/api/tickets", "clave-de-pruebas-del-filtro"));
    }

    private int consultar(String ruta, String clave) throws Exception {
        var solicitud = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + ruta));
        if (clave != null) solicitud.header("X-MPAZ-Access", clave);
        try (var cliente = HttpClient.newHttpClient()) {
            return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }
}
