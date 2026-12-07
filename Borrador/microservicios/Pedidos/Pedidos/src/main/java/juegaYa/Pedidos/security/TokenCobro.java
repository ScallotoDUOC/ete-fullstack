package juegaYa.Pedidos.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Token de cobro": un JWT corto (10 min) que EMITE Pedidos cuando un pedido queda pendiente de pago y que Pagos EXIGE
 * para iniciar el pago. Lleva firmados el pedido, el usuario dueño y el monto. Así nadie puede, con Postman, pagar otro
 * pedido, pagar a nombre de otro ni cambiar el monto: el monto sale del token, no del cuerpo de la petición.
 *
 * <p>Se firma con un secreto distinto (cobro.secret) que solo conocen Pedidos y Pagos, y lleva typ="cobro", de modo que
 * no sirve como token de sesión. Cada token tiene un jti único: Pagos lo consume al iniciar el pago, así que un mismo
 * token no puede usarse dos veces (anti-repetición).
 */
public final class TokenCobro {

    public static final class TokenInvalidoException extends RuntimeException {
        public TokenInvalidoException(String m) { super(m); }
    }

    public record Datos(int pedidoId, int usuarioId, int monto, String jti, long exp) { }

    public static final long VIDA_SEGUNDOS = 600;
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private final byte[] secreto;
    private final Clock reloj;

    public TokenCobro(String secreto) {
        this(secreto, Clock.systemUTC());
    }

    /** El reloj se inyecta para probar la expiración sin esperar (en producción es el reloj del sistema). */
    public TokenCobro(String secreto, Clock reloj) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalArgumentException("cobro.secret debe tener al menos 32 caracteres");
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.reloj = reloj;
    }

    public String generar(int pedidoId, int usuarioId, int monto) {
        return generar(pedidoId, usuarioId, monto, UUID.randomUUID().toString(), reloj.instant().getEpochSecond());
    }

    /** Variante con jti y hora explícitos: la usan las pruebas (token de referencia reproducible). */
    public String generar(int pedidoId, int usuarioId, int monto, String jti, long ahoraSegundos) {
        String payload = "{\"typ\":\"cobro\",\"ped\":" + pedidoId + ",\"usr\":" + usuarioId + ",\"monto\":" + monto
                + ",\"jti\":\"" + jti + "\",\"iat\":" + ahoraSegundos + ",\"exp\":" + (ahoraSegundos + VIDA_SEGUNDOS) + "}";
        String cuerpo = B64.encodeToString(HEADER.getBytes(StandardCharsets.UTF_8)) + "."
                + B64.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return cuerpo + "." + B64.encodeToString(firmar(cuerpo));
    }

    public Datos verificar(String token) {
        if (token == null || token.isBlank()) throw new TokenInvalidoException("Falta el token de cobro");
        String[] p = token.split("\\.", -1);
        if (p.length != 3) throw new TokenInvalidoException("Token de cobro mal formado");
        String payload;
        try {
            byte[] firma = B64D.decode(p[2]);
            if (!MessageDigest.isEqual(firmar(p[0] + "." + p[1]), firma)) throw new TokenInvalidoException("Token de cobro inválido");
            payload = new String(B64D.decode(p[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new TokenInvalidoException("Token de cobro mal formado");
        }
        if (!"cobro".equals(texto(payload, "typ"))) throw new TokenInvalidoException("No es un token de cobro");
        long exp = numero(payload, "exp");
        if (exp == 0 || reloj.instant().getEpochSecond() >= exp)
            throw new TokenInvalidoException("El token de cobro expiró; vuelve a confirmar el pedido");
        String jti = texto(payload, "jti");
        if (jti == null || jti.isBlank()) throw new TokenInvalidoException("Token de cobro incompleto");
        return new Datos((int) numero(payload, "ped"), (int) numero(payload, "usr"), (int) numero(payload, "monto"), jti, exp);
    }

    private byte[] firmar(String datos) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return mac.doFinal(datos.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }

    private static String texto(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static long numero(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\"\\s*:\\s*(\\d+)").matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : 0;
    }
}
