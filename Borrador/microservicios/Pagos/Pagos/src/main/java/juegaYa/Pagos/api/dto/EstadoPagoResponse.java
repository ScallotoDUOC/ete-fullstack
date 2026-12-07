package juegaYa.Pagos.api.dto;

/** Estado de pago de un pedido; incluye el id del pago para poder confirmarlo o reembolsarlo después. */
public record EstadoPagoResponse(int pedidoId, String estado, int pagoId) { }
