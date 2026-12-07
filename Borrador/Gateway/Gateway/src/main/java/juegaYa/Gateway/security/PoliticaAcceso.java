package juegaYa.Gateway.security;

import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas de acceso del Gateway sin nada de WebFlux, para probarlas directamente; JwtAuthFilter solo las aplica.
 * Es la PRIMERA barrera: cada microservicio vuelve a verificar el token por su cuenta (defensa en profundidad).
 * <ul>
 *   <li>Públicas: login, registro, ver el catálogo y la documentación.</li>
 *   <li>Solo administrador: crear/editar/borrar juegos, bloqueos manuales, marcar un pedido pagado, confirmar/reembolsar
 *       pagos, ver el detalle de un pago y pedir juegos inactivos.</li>
 *   <li>Todo lo demás exige estar logueado, y un cliente solo puede pedir SUS pedidos ({@code usuarioId} = sub del token).</li>
 * </ul>
 */
public final class PoliticaAcceso {

    public enum Tipo { PUBLICA, AUTENTICADA, RECHAZADA }

    /** Resultado: {@code claims} solo si AUTENTICADA; {@code estado} y {@code mensaje} solo si RECHAZADA. */
    public record Decision(Tipo tipo, JwtUtil.Claims claims, int estado, String mensaje) {
        static Decision publica() { return new Decision(Tipo.PUBLICA, null, 0, null); }
        static Decision autenticada(JwtUtil.Claims c) { return new Decision(Tipo.AUTENTICADA, c, 0, null); }
        static Decision rechazada(int estado, String mensaje) { return new Decision(Tipo.RECHAZADA, null, estado, mensaje); }
    }

    static final String SOLO_ADMIN = "Solo un administrador puede hacer esto";

    private static final Pattern CATALOGO_ID = Pattern.compile("^/api/catalogo/[^/]+$");
    private static final Pattern CATALOGO_BLOQUEOS = Pattern.compile("^/api/catalogo/[^/]+/bloqueos$");
    private static final Pattern PEDIDO_PAGADO = Pattern.compile("^/pedidos/[^/]+/pagado$");
    private static final Pattern PAGO_ADMIN = Pattern.compile("^/pagos/[^/]+/(confirmar|reembolsar)$");
    /** Detalle completo de un pago (incluye los datos del comprobante): solo administrador. */
    private static final Pattern PAGO_DETALLE = Pattern.compile("^/pagos/pedido/[^/]+$");
    private static final Pattern PUBLICA_DOCS = Pattern.compile("^/(docs/.*|v3/api-docs.*|swagger-ui.*|webjars/.*|actuator/health.*)$");

    private final JwtUtil jwt;

    public PoliticaAcceso(JwtUtil jwt) {
        this.jwt = jwt;
    }

    /**
     * @param metodo        método HTTP ("GET", "POST"...)
     * @param ruta          ruta sin query string
     * @param parametro     lee un parámetro de la URL (devuelve null si no viene)
     * @param authorization valor del header Authorization (puede ser null)
     */
    public Decision evaluar(String metodo, String ruta, UnaryOperator<String> parametro, String authorization) {
        // el preflight de CORS no lleva token
        if ("OPTIONS".equals(metodo)) return Decision.publica();

        boolean catalogoLectura = "GET".equals(metodo) && ruta.startsWith("/api/catalogo");
        boolean pideInactivos = "true".equalsIgnoreCase(parametro.apply("incluirInactivos"));
        boolean publica = PUBLICA_DOCS.matcher(ruta).matches()
                || ("POST".equals(metodo) && (ruta.equals("/api/auth/login") || ruta.equals("/api/auth/registro")))
                || (catalogoLectura && !pideInactivos);
        if (publica) return Decision.publica();

        if (authorization == null || !authorization.startsWith("Bearer ")) return Decision.rechazada(401, "Debes iniciar sesión");
        JwtUtil.Claims claims;
        try {
            claims = jwt.verificar(authorization.substring(7).trim());
        } catch (JwtUtil.JwtException e) {
            return Decision.rechazada(401, "Sesión inválida o expirada");
        }

        if (!claims.esAdmin()) {
            if (esSoloAdmin(metodo, ruta, parametro) || (catalogoLectura && pideInactivos)) {
                return Decision.rechazada(403, SOLO_ADMIN);
            }
            String usuarioId = parametro.apply("usuarioId");
            if (usuarioId != null && ruta.startsWith("/pedidos") && !usuarioId.equals(claims.sub())) {
                return Decision.rechazada(403, "No puedes acceder a los datos de otro usuario");
            }
        }
        return Decision.autenticada(claims);
    }

    private static boolean esSoloAdmin(String m, String ruta, UnaryOperator<String> parametro) {
        if ("POST".equals(m) && ruta.equals("/api/catalogo")) return true;
        if (("PUT".equals(m) || "DELETE".equals(m)) && CATALOGO_ID.matcher(ruta).matches()) return true;
        if (CATALOGO_BLOQUEOS.matcher(ruta).matches()) {
            if ("DELETE".equals(m)) return true;
            // un bloqueo manual (sin reservaId) es del administrador; el que genera la reserva de un cliente lleva reservaId
            if ("POST".equals(m)) return parametro.apply("reservaId") == null;
        }
        if ("PUT".equals(m) && PEDIDO_PAGADO.matcher(ruta).matches()) return true;
        if ("GET".equals(m) && PAGO_DETALLE.matcher(ruta).matches()) return true;
        return "PUT".equals(m) && PAGO_ADMIN.matcher(ruta).matches();
    }
}
