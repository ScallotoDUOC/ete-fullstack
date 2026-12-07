package juegaYa.Gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * Guardián de la API: aplica PoliticaAcceso a cada petición antes de enrutarla a un microservicio. Este filtro solo
 * traduce la decisión al mundo reactivo; las reglas están en PoliticaAcceso.
 *
 * <p>A los microservicios les llegan los headers X-Usuario-Id y X-Usuario-Rol ya verificados; los que mande el cliente
 * se borran (son falsificables). Los servicios igual verifican el JWT por su cuenta: estos headers son informativos.
 * El cierre de sesión (revocación) lo comprueba Usuarios al ver /api/auth/*; los demás servicios validan firma y vencimiento.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final PoliticaAcceso politica;

    public JwtAuthFilter(@Value("${jwt.secret}") String secreto) {
        this.politica = new PoliticaAcceso(new JwtUtil(secreto));
    }

    /** Antes de los filtros de enrutamiento (los de ruta tienen orden 0 o mayor). */
    @Override
    public int getOrder() {
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        PoliticaAcceso.Decision d = politica.evaluar(req.getMethod().name(), req.getURI().getPath(),
                nombre -> req.getQueryParams().getFirst(nombre), req.getHeaders().getFirst("Authorization"));
        return switch (d.tipo()) {
            case PUBLICA -> chain.filter(conIdentidad(exchange, null));
            case AUTENTICADA -> chain.filter(conIdentidad(exchange, d.claims()));
            case RECHAZADA -> rechazar(exchange, HttpStatus.valueOf(d.estado()), d.mensaje());
        };
    }

    /** Quita los X-Usuario-* que mande el cliente y pone los verificados del token (si lo hay). */
    private static ServerWebExchange conIdentidad(ServerWebExchange exchange, JwtUtil.Claims claims) {
        ServerHttpRequest nueva = exchange.getRequest().mutate().headers(h -> {
            h.remove("X-Usuario-Id");
            h.remove("X-Usuario-Rol");
            if (claims != null) {
                h.set("X-Usuario-Id", claims.sub());
                h.set("X-Usuario-Rol", claims.rol());
            }
        }).build();
        return exchange.mutate().request(nueva).build();
    }

    private static Mono<Void> rechazar(ServerWebExchange exchange, HttpStatus estado, String mensaje) {
        var resp = exchange.getResponse();
        resp.setStatusCode(estado);
        resp.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"mensaje\":\"" + mensaje + "\"}";
        DataBuffer buf = resp.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return resp.writeWith(Mono.just(buf));
    }
}
