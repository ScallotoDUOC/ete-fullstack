package juegaYa.Usuarios.domain.exception;

/**
 * Falló una autenticación o una autorización: credenciales incorrectas, token inválido, sesión vencida o falta de rol
 * (HTTP 401). Los mensajes son a propósito genéricos para no revelar, por ejemplo, si un email existe o no.
 */
public class AutenticacionException extends RuntimeException {
    public AutenticacionException(String mensaje) { super(mensaje); }
}
