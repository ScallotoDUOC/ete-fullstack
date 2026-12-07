package juegaYa.Catalogo.security;

/** Llegó una petición que exige sesión sin sesión verificada: el filtro no corrió o falló (HTTP 401). Nunca se asume "permitido". */
public class SesionAusenteException extends RuntimeException {
    public SesionAusenteException() { super("Debes iniciar sesión"); }
}
