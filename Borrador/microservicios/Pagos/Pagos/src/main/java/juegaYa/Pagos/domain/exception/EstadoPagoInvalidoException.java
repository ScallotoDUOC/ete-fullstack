package juegaYa.Pagos.domain.exception;

/** La operación no es válida para el estado actual del pago, o el token de cobro ya se usó (HTTP 409). */
public class EstadoPagoInvalidoException extends RuntimeException {
    public EstadoPagoInvalidoException(String mensaje) { super(mensaje); }
}
