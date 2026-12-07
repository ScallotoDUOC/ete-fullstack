package juegaYa.Pedidos.domain.exception;

/** La operación no es válida para el estado actual del pedido o de la reserva (HTTP 409). */
public class EstadoInvalidoException extends RuntimeException {
    public EstadoInvalidoException(String mensaje) { super(mensaje); }
}
