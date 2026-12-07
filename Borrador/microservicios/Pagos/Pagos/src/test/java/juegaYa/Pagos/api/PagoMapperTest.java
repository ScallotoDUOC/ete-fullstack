package juegaYa.Pagos.api;

import juegaYa.Pagos.api.dto.ComprobanteRequest;
import juegaYa.Pagos.api.dto.IniciarPagoRequest;
import juegaYa.Pagos.api.dto.PagoResponse;
import juegaYa.Pagos.application.comando.IniciarPago;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;
import org.junit.jupiter.api.Test;

import static juegaYa.Pagos.support.Fakes.AHORA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PagoMapperTest {

    @Test
    void pagoARespuestaConComprobante() {
        Pago p = new Pago(7, 5, 90000, MetodoPago.TRANSFERENCIA, AHORA);
        p.setId(3);
        p.setComprobante(new ComprobanteTransferencia("Banco", "OP-1", "http://x/y.png"));
        PagoResponse r = PagoMapper.aRespuesta(p);
        assertEquals(3, r.id());
        assertEquals("TRANSFERENCIA", r.metodo());
        assertEquals("PENDIENTE", r.estado());
        assertEquals(AHORA, r.fecha());
        assertEquals("OP-1", r.comprobante().numeroOperacion());
        assertEquals(false, r.comprobante().verificado());
    }

    @Test
    void sinComprobante() {
        assertNull(PagoMapper.aRespuesta(new Pago(7, 5, 100, MetodoPago.TARJETA, AHORA)).comprobante());
    }

    @Test
    void estadoIncluyeElIdDelPago() {
        Pago p = new Pago(7, 5, 100, MetodoPago.TARJETA, AHORA);
        p.setId(4);
        var e = PagoMapper.aEstado(p);
        assertEquals(7, e.pedidoId());
        assertEquals("PENDIENTE", e.estado());
        assertEquals(4, e.pagoId());
    }

    @Test
    void comandosYModelos() {
        assertEquals(new IniciarPago(7, "tok", MetodoPago.TARJETA),
                PagoMapper.aComando(new IniciarPagoRequest(7, MetodoPago.TARJETA, "tok")));
        assertEquals("Banco", PagoMapper.aModelo(new ComprobanteRequest("Banco", "OP", null)).getBanco());
    }
}
