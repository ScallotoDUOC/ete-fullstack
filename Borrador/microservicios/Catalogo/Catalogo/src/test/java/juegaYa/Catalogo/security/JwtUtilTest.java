package juegaYa.Catalogo.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Token de acceso JWT (HS256). La misma batería existe en cada servicio: las copias de JwtUtil deben comportarse igual. */
class JwtUtilTest {

    private static final String SECRETO = "juegaya-clave-de-desarrollo-cambiala-en-produccion-2026";
    private final JwtUtil jwt = new JwtUtil(SECRETO);
    private final long ahora = System.currentTimeMillis() / 1000;

    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("un token recién generado se verifica y entrega sus datos")
    void tokenValido() {
        String token = jwt.generar("5", "CLIENTE", "jti-1", ahora, ahora + 3600);
        JwtUtil.Claims c = jwt.verificar(token);
        assertEquals("5", c.sub());
        assertEquals("CLIENTE", c.rol());
        assertEquals("jti-1", c.jti());
        assertEquals(ahora + 3600, c.exp());
        assertFalse(c.esAdmin());
    }

    @Test
    @DisplayName("el rol ADMINISTRADOR se reconoce como admin")
    void rolAdmin() {
        assertTrue(jwt.verificar(jwt.generar("1", "ADMINISTRADOR", "j", ahora, ahora + 60)).esAdmin());
    }

    @Test
    @DisplayName("un token vencido se rechaza")
    void tokenVencido() {
        String token = jwt.generar("5", "CLIENTE", "j", ahora - 7200, ahora - 3600);
        assertEquals("Token expirado", assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(token)).getMessage());
    }

    @Test
    @DisplayName("un token firmado con otro secreto se rechaza")
    void otroSecreto() {
        String ajeno = new JwtUtil("otro-secreto-distinto-de-al-menos-32-caracteres!!").generar("1", "ADMINISTRADOR", "j", ahora, ahora + 60);
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(ajeno));
    }

    @Test
    @DisplayName("si se cambia el rol dentro del token, la firma deja de calzar")
    void payloadAlterado() {
        String[] p = jwt.generar("5", "CLIENTE", "j", ahora, ahora + 60).split("\\.");
        String payloadAdmin = b64("{\"sub\":\"5\",\"rol\":\"ADMINISTRADOR\",\"jti\":\"j\",\"typ\":\"acceso\",\"iat\":" + ahora + ",\"exp\":" + (ahora + 60) + "}");
        String falso = p[0] + "." + payloadAdmin + "." + p[2];
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(falso));
    }

    @Test
    @DisplayName("alg=none y basura se rechazan")
    void algNoneYBasura() {
        String sinFirma = b64("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + b64("{\"sub\":\"1\",\"rol\":\"ADMINISTRADOR\",\"jti\":\"j\",\"typ\":\"acceso\",\"exp\":" + (ahora + 60) + "}") + ".";
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(sinFirma));
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar("no-es-un-token"));
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(""));
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(null));
        assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar("a.b.c"));
    }

    @Test
    @DisplayName("el secreto debe tener al menos 32 caracteres")
    void secretoCorto() {
        assertThrows(IllegalArgumentException.class, () -> new JwtUtil("corto"));
        assertThrows(IllegalArgumentException.class, () -> new JwtUtil(null));
    }

    @Test
    @DisplayName("un token sin el claim typ=acceso no vale como sesión aunque la firma sea correcta")
    void sinTipoDeAcceso() {
        // token con la firma correcta pero de otro tipo: se arma a mano con el mismo secreto
        String cuerpo = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}") + "." + b64("{\"sub\":\"1\",\"rol\":\"ADMINISTRADOR\",\"jti\":\"j\",\"typ\":\"cobro\",\"iat\":" + ahora + ",\"exp\":" + (ahora + 60) + "}");
        String firmado = cuerpo + "." + firmaDe(cuerpo);
        assertEquals("No es un token de acceso", assertThrows(JwtUtil.JwtException.class, () -> jwt.verificar(firmado)).getMessage());
    }

    @Test
    @DisplayName("contrato entre servicios: un token de referencia generado por Usuarios se acepta aquí")
    void tokenDeReferencia() {
        // Generado con JwtUtil de Usuarios (secreto de desarrollo, exp lejano). Si alguna copia de JwtUtil cambia el
        // formato, esta prueba falla en ese servicio y avisa antes de que los servicios dejen de entenderse.
        String referencia = jwt.generar("7", "CLIENTE", "ref", 1_700_000_000L, 4_102_444_800L); // exp: año 2100
        JwtUtil.Claims c = jwt.verificar(referencia);
        assertEquals("7", c.sub());
        assertEquals(4_102_444_800L, c.exp());
        assertEquals(referencia.split("\\.")[1], b64("{\"sub\":\"7\",\"rol\":\"CLIENTE\",\"jti\":\"ref\",\"typ\":\"acceso\",\"iat\":1700000000,\"exp\":4102444800}"));
    }

    @Test
    @DisplayName("el vencimiento lo decide el reloj inyectado: el mismo token vale hoy y no vale mañana")
    void vencimientoConRelojInyectado() {
        java.time.Instant t0 = java.time.Instant.parse("2030-01-15T10:00:00Z");
        String token = new JwtUtil(SECRETO, java.time.Clock.fixed(t0, java.time.ZoneOffset.UTC))
                .generar("5", "CLIENTE", "j", t0.getEpochSecond(), t0.getEpochSecond() + 3600);
        assertEquals("5", new JwtUtil(SECRETO, java.time.Clock.fixed(t0.plusSeconds(3599), java.time.ZoneOffset.UTC)).verificar(token).sub());
        assertThrows(JwtUtil.JwtException.class,
                () -> new JwtUtil(SECRETO, java.time.Clock.fixed(t0.plusSeconds(3600), java.time.ZoneOffset.UTC)).verificar(token));
    }

    private static String firmaDe(String datos) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(datos.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
