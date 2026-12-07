package juegaYa.Catalogo.security;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas de acceso del Catálogo, sin nada de servlet para poder probarlas directamente. JwtFiltro solo las aplica.
 * <ul>
 *   <li>Ver el catálogo (GET) es público; pedir juegos inactivos ({@code incluirInactivos=true}) es del administrador.</li>
 *   <li>Reseñas: cualquier usuario con sesión.</li>
 *   <li>Crear/editar/borrar juegos y bloqueos manuales: solo administrador.</li>
 *   <li>Bloquear o liberar por un pedido: un cliente solo si ESE pedido es suyo (se comprueba con Pedidos,
 *       así nadie libera ni bloquea con el número de pedido de otro cliente).</li>
 * </ul>
 */
public final class AutorizadorRutas {

    public enum Tipo { PASA, RECHAZA, VERIFICAR_PEDIDO }

    /** Resultado. {@code sesion} solo si el token era válido; {@code estado}/{@code mensaje} si RECHAZA; {@code pedidoId} si VERIFICAR_PEDIDO. */
    public record Decision(Tipo tipo, Sesion sesion, int estado, String mensaje, String pedidoId) {
        static Decision pasa(Sesion s) { return new Decision(Tipo.PASA, s, 0, null, null); }
        static Decision rechaza(int estado, String mensaje) { return new Decision(Tipo.RECHAZA, null, estado, mensaje, null); }
        static Decision verificarPedido(Sesion s, String pedidoId) { return new Decision(Tipo.VERIFICAR_PEDIDO, s, 0, null, pedidoId); }
    }

    private static final Pattern BLOQUEOS = Pattern.compile("^/api/catalogo/[^/]+/bloqueos$");
    private static final Pattern LIBERAR = Pattern.compile("^/api/catalogo/bloqueos/reserva/(\\d+)$");
    private static final Pattern ID_DE_PEDIDO = Pattern.compile("\\d{1,9}");

    private final JwtUtil jwt;

    public AutorizadorRutas(JwtUtil jwt) {
        this.jwt = jwt;
    }

    /** Rutas sin sesión: el preflight CORS del navegador y la documentación de la API. */
    public static boolean esRutaPublica(String metodo, String ruta) {
        return "OPTIONS".equals(metodo) || ruta.startsWith("/v3/api-docs") || ruta.startsWith("/swagger-ui");
    }

    /**
     * @param authorization header Authorization (puede ser null)
     * @param pideInactivos valor de {@code incluirInactivos=true} en la URL
     * @param reservaIdParam parámetro {@code reservaId} de la URL (para POST .../bloqueos), puede ser null
     */
    public Decision evaluar(String metodo, String ruta, String authorization, boolean pideInactivos, String reservaIdParam) {
        if (esRutaPublica(metodo, ruta)) return Decision.pasa(null);

        boolean lecturaPublica = "GET".equals(metodo) && !pideInactivos;
        Sesion sesion = null;
        boolean esAdmin = false;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                JwtUtil.Claims claims = jwt.verificar(authorization.substring(7).trim());
                sesion = new Sesion(claims.sub(), claims.rol());
                esAdmin = claims.esAdmin();
            } catch (JwtUtil.JwtException e) {
                // en una lectura pública un token malo no estorba; en cualquier otra ruta es un 401
                if (!lecturaPublica) return Decision.rechaza(401, "Sesión inválida o expirada");
            }
        }
        if (lecturaPublica) return Decision.pasa(sesion);
        if (sesion == null) return Decision.rechaza(401, "Debes iniciar sesión");
        if (esAdmin) return Decision.pasa(sesion);

        // ---- a partir de aquí es un cliente (no administrador) ----
        if ("POST".equals(metodo) && ruta.endsWith("/resenas")) return Decision.pasa(sesion);

        String reservaId = null;
        if ("POST".equals(metodo) && BLOQUEOS.matcher(ruta).matches()) reservaId = reservaIdParam;
        Matcher liberar = LIBERAR.matcher(ruta);
        if ("DELETE".equals(metodo) && liberar.matches()) reservaId = liberar.group(1);

        if (reservaId == null || !ID_DE_PEDIDO.matcher(reservaId).matches()) {
            return Decision.rechaza(403, "Solo un administrador puede hacer esto");
        }
        return Decision.verificarPedido(sesion, reservaId);
    }
}
