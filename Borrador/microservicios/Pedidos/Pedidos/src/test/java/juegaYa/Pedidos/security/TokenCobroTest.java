package juegaYa.Pedidos.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenCobroTest {

    private static final String SECRETO = "juegaya-cobro-desarrollo-cambialo-en-produccion-2026";
    private final TokenCobro cobro = new TokenCobro(SECRETO);

    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("el token lleva pedido, usuario y monto")
    void datosDelToken() {
        TokenCobro.Datos d = cobro.verificar(cobro.generar(7, 5, 90000));
        assertEquals(7, d.pedidoId());
        assertEquals(5, d.usuarioId());
        assertEquals(90000, d.monto());
    }

    @Test
    @DisplayName("dos tokens del mismo pedido tienen jti distinto (cada uno se puede consumir una sola vez)")
    void jtiUnico() {
        assertNotEquals(cobro.verificar(cobro.generar(7, 5, 100)).jti(), cobro.verificar(cobro.generar(7, 5, 100)).jti());
    }

    @Test
    @DisplayName("el token vive 10 minutos")
    void vida() {
        TokenCobro.Datos d = cobro.verificar(cobro.generar(7, 5, 100));
        long ahora = System.currentTimeMillis() / 1000;
        assertEquals(true, d.exp() > ahora + 590 && d.exp() <= ahora + 600);
    }

    @Test
    @DisplayName("cambiar el monto dentro del token invalida la firma")
    void montoAlterado() {
        String[] p = cobro.generar(7, 5, 90000).split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(p[1]), StandardCharsets.UTF_8).replace("\"monto\":90000", "\"monto\":1");
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(p[0] + "." + b64(payload) + "." + p[2]));
    }

    @Test
    @DisplayName("otro secreto, token vacío o basura se rechazan")
    void rechazos() {
        String ajeno = new TokenCobro("otro-secreto-de-cobro-con-mas-de-32-caracteres").generar(7, 5, 100);
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(ajeno));
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(""));
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(null));
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar("a.b.c"));
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar("basura"));
    }

    @Test
    @DisplayName("un token vencido se rechaza")
    void vencido() {
        long hace20min = System.currentTimeMillis() / 1000 - 1200;
        String viejo = cobro.generar(7, 5, 100, "j1", hace20min);
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(viejo));
    }

    @Test
    @DisplayName("el token de cobro vence a los 600 s exactos según el reloj inyectado")
    void vencimientoConRelojInyectado() {
        java.time.Instant t0 = java.time.Instant.parse("2030-01-15T10:00:00Z");
        TokenCobro emisor = new TokenCobro(SECRETO, java.time.Clock.fixed(t0, java.time.ZoneOffset.UTC));
        String token = emisor.generar(7, 5, 100);
        assertEquals(7, new TokenCobro(SECRETO, java.time.Clock.fixed(t0.plusSeconds(599), java.time.ZoneOffset.UTC)).verificar(token).pedidoId());
        assertThrows(TokenCobro.TokenInvalidoException.class,
                () -> new TokenCobro(SECRETO, java.time.Clock.fixed(t0.plusSeconds(600), java.time.ZoneOffset.UTC)).verificar(token));
    }

    @Test
    @DisplayName("un JWT de sesión no vale como token de cobro, ni al revés")
    void tiposDistintos() {
        String sesion = new JwtUtil(SECRETO).generar("5", "CLIENTE", "j", System.currentTimeMillis() / 1000, System.currentTimeMillis() / 1000 + 600);
        assertThrows(TokenCobro.TokenInvalidoException.class, () -> cobro.verificar(sesion));
        assertThrows(JwtUtil.JwtException.class, () -> new JwtUtil(SECRETO).verificar(cobro.generar(7, 5, 100)));
    }

    @Test
    @DisplayName("el secreto debe tener al menos 32 caracteres")
    void secretoCorto() {
        assertThrows(IllegalArgumentException.class, () -> new TokenCobro("corto"));
    }

    @Test
    @DisplayName("contrato Pedidos-Pagos: el payload de referencia tiene el formato que Pagos espera")
    void formatoDeReferencia() {
        String t = cobro.generar(7, 5, 90000, "ref-jti", 1_700_000_000L);
        String payload = new String(Base64.getUrlDecoder().decode(t.split("\\.")[1]), StandardCharsets.UTF_8);
        assertEquals("{\"typ\":\"cobro\",\"ped\":7,\"usr\":5,\"monto\":90000,\"jti\":\"ref-jti\",\"iat\":1700000000,\"exp\":1700000600}", payload);
    }
}
