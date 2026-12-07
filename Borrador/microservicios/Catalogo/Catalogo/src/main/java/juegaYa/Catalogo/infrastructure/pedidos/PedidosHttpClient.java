package juegaYa.Catalogo.infrastructure.pedidos;

import juegaYa.Catalogo.security.VerificadorDuenioPedido;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Adaptador HTTP del servicio Pedidos. Reenvía el mismo token de quien llama a GET /pedidos/{id}: Pedidos responde 200
 * solo a su dueño (o a un administrador) y 404 a cualquier otro. Si no se puede comprobar, NO se deja pasar.
 */
@Component
public class PedidosHttpClient implements VerificadorDuenioPedido {

    private static final Logger log = LoggerFactory.getLogger(PedidosHttpClient.class);

    private final String url;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public PedidosHttpClient(@Value("${pedidos.url:http://localhost:8081}") String url) {
        this.url = url;
    }

    @Override
    public boolean esDeQuienLlama(String pedidoId, String authorization) {
        try {
            HttpRequest r = HttpRequest.newBuilder(URI.create(url + "/pedidos/" + pedidoId))
                    .header("Authorization", authorization).timeout(Duration.ofSeconds(3)).GET().build();
            return http.send(r, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            log.error("No se pudo verificar el pedido {} con el servicio Pedidos: {}", pedidoId, e.toString());
            return false; // ante la duda, no se deja pasar
        }
    }
}
