package juegaYa.Pedidos.api.dto;

import java.util.List;

/** Representación pública de un pedido (contrato con el frontend; los nombres de campo no deben cambiar). */
public record PedidoResponse(int id, String codigo, int usuarioId, String estado, int subtotal, int transporte,
                             int descuento, int total, String comuna, EntregaDto entrega, List<ItemResponse> items) { }
