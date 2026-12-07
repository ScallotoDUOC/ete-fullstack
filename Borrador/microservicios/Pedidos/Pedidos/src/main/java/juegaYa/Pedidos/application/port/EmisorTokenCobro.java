package juegaYa.Pedidos.application.port;

/** Puerto de salida: firma el token de cobro que Pagos exigirá para iniciar el pago de un pedido. */
public interface EmisorTokenCobro {
    String emitir(int pedidoId, int usuarioId, int monto);
}
