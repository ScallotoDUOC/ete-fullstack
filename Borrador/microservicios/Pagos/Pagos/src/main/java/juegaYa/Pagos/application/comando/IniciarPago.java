package juegaYa.Pagos.application.comando;

import juegaYa.Pagos.domain.model.MetodoPago;

/** Lo que el cliente decide al pagar: qué pedido, con qué método y con qué token de cobro (que lleva el monto). */
public record IniciarPago(int pedidoId, String tokenCobro, MetodoPago metodo) { }
