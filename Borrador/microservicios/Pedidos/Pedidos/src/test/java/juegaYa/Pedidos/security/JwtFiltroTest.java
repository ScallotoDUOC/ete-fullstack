package juegaYa.Pedidos.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** El filtro que protege cada ruta de Pedidos aunque se llame directo al puerto 8081 (traducción HTTP). */
class JwtFiltroTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtFiltro filtro = new JwtFiltro(SECRETO);
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final long ahora = System.currentTimeMillis() / 1000;

    private MockHttpServletRequest req;
    private MockHttpServletResponse res;
    private MockFilterChain chain;

    @BeforeEach
    void preparar() {
        req = new MockHttpServletRequest("GET", "/pedidos");
        res = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    private boolean paso() { return chain.getRequest() != null; }

    @Test
    @DisplayName("sin token responde 401 con JSON y no llega al controlador")
    void sinToken() throws Exception {
        filtro.doFilter(req, res, chain);
        assertEquals(401, res.getStatus());
        assertTrue(res.getContentAsString().contains("Debes iniciar sesión"));
        assertTrue(!paso());
    }

    @Test
    @DisplayName("los headers X-Usuario-* ya no dan acceso")
    void headersFalsos() throws Exception {
        req.addHeader("X-Usuario-Rol", "ADMINISTRADOR");
        req.addHeader("X-Usuario-Id", "1");
        filtro.doFilter(req, res, chain);
        assertEquals(401, res.getStatus());
        assertTrue(!paso());
    }

    @Test
    @DisplayName("un token inventado responde 401")
    void tokenFalso() throws Exception {
        req.addHeader("Authorization", "Bearer abc.def.ghi");
        filtro.doFilter(req, res, chain);
        assertEquals(401, res.getStatus());
        assertTrue(!paso());
    }

    @Test
    @DisplayName("un token válido pasa y deja la sesión en el request")
    void tokenValido() throws Exception {
        req.addHeader("Authorization", "Bearer " + jwt.generar("5", "CLIENTE", "j", ahora, ahora + 3600));
        filtro.doFilter(req, res, chain);
        assertTrue(paso());
        Sesion s = SesionRequest.de((HttpServletRequest) chain.getRequest());
        assertEquals("5", s.usuarioId());
    }

    @Test
    @DisplayName("el rol sale del token aunque el cliente mande otro en un header")
    void rolDelToken() throws Exception {
        req.addHeader("Authorization", "Bearer " + jwt.generar("5", "CLIENTE", "j", ahora, ahora + 3600));
        req.addHeader("X-Usuario-Rol", "ADMINISTRADOR");
        filtro.doFilter(req, res, chain);
        assertTrue(!SesionRequest.de((HttpServletRequest) chain.getRequest()).esAdmin());
    }

    @Test
    @DisplayName("las peticiones OPTIONS (CORS) pasan sin token y sin sesión")
    void options() throws Exception {
        req = new MockHttpServletRequest("OPTIONS", "/pedidos");
        filtro.doFilter(req, res, chain);
        assertTrue(paso());
        assertNull(req.getAttribute(JwtFiltro.ATRIBUTO_SESION));
    }

    @Test
    @DisplayName("sin sesión verificada nunca se asume 'permitido': SesionRequest lanza SesionAusente")
    void sinSesionVerificada() {
        assertThrows(SesionAusenteException.class, () -> SesionRequest.de(new MockHttpServletRequest()));
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setAttribute(JwtFiltro.ATRIBUTO_SESION, new Sesion("5", "CLIENTE"));
        assertNotNull(SesionRequest.de(r));
    }
}
