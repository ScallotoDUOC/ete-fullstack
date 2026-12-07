package juegaYa.Pagos.api.dto;

import juegaYa.Pagos.domain.model.MetodoPago;

/**
 * Cuerpo de POST /pagos. Lo único que decide el cliente es el pedido y el método de pago.
 * El monto y el dueño salen del tokenCobro firmado por Pedidos; si un cliente antiguo manda montoTotal o usuarioId,
 * Jackson los descarta (propiedades desconocidas se ignoran).
 */
public record IniciarPagoRequest(int pedidoId, MetodoPago metodo, String tokenCobro) { }
