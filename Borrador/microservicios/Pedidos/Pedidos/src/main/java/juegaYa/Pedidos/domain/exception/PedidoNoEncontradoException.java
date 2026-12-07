package juegaYa.Pedidos.domain.exception;

/** El pedido no existe o no es del usuario que pregunta; se responde igual para no revelar que existe (HTTP 404). */
public class PedidoNoEncontradoException extends RuntimeException {
    public PedidoNoEncontradoException(int pedidoId) { super("Pedido no encontrado: " + pedidoId); }
}
