package juegaYa.Catalogo.security;

/**
 * Quién llama, según el JWT que ya verificó JwtFiltro (nunca según un header o parámetro que pueda inventar el cliente).
 * Dato puro, sin dependencias de servlet.
 */
public record Sesion(String usuarioId, String rol) {

    public static final String ROL_ADMIN = "ADMINISTRADOR";

    public boolean esAdmin() { return ROL_ADMIN.equals(rol); }

    /** El id del usuario como número (el claim sub del token lo lleva como texto). @throws IllegalArgumentException si no lo es */
    public int idNumerico() {
        try {
            return Integer.parseInt(usuarioId);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("La sesión no tiene un usuario válido");
        }
    }
}
