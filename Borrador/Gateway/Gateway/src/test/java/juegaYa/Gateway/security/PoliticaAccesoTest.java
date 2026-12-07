package juegaYa.Gateway.security;

import juegaYa.Gateway.security.PoliticaAcceso.Decision;
import juegaYa.Gateway.security.PoliticaAcceso.Tipo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Todas las reglas de acceso del Gateway, sin WebFlux ni red. */
class PoliticaAccesoTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final PoliticaAcceso politica = new PoliticaAcceso(jwt);
    private final long ahora = System.currentTimeMillis() / 1000;

    private String cliente(String id) { return "Bearer " + jwt.generar(id, "CLIENTE", "j", ahora, ahora + 3600); }
    private String admin() { return "Bearer " + jwt.generar("1", "ADMINISTRADOR", "j", ahora, ahora + 3600); }

    private static UnaryOperator<String> query(String... pares) {
        Map<String, String> m = new java.util.HashMap<>();
        for (int i = 0; i < pares.length; i += 2) m.put(pares[i], pares[i + 1]);
        return m::get;
    }

    private Decision eval(String metodo, String ruta, String auth, String... q) {
        return politica.evaluar(metodo, ruta, query(q), auth);
    }

    private static void rechazada(Decision d, int estado, String mensaje) {
        assertEquals(Tipo.RECHAZADA, d.tipo());
        assertEquals(estado, d.estado());
        assertEquals(mensaje, d.mensaje());
    }

    @Test
    @DisplayName("públicas: preflight, login, registro, catálogo y documentación")
    void publicas() {
        assertEquals(Tipo.PUBLICA, eval("OPTIONS", "/pedidos", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("POST", "/api/auth/login", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("POST", "/api/auth/registro", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/api/catalogo", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/api/catalogo/castillo", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/api/catalogo/disponibles", null, "fecha", "2030-01-01").tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/docs/pedidos/v3/api-docs", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/swagger-ui.html", null).tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/actuator/health", null).tipo());
    }

    @Test
    @DisplayName("login y registro solo son públicos con POST")
    void loginSoloPost() {
        rechazada(eval("GET", "/api/auth/login", null), 401, "Debes iniciar sesión");
        rechazada(eval("GET", "/api/auth/usuarios", null), 401, "Debes iniciar sesión");
    }

    @Test
    void sinTokenOTokenMalo() {
        rechazada(eval("GET", "/pedidos", null), 401, "Debes iniciar sesión");
        rechazada(eval("GET", "/pedidos", "Basic abc"), 401, "Debes iniciar sesión");
        rechazada(eval("GET", "/pedidos", "Bearer abc.def.ghi"), 401, "Sesión inválida o expirada");
        rechazada(eval("GET", "/pedidos", "Bearer " + jwt.generar("5", "CLIENTE", "j", ahora - 7200, ahora - 3600)), 401, "Sesión inválida o expirada");
    }

    @Test
    @DisplayName("un token válido pasa con sus claims")
    void tokenValido() {
        Decision d = eval("GET", "/pedidos/9", cliente("5"));
        assertEquals(Tipo.AUTENTICADA, d.tipo());
        assertEquals("5", d.claims().sub());
        assertEquals("CLIENTE", d.claims().rol());
        assertNull(d.mensaje());
    }

    @Test
    @DisplayName("incluirInactivos=true es del administrador")
    void inactivos() {
        rechazada(eval("GET", "/api/catalogo", null, "incluirInactivos", "true"), 401, "Debes iniciar sesión");
        rechazada(eval("GET", "/api/catalogo", cliente("5"), "incluirInactivos", "TRUE"), 403, PoliticaAcceso.SOLO_ADMIN);
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/api/catalogo", admin(), "incluirInactivos", "true").tipo());
        assertEquals(Tipo.PUBLICA, eval("GET", "/api/catalogo", null, "incluirInactivos", "false").tipo());
    }

    @Test
    void clienteNoAdministraCatalogo() {
        String c = cliente("5");
        rechazada(eval("POST", "/api/catalogo", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("PUT", "/api/catalogo/x", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("DELETE", "/api/catalogo/x", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("DELETE", "/api/catalogo/x/bloqueos", c, "fecha", "2030-01-01"), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("POST", "/api/catalogo/x/bloqueos", c, "fecha", "2030-01-01"), 403, PoliticaAcceso.SOLO_ADMIN);
    }

    @Test
    @DisplayName("bloqueo de una reserva (con reservaId), liberar por pedido y reseñas: un cliente sí; el servicio comprueba el dueño")
    void clienteConReserva() {
        String c = cliente("5");
        assertEquals(Tipo.AUTENTICADA, eval("POST", "/api/catalogo/x/bloqueos", c, "reservaId", "12").tipo());
        assertEquals(Tipo.AUTENTICADA, eval("DELETE", "/api/catalogo/bloqueos/reserva/12", c).tipo());
        assertEquals(Tipo.AUTENTICADA, eval("POST", "/api/catalogo/x/resenas", c).tipo());
    }

    @Test
    void pagosYPedidosDeAdministrador() {
        String c = cliente("5");
        rechazada(eval("PUT", "/pedidos/3/pagado", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("PUT", "/pagos/3/confirmar", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("PUT", "/pagos/3/reembolsar", c), 403, PoliticaAcceso.SOLO_ADMIN);
        rechazada(eval("GET", "/pagos/pedido/3", c), 403, PoliticaAcceso.SOLO_ADMIN);
        String a = admin();
        for (String[] r : new String[][]{{"PUT", "/pedidos/3/pagado"}, {"PUT", "/pagos/3/confirmar"}, {"PUT", "/pagos/3/reembolsar"}, {"GET", "/pagos/pedido/3"},
                {"POST", "/api/catalogo"}, {"DELETE", "/api/catalogo/x"}}) {
            assertEquals(Tipo.AUTENTICADA, eval(r[0], r[1], a).tipo(), r[0] + " " + r[1]);
        }
    }

    @Test
    @DisplayName("un cliente puede pagar y ver el estado de sus pedidos")
    void clientePaga() {
        String c = cliente("5");
        assertEquals(Tipo.AUTENTICADA, eval("POST", "/pagos", c).tipo());
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/pagos/pedido/3/estado", c).tipo());
        assertEquals(Tipo.AUTENTICADA, eval("POST", "/pedidos/3/token-cobro", c).tipo());
    }

    @Test
    @DisplayName("un cliente solo pide SUS pedidos por usuarioId; el administrador pide los de cualquiera")
    void usuarioIdDeOtro() {
        rechazada(eval("GET", "/pedidos", cliente("5"), "usuarioId", "6"), 403, "No puedes acceder a los datos de otro usuario");
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/pedidos", cliente("5"), "usuarioId", "5").tipo());
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/pedidos", admin(), "usuarioId", "6").tipo());
        // la regla es solo para /pedidos: en otra ruta el parámetro no tiene ese significado
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/pagos", cliente("5"), "usuarioId", "6").tipo());
    }

    @Test
    @DisplayName("la lista de usuarios exige sesión (el rol lo comprueba Usuarios)")
    void usuarios() {
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/api/auth/usuarios", cliente("5")).tipo());
        assertEquals(Tipo.AUTENTICADA, eval("GET", "/api/auth/me", cliente("5")).tipo());
    }
}
