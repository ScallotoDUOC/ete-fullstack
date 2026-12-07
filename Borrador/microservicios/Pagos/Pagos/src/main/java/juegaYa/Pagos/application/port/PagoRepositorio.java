package juegaYa.Pagos.application.port;

import juegaYa.Pagos.domain.model.Pago;

import java.util.Optional;

/** Puerto de salida: cómo la aplicación guarda y busca pagos (implementado con JPA en infrastructure.persistence). */
public interface PagoRepositorio {
    Pago guardar(Pago pago);
    Optional<Pago> buscarPorId(int id);
    /** Último pago registrado de un pedido. */
    Optional<Pago> buscarUltimoDePedido(int pedidoId);
    /** ¿Algún pago se inició ya con ese token de cobro? */
    boolean existeCobroJti(String jti);
}
