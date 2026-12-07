package juegaYa.Usuarios.api;

import juegaYa.Usuarios.domain.exception.AutenticacionException;

/** Extrae el token del header "Authorization: Bearer xxx". */
public final class BearerToken {

    private static final String PREFIJO = "Bearer ";

    private BearerToken() { }

    /** Si el header falta o viene mal formado es un 401. */
    public static String de(String authorization) {
        if (authorization == null || !authorization.startsWith(PREFIJO)) {
            throw new AutenticacionException("Falta el header Authorization: Bearer <token>");
        }
        return authorization.substring(PREFIJO.length()).trim();
    }
}
