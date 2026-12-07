package juegaYa.Pedidos.security;

/**
 * Decide si una petición entra, y como quién. Es la lógica del filtro JWT sin nada de servlet, para probarla directamente.
 * El filtro (JwtFiltro) solo traduce el resultado a la respuesta HTTP.
 */
public final class AutenticadorJwt {

    public enum Tipo { PUBLICA, AUTENTICADA, RECHAZADA }

    /** Resultado: la sesión solo existe si es AUTENTICADA; el mensaje solo si es RECHAZADA. */
    public record Resultado(Tipo tipo, Sesion sesion, String mensaje) {
        static Resultado publica() { return new Resultado(Tipo.PUBLICA, null, null); }
        static Resultado autenticada(Sesion s) { return new Resultado(Tipo.AUTENTICADA, s, null); }
        static Resultado rechazada(String m) { return new Resultado(Tipo.RECHAZADA, null, m); }
    }

    private final JwtUtil jwt;

    public AutenticadorJwt(JwtUtil jwt) {
        this.jwt = jwt;
    }

    /** Rutas que no llevan sesión: el preflight CORS del navegador y la documentación de la API. */
    public static boolean esRutaPublica(String metodo, String ruta) {
        return "OPTIONS".equals(metodo) || ruta.startsWith("/v3/api-docs") || ruta.startsWith("/swagger-ui");
    }

    /** @param authorization valor del header Authorization (puede ser null). */
    public Resultado evaluar(String metodo, String ruta, String authorization) {
        if (esRutaPublica(metodo, ruta)) return Resultado.publica();
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Resultado.rechazada("Debes iniciar sesión");
        }
        try {
            JwtUtil.Claims claims = jwt.verificar(authorization.substring(7).trim());
            return Resultado.autenticada(new Sesion(claims.sub(), claims.rol()));
        } catch (JwtUtil.JwtException e) {
            return Resultado.rechazada("Sesión inválida o expirada");
        }
    }
}
