package juegaYa.Pedidos.domain.exception;

/** Un cliente intentó actuar a nombre de otro usuario o hacer algo reservado a administradores (HTTP 403). */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) { super(mensaje); }
}
