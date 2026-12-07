package juegaYa.Pedidos.infrastructure.catalogo;

import juegaYa.Pedidos.application.port.CatalogoPort;
import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adaptador HTTP del Catálogo (GET público). El precio de un juego NUNCA se toma de lo que mande el navegador:
 * con Postman alguien podría reservar un juego de $90.000 enviando precioHora = 1.
 * La conversión de la respuesta (extraer el precio, aplicar la regla de precio por hora) está en {@link #interpretar}
 * y {@link #precioHora}, separadas del acceso a la red para poder probarlas sin servidor.
 */
@Component
public class CatalogoHttpClient implements CatalogoPort {

    private static final Logger log = LoggerFactory.getLogger(CatalogoHttpClient.class);
    private static final Pattern PRECIO = Pattern.compile("\"precioJornada\"\\s*:\\s*(\\d+)");
    private static final Pattern ACTIVO = Pattern.compile("\"activo\"\\s*:\\s*(true|false)");

    private final String url;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public CatalogoHttpClient(@Value("${catalogo.url:http://localhost:8083}") String url) {
        this.url = url;
    }

    /** Mismo cálculo que el frontend: jornada de 6 h, redondeado a la centena, mínimo $100. */
    public static int precioHora(int precioJornada) {
        return (int) Math.max(100, Math.round(precioJornada / 6.0 / 100.0) * 100);
    }

    /**
     * Convierte la respuesta del Catálogo en precio por hora.
     * @throws IllegalArgumentException si el juego no existe (404) o está inactivo
     * @throws ServicioNoDisponibleException si el Catálogo respondió otra cosa que un juego válido
     */
    static int interpretar(String juegoId, int estado, String cuerpo) {
        if (estado == 404) throw new IllegalArgumentException("El juego " + juegoId + " no existe");
        if (estado != 200) throw new ServicioNoDisponibleException("El catálogo respondió " + estado);
        Matcher p = PRECIO.matcher(cuerpo);
        Matcher a = ACTIVO.matcher(cuerpo);
        if (!p.find()) throw new ServicioNoDisponibleException("Respuesta inesperada del catálogo");
        if (a.find() && a.group(1).equals("false")) throw new IllegalArgumentException("El juego " + juegoId + " no está disponible");
        return precioHora(Integer.parseInt(p.group(1)));
    }

    @Override
    public int precioHoraDe(String juegoId) {
        try {
            HttpRequest r = HttpRequest.newBuilder(URI.create(url + "/api/catalogo/" + URLEncoder.encode(juegoId, StandardCharsets.UTF_8)))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
            return interpretar(juegoId, resp.statusCode(), resp.body());
        } catch (IllegalArgumentException | ServicioNoDisponibleException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // se respeta la interrupción del hilo antes de informar el fallo
            throw new ServicioNoDisponibleException("No se pudo consultar el catálogo, intenta de nuevo en un momento");
        } catch (Exception e) {
            log.error("No se pudo consultar el catálogo: {}", e.toString());
            throw new ServicioNoDisponibleException("No se pudo consultar el catálogo, intenta de nuevo en un momento");
        }
    }
}
