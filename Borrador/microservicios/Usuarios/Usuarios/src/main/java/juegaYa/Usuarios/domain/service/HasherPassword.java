package juegaYa.Usuarios.domain.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria, solo con clases del JDK (sin librerías extra).
 * Formato guardado: {@code iteraciones:sal:hash} (sal y hash en Base64). Como las iteraciones viajan dentro del valor
 * guardado, se pueden subir en el futuro sin invalidar las contraseñas existentes. Si más adelante se adopta BCrypt,
 * basta cambiar esta clase.
 */
public final class HasherPassword {

    /** Iteraciones recomendadas para producción (las pruebas usan menos para ir rápido). */
    public static final int ITERACIONES_POR_DEFECTO = 120_000;
    private static final int LARGO_SAL_BYTES = 16;
    private static final int LARGO_HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final int iteraciones;

    public HasherPassword(int iteraciones) {
        if (iteraciones < 1) throw new IllegalArgumentException("Las iteraciones deben ser positivas");
        this.iteraciones = iteraciones;
    }

    /** Genera el valor que se guarda en Usuario.password. Cada llamada usa una sal nueva. */
    public String hashear(String passwordPlano) {
        if (passwordPlano == null || passwordPlano.isEmpty()) {
            throw new IllegalArgumentException("La contraseña no puede estar vacía");
        }
        byte[] sal = new byte[LARGO_SAL_BYTES];
        RANDOM.nextBytes(sal);
        try {
            byte[] hash = derivar(passwordPlano, sal, iteraciones, LARGO_HASH_BITS);
            return iteraciones + ":" + Base64.getEncoder().encodeToString(sal) + ":" + Base64.getEncoder().encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo hashear la contraseña", e);
        }
    }

    /** ¿La contraseña ingresada corresponde al hash guardado? Un hash malformado simplemente no coincide. */
    public boolean verificar(String passwordPlano, String hashGuardado) {
        if (passwordPlano == null || hashGuardado == null) return false;
        String[] partes = hashGuardado.split(":");
        if (partes.length != 3) return false;
        try {
            int its = Integer.parseInt(partes[0]);
            byte[] sal = Base64.getDecoder().decode(partes[1]);
            byte[] esperado = Base64.getDecoder().decode(partes[2]);
            byte[] calculado = derivar(passwordPlano, sal, its, esperado.length * 8);
            return MessageDigest.isEqual(esperado, calculado); // comparación en tiempo constante
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return false;
        }
    }

    private static byte[] derivar(String passwordPlano, byte[] sal, int iteraciones, int bits) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(passwordPlano.toCharArray(), sal, iteraciones, bits);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }
}
