package juegaYa.Usuarios.domain.service;

import java.util.Locale;

/** Valida un RUT chileno y lo deja en una sola forma, para poder compararlo y exigir que sea único. */
public final class NormalizadorRut {

    /**
     * Valida (largo, solo dígitos y dígito verificador por módulo 11) y devuelve el formato "12345678-5":
     * sin puntos, con guion, sin ceros a la izquierda y con la K en mayúscula.
     * @throws IllegalArgumentException (HTTP 400) si el RUT falta o no es válido
     */
    public String normalizar(String rut) {
        if (rut == null || rut.isBlank()) {
            throw new IllegalArgumentException("El RUT es obligatorio");
        }
        String limpio = rut.replace(".", "").replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if (limpio.length() < 2 || limpio.length() > 9) {
            throw new IllegalArgumentException("El RUT no es válido");
        }
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char dv = limpio.charAt(limpio.length() - 1);
        if (!cuerpo.chars().allMatch(c -> c >= '0' && c <= '9')) {
            throw new IllegalArgumentException("El RUT no es válido");
        }
        if (dv != digitoVerificador(cuerpo)) {
            throw new IllegalArgumentException("El RUT no es válido (dígito verificador incorrecto)");
        }
        return Long.parseLong(cuerpo) + "-" + dv;
    }

    /** Módulo 11: se multiplican los dígitos de derecha a izquierda por 2,3,4,5,6,7,2,3... */
    private static char digitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * factor;
            factor = (factor == 7) ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        return (resto == 11) ? '0' : (resto == 10) ? 'K' : (char) ('0' + resto);
    }
}
