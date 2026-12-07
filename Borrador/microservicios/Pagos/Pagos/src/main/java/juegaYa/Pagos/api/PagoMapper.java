package juegaYa.Pagos.api;

import juegaYa.Pagos.api.dto.ComprobanteRequest;
import juegaYa.Pagos.api.dto.ComprobanteResponse;
import juegaYa.Pagos.api.dto.EstadoPagoResponse;
import juegaYa.Pagos.api.dto.IniciarPagoRequest;
import juegaYa.Pagos.api.dto.PagoResponse;
import juegaYa.Pagos.application.comando.IniciarPago;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.Pago;

/** Traduce entre el modelo del dominio y los DTO de la API (frontera explícita del contrato HTTP). */
public final class PagoMapper {

    private PagoMapper() { }

    public static PagoResponse aRespuesta(Pago p) {
        return new PagoResponse(p.getId(), p.getPedidoId(), p.getUsuarioId(), p.getMontoTotal(), p.getMetodo().name(),
                p.getEstado().name(), p.getReferenciaExterna(), p.getFecha(),
                p.getComprobante() != null ? aRespuesta(p.getComprobante()) : null);
    }

    public static ComprobanteResponse aRespuesta(ComprobanteTransferencia c) {
        return new ComprobanteResponse(c.getPagoId(), c.getBanco(), c.getNumeroOperacion(), c.getArchivoUrl(), c.isVerificado());
    }

    public static EstadoPagoResponse aEstado(Pago p) {
        return new EstadoPagoResponse(p.getPedidoId(), p.getEstado().name(), p.getId());
    }

    public static ComprobanteTransferencia aModelo(ComprobanteRequest r) {
        return new ComprobanteTransferencia(r.banco(), r.numeroOperacion(), r.archivoUrl());
    }

    public static IniciarPago aComando(IniciarPagoRequest r) {
        return new IniciarPago(r.pedidoId(), r.tokenCobro(), r.metodo());
    }
}
