package juegaYa.Pagos.domain.exception;

/** El pago no existe o no es del usuario que pregunta; se responde igual para no revelar que existe (HTTP 404). */
public class PagoNoEncontradoException extends RuntimeException {

    private PagoNoEncontradoException(String mensaje) { super(mensaje); }

    public static PagoNoEncontradoException porId(int pagoId) {
        return new PagoNoEncontradoException("Pago no encontrado: " + pagoId);
    }

    public static PagoNoEncontradoException porPedido(int pedidoId) {
        return new PagoNoEncontradoException("No hay pago para el pedido: " + pedidoId);
    }
}
