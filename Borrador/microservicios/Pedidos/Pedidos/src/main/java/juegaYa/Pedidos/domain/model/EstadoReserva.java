package juegaYa.Pedidos.domain.model;

/** Estado de un juego reservado dentro de un pedido. Sigue al estado del pedido (ver CicloVidaPedido). */
public enum EstadoReserva {
    PENDIENTE,
    CONFIRMADA,
    CANCELADA
}
