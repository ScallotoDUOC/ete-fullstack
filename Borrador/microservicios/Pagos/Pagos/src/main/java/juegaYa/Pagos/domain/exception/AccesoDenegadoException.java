package juegaYa.Pagos.domain.exception;

/** Token de cobro inválido o ajeno, o una operación reservada a administradores (HTTP 403). */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) { super(mensaje); }
}
