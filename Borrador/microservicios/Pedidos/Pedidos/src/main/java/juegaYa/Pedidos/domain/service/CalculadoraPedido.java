package juegaYa.Pedidos.domain.service;

import juegaYa.Pedidos.domain.model.Descuento;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;

/**
 * Regla de precios del pedido: subtotal de los juegos + transporte de la comuna - descuento = total.
 * Es una clase sin estado ni dependencias (no usa Spring ni la base): se prueba con datos en memoria.
 */
public final class CalculadoraPedido {

    /** Importe de una línea: horas contratadas por el precio de la hora. */
    public int subtotalDe(Reserva reserva) {
        return reserva.getHoras() * reserva.getPrecioHora();
    }

    /**
     * Monto a descontar sobre el subtotal. Nunca es negativo ni mayor al subtotal (el pedido no puede quedar "a favor").
     * Un descuento no vigente, o un subtotal sin valor, no descuenta nada.
     */
    public int montoDescuento(Descuento descuento, int subtotal) {
        if (descuento == null || !Boolean.TRUE.equals(descuento.getVigente()) || subtotal <= 0) {
            return 0;
        }
        float valor = descuento.getValor() == null ? 0f : descuento.getValor();
        int monto = Descuento.PORCENTAJE.equalsIgnoreCase(descuento.getTipo())
                ? Math.round(subtotal * valor / 100f)
                : Math.round(valor);
        return Math.max(0, Math.min(monto, subtotal));
    }

    /** Recalcula subtotal, transporte, descuento y total del pedido a partir de sus líneas. Devuelve el total. */
    public int recalcular(Pedido pedido) {
        int subtotal = pedido.getItems().stream().mapToInt(this::subtotalDe).sum();
        Integer tarifa = pedido.getComuna() == null ? null : pedido.getComuna().getTarifaTransporte();
        pedido.setSubtotal(subtotal);
        pedido.setTransporte(tarifa == null ? 0 : tarifa);
        pedido.setDescuento(montoDescuento(pedido.getDescuentoAplicado(), subtotal));
        pedido.setTotal(pedido.getSubtotal() + pedido.getTransporte() - pedido.getDescuento());
        return pedido.getTotal();
    }
}
