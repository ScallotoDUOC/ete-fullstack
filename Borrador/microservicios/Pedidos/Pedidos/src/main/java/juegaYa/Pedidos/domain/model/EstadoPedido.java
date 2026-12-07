package juegaYa.Pedidos.domain.model;

/** Ciclo de vida de un pedido: BORRADOR -> PENDIENTE (confirmado, a la espera de pago) -> CONFIRMADO (pagado) o CANCELADO. */
public enum EstadoPedido {
    BORRADOR,
    PENDIENTE,
    CONFIRMADO,
    CANCELADO
}
