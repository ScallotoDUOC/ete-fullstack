package juegaYa.Pedidos.security;

/**
 * Quién llama, según el JWT que ya verificó el filtro (nunca según un header o parámetro que pueda inventar el cliente).
 * Es un dato puro, sin dependencias de servlet: la capa de aplicación lo recibe como argumento para decidir permisos.
 */
public record Sesion(String usuarioId, String rol) {

    public static final String ROL_ADMIN = "ADMINISTRADOR";

    public boolean esAdmin() { return ROL_ADMIN.equals(rol); }

    /** ¿El recurso es de esta persona (o quien pregunta es administrador)? */
    public boolean puedeVer(int duenio) { return esAdmin() || usuarioId.equals(String.valueOf(duenio)); }
}
