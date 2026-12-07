package juegaYa.Catalogo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Guardia propia del Catálogo: aunque alguien llame directo al puerto 8083 sin pasar por el gateway, las rutas que no son
 * públicas exigen un JWT válido. La decisión la toma AutorizadorRutas; este filtro solo la aplica a la petición HTTP.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    /** Atributo de la petición donde queda la Sesion para los controladores. */
    public static final String ATRIBUTO_SESION = "juegaya.sesion";

    private static final Logger log = LoggerFactory.getLogger(JwtFiltro.class);

    private final AutorizadorRutas autorizador;
    private final VerificadorDuenioPedido pedidos;

    public JwtFiltro(@Value("${jwt.secret}") String secreto, VerificadorDuenioPedido pedidos) {
        this.autorizador = new AutorizadorRutas(new JwtUtil(secreto));
        this.pedidos = pedidos;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String authorization = req.getHeader("Authorization");
        AutorizadorRutas.Decision d = autorizador.evaluar(req.getMethod(), req.getRequestURI(), authorization,
                "true".equalsIgnoreCase(req.getParameter("incluirInactivos")), req.getParameter("reservaId"));

        switch (d.tipo()) {
            case PASA -> continuar(req, res, chain, d.sesion());
            case RECHAZA -> rechazar(req, res, d.estado(), d.mensaje());
            case VERIFICAR_PEDIDO -> {
                if (pedidos.esDeQuienLlama(d.pedidoId(), authorization)) {
                    continuar(req, res, chain, d.sesion());
                } else {
                    rechazar(req, res, 403, "Ese pedido no es tuyo");
                }
            }
        }
    }

    private static void continuar(HttpServletRequest req, HttpServletResponse res, FilterChain chain, Sesion sesion)
            throws IOException, ServletException {
        if (sesion != null) req.setAttribute(ATRIBUTO_SESION, sesion);
        chain.doFilter(req, res);
    }

    private static void rechazar(HttpServletRequest req, HttpServletResponse res, int estado, String mensaje) throws IOException {
        log.warn("Petición rechazada en {} {}: {}", req.getMethod(), req.getRequestURI(), mensaje);
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.getOutputStream().write(("{\"mensaje\":\"" + mensaje + "\"}").getBytes(StandardCharsets.UTF_8));
    }
}
