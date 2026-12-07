package juegaYa.Pedidos.domain.exception;

/** El juego ya está tomado por otro pedido en esa fecha (HTTP 409). */
public class ReservaOcupadaException extends RuntimeException {
    public ReservaOcupadaException(String mensaje) { super(mensaje); }
}
