package juegaYa.Pedidos.security;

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
 * Guardia propia del microservicio: aunque alguien llame directo al puerto (Postman, curl) sin pasar por el gateway,
 * necesita un JWT válido. El rol sale del token, no de ningún header.
 * La decisión la toma AutenticadorJwt; este filtro solo la aplica a la petición HTTP.
 */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    /** Atributo de la petición donde queda la Sesion para los controladores. */
    public static final String ATRIBUTO_SESION = "juegaya.sesion";

    private static final Logger log = LoggerFactory.getLogger(JwtFiltro.class);
    private final AutenticadorJwt autenticador;

    public JwtFiltro(@Value("${jwt.secret}") String secreto) {
        this.autenticador = new AutenticadorJwt(new JwtUtil(secreto));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        AutenticadorJwt.Resultado r = autenticador.evaluar(req.getMethod(), req.getRequestURI(), req.getHeader("Authorization"));
        switch (r.tipo()) {
            case PUBLICA -> chain.doFilter(req, res);
            case AUTENTICADA -> {
                req.setAttribute(ATRIBUTO_SESION, r.sesion());
                chain.doFilter(req, res);
            }
            case RECHAZADA -> {
                log.warn("Petición rechazada en {} {}: {}", req.getMethod(), req.getRequestURI(), r.mensaje());
                res.setStatus(401);
                res.setContentType("application/json;charset=UTF-8");
                res.getOutputStream().write(("{\"mensaje\":\"" + r.mensaje() + "\"}").getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
