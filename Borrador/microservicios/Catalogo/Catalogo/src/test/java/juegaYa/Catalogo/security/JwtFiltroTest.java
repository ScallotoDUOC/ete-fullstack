package juegaYa.Catalogo.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Traducción HTTP de las reglas de AutorizadorRutas; Pedidos se reemplaza por un doble que dice quién es dueño de qué. */
class JwtFiltroTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final long ahora = System.currentTimeMillis() / 1000;

    private final List<String> consultas = new ArrayList<>();
    private boolean esDuenio;
    private final JwtFiltro filtro = new JwtFiltro(SECRETO, (pedidoId, auth) -> { consultas.add(pedidoId); return esDuenio; });

    private MockHttpServletResponse res;
    private MockFilterChain chain;

    @BeforeEach
    void preparar() {
        res = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    private String token(String id, String rol) {
        return "Bearer " + jwt.generar(id, rol, "j", ahora, ahora + 3600);
    }

    private MockHttpServletRequest peticion(String metodo, String ruta, String auth) {
        MockHttpServletRequest r = new MockHttpServletRequest(metodo, ruta);
        r.setRequestURI(ruta);
        if (auth != null) r.addHeader("Authorization", auth);
        return r;
    }

    private boolean paso() { return chain.getRequest() != null; }

    @Test
    void lecturaPublicaPasaSinSesion() throws Exception {
        filtro.doFilter(peticion("GET", "/api/catalogo", null), res, chain);
        assertTrue(paso());
        assertFalse(SesionRequest.opcional((HttpServletRequest) chain.getRequest()).isPresent());
    }

    @Test
    @DisplayName("con token válido deja la sesión en la petición")
    void dejaLaSesion() throws Exception {
        filtro.doFilter(peticion("GET", "/api/catalogo", token("5", "CLIENTE")), res, chain);
        assertEquals("5", SesionRequest.de((HttpServletRequest) chain.getRequest()).usuarioId());
    }

    @Test
    void sinSesionLaRutaProtegidaLanza() {
        assertThrows(SesionAusenteException.class, () -> SesionRequest.de(peticion("GET", "/x", null)));
    }

    @Test
    void rechazoEsJsonConElCodigo() throws Exception {
        filtro.doFilter(peticion("POST", "/api/catalogo", null), res, chain);
        assertEquals(401, res.getStatus());
        assertTrue(res.getContentAsString().contains("Debes iniciar sesión"));
        assertFalse(paso());

        res = new MockHttpServletResponse();
        filtro.doFilter(peticion("POST", "/api/catalogo", token("5", "CLIENTE")), res, new MockFilterChain());
        assertEquals(403, res.getStatus());
    }

    @Test
    @DisplayName("el rol sale del token aunque el cliente mande otro en un header")
    void headerFalso() throws Exception {
        MockHttpServletRequest r = peticion("POST", "/api/catalogo", token("5", "CLIENTE"));
        r.addHeader("X-Usuario-Rol", "ADMINISTRADOR");
        filtro.doFilter(r, res, chain);
        assertEquals(403, res.getStatus());
        assertFalse(paso());
    }

    @Test
    @DisplayName("bloquear por un pedido: pasa solo si Pedidos confirma que es del que llama")
    void pedidoAjeno() throws Exception {
        MockHttpServletRequest r = peticion("POST", "/api/catalogo/castillo/bloqueos", token("5", "CLIENTE"));
        r.setParameter("reservaId", "123");
        esDuenio = false;
        filtro.doFilter(r, res, chain);
        assertEquals(403, res.getStatus());
        assertTrue(res.getContentAsString().contains("Ese pedido no es tuyo"));
        assertFalse(paso());
        assertEquals(List.of("123"), consultas);

        MockHttpServletRequest r2 = peticion("POST", "/api/catalogo/castillo/bloqueos", token("5", "CLIENTE"));
        r2.setParameter("reservaId", "123");
        esDuenio = true;
        res = new MockHttpServletResponse();
        chain = new MockFilterChain();
        filtro.doFilter(r2, res, chain);
        assertTrue(paso());
    }

    @Test
    void liberarPorPedidoAjenoYAdmin() throws Exception {
        esDuenio = false;
        filtro.doFilter(peticion("DELETE", "/api/catalogo/bloqueos/reserva/9", token("5", "CLIENTE")), res, chain);
        assertEquals(403, res.getStatus());
        assertEquals(List.of("9"), consultas);

        // el administrador no necesita preguntar a Pedidos
        consultas.clear();
        chain = new MockFilterChain();
        filtro.doFilter(peticion("DELETE", "/api/catalogo/bloqueos/reserva/9", token("1", "ADMINISTRADOR")), new MockHttpServletResponse(), chain);
        assertTrue(paso());
        assertTrue(consultas.isEmpty());
    }
}
