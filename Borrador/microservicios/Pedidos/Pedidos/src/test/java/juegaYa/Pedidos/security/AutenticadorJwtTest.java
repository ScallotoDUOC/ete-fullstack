package juegaYa.Pedidos.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La decisión del filtro JWT, sin servlet. */
class AutenticadorJwtTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final AutenticadorJwt auth = new AutenticadorJwt(jwt);
    private final long ahora = System.currentTimeMillis() / 1000;

    @Test
    @DisplayName("sin token se rechaza con 'Debes iniciar sesión'")
    void sinToken() {
        var r = auth.evaluar("GET", "/pedidos", null);
        assertEquals(AutenticadorJwt.Tipo.RECHAZADA, r.tipo());
        assertEquals("Debes iniciar sesión", r.mensaje());
        assertNull(r.sesion());
    }

    @Test
    @DisplayName("un esquema que no es Bearer (p. ej. Basic o headers X-Usuario-*) no da acceso")
    void esquemaIncorrecto() {
        assertEquals(AutenticadorJwt.Tipo.RECHAZADA, auth.evaluar("GET", "/pedidos", "Basic abc").tipo());
    }

    @Test
    @DisplayName("un token inventado o vencido se rechaza con 'Sesión inválida o expirada'")
    void tokenMalo() {
        var falso = auth.evaluar("GET", "/pedidos", "Bearer eyJhbGciOiJub25lIn0.eyJzdWIiOiIxIn0.");
        assertEquals("Sesión inválida o expirada", falso.mensaje());
        String vencido = jwt.generar("5", "CLIENTE", "j", ahora - 7200, ahora - 3600);
        assertEquals(AutenticadorJwt.Tipo.RECHAZADA, auth.evaluar("GET", "/pedidos", "Bearer " + vencido).tipo());
    }

    @Test
    @DisplayName("un token válido autentica y entrega la sesión con el rol DEL TOKEN")
    void tokenValido() {
        String t = jwt.generar("5", "CLIENTE", "j", ahora, ahora + 3600);
        var r = auth.evaluar("GET", "/pedidos", "Bearer " + t);
        assertEquals(AutenticadorJwt.Tipo.AUTENTICADA, r.tipo());
        assertEquals("5", r.sesion().usuarioId());
        assertEquals("CLIENTE", r.sesion().rol());
    }

    @Test
    @DisplayName("el preflight CORS y la documentación de la API no piden token")
    void rutasPublicas() {
        assertEquals(AutenticadorJwt.Tipo.PUBLICA, auth.evaluar("OPTIONS", "/pedidos", null).tipo());
        assertEquals(AutenticadorJwt.Tipo.PUBLICA, auth.evaluar("GET", "/v3/api-docs", null).tipo());
        assertEquals(AutenticadorJwt.Tipo.PUBLICA, auth.evaluar("GET", "/swagger-ui/index.html", null).tipo());
        assertTrue(AutenticadorJwt.esRutaPublica("OPTIONS", "/x"));
        assertFalse(AutenticadorJwt.esRutaPublica("GET", "/pedidos"));
    }
}
