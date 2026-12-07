package juegaYa.Usuarios.domain.service;

import java.util.Locale;

/** Reglas de datos de una cuenta: qué se exige para registrarla y cómo se normaliza el email. */
public final class ReglasUsuario {

    public static final int LARGO_MINIMO_PASSWORD = 6;

    /** Lanza IllegalArgumentException (HTTP 400) con el mensaje que ve el usuario si algún dato no sirve. */
    public void validarRegistro(String nombre, String email, String password) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("El email no es válido");
        }
        if (password == null || password.length() < LARGO_MINIMO_PASSWORD) {
            throw new IllegalArgumentException("La contraseña debe tener al menos " + LARGO_MINIMO_PASSWORD + " caracteres");
        }
    }

    /** El email se compara sin espacios y en minúsculas, así "Ana@X.cl " y "ana@x.cl" son la misma cuenta. */
    public String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Teléfono y dirección vacíos se guardan como null. */
    public String limpiarOpcional(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
