package juegaYa.Catalogo.security;

import juegaYa.Catalogo.security.AutorizadorRutas.Decision;
import juegaYa.Catalogo.security.AutorizadorRutas.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Todas las reglas de acceso del Catálogo, sin servlet ni red. */
class AutorizadorRutasTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final AutorizadorRutas aut = new AutorizadorRutas(jwt);
    private final long ahora = System.currentTimeMillis() / 1000;

    private String token(String id, String rol) {
        return "Bearer " + jwt.generar(id, rol, "j", ahora, ahora + 3600);
    }

    private Decision eval(String metodo, String ruta, String auth) {
        return aut.evaluar(metodo, ruta, auth, false, null);
    }

    private static void rechazada(Decision d, int estado, String mensaje) {
        assertEquals(Tipo.RECHAZA, d.tipo());
        assertEquals(estado, d.estado());
        assertEquals(mensaje, d.mensaje());
    }

    @Test
    @DisplayName("rutas públicas: preflight y documentación")
    void publicas() {
        assertEquals(Tipo.PASA, eval("OPTIONS", "/api/catalogo", null).tipo());
        assertEquals(Tipo.PASA, eval("GET", "/v3/api-docs", null).tipo());
        assertEquals(Tipo.PASA, eval("GET", "/swagger-ui/index.html", null).tipo());
    }

    @Test
    @DisplayName("ver el catálogo es público, con o sin token, incluso con un token malo")
    void lecturaPublica() {
        assertEquals(Tipo.PASA, eval("GET", "/api/catalogo", null).tipo());
        assertEquals(Tipo.PASA, eval("GET", "/api/catalogo/castillo", "Bearer abc.def.ghi").tipo());
        Decision conToken = eval("GET", "/api/catalogo", token("5", "CLIENTE"));
        assertEquals(Tipo.PASA, conToken.tipo());
        assertEquals("5", conToken.sesion().usuarioId());
        assertNull(eval("GET", "/api/catalogo", "Bearer abc.def.ghi").sesion());
    }

    @Test
    @DisplayName("incluirInactivos=true: 401 sin token, 403 a un cliente, pasa el administrador")
    void inactivos() {
        rechazada(aut.evaluar("GET", "/api/catalogo", null, true, null), 401, "Debes iniciar sesión");
        rechazada(aut.evaluar("GET", "/api/catalogo", "Bearer mal", true, null), 401, "Sesión inválida o expirada");
        rechazada(aut.evaluar("GET", "/api/catalogo", token("5", "CLIENTE"), true, null), 403, "Solo un administrador puede hacer esto");
        assertEquals(Tipo.PASA, aut.evaluar("GET", "/api/catalogo", token("1", "ADMINISTRADOR"), true, null).tipo());
    }

    @Test
    void escrituraSinTokenOConTokenMalo() {
        rechazada(eval("POST", "/api/catalogo", null), 401, "Debes iniciar sesión");
        rechazada(eval("DELETE", "/api/catalogo/x", "Bearer abc.def.ghi"), 401, "Sesión inválida o expirada");
        rechazada(eval("PUT", "/api/catalogo/x", "Basic abc"), 401, "Debes iniciar sesión");
    }

    @Test
    void clienteNoAdministraJuegos() {
        String c = token("5", "CLIENTE");
        rechazada(eval("POST", "/api/catalogo", c), 403, "Solo un administrador puede hacer esto");
        rechazada(eval("PUT", "/api/catalogo/x", c), 403, "Solo un administrador puede hacer esto");
        rechazada(eval("DELETE", "/api/catalogo/x", c), 403, "Solo un administrador puede hacer esto");
        rechazada(eval("DELETE", "/api/catalogo/x/bloqueos", c), 403, "Solo un administrador puede hacer esto");
    }

    @Test
    void administradorPuedeTodo() {
        String a = token("1", "ADMINISTRADOR");
        for (String[] r : new String[][]{{"POST", "/api/catalogo"}, {"PUT", "/api/catalogo/x"}, {"DELETE", "/api/catalogo/x"},
                {"POST", "/api/catalogo/x/bloqueos"}, {"DELETE", "/api/catalogo/bloqueos/reserva/9"}}) {
            assertEquals(Tipo.PASA, eval(r[0], r[1], a).tipo());
        }
    }

    @Test
    void cualquierUsuarioConSesionDejaResenas() {
        Decision d = eval("POST", "/api/catalogo/castillo/resenas", token("5", "CLIENTE"));
        assertEquals(Tipo.PASA, d.tipo());
        assertEquals("5", d.sesion().usuarioId());
        rechazada(eval("POST", "/api/catalogo/castillo/resenas", null), 401, "Debes iniciar sesión");
    }

    @Test
    @DisplayName("un cliente bloquea o libera solo por un pedido, y hay que comprobar que es suyo")
    void clienteConPedido() {
        String c = token("5", "CLIENTE");
        Decision bloquear = aut.evaluar("POST", "/api/catalogo/castillo/bloqueos", c, false, "123");
        assertEquals(Tipo.VERIFICAR_PEDIDO, bloquear.tipo());
        assertEquals("123", bloquear.pedidoId());
        Decision liberar = eval("DELETE", "/api/catalogo/bloqueos/reserva/77", c);
        assertEquals(Tipo.VERIFICAR_PEDIDO, liberar.tipo());
        assertEquals("77", liberar.pedidoId());
    }

    @Test
    @DisplayName("sin reservaId (o con uno raro) un cliente no puede bloquear: sería un bloqueo manual")
    void clienteSinPedidoValido() {
        String c = token("5", "CLIENTE");
        rechazada(aut.evaluar("POST", "/api/catalogo/castillo/bloqueos", c, false, null), 403, "Solo un administrador puede hacer esto");
        rechazada(aut.evaluar("POST", "/api/catalogo/castillo/bloqueos", c, false, "12abc"), 403, "Solo un administrador puede hacer esto");
        rechazada(aut.evaluar("POST", "/api/catalogo/castillo/bloqueos", c, false, "1234567890"), 403, "Solo un administrador puede hacer esto");
        rechazada(aut.evaluar("POST", "/api/catalogo/castillo/bloqueos", c, false, "../1"), 403, "Solo un administrador puede hacer esto");
        rechazada(eval("DELETE", "/api/catalogo/bloqueos/reserva/abc", c), 403, "Solo un administrador puede hacer esto");
    }
}
