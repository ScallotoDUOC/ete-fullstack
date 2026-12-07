package juegaYa.Pagos.domain.service;

import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.EstadoPago;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pagos.support.Fakes.AHORA;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Transiciones de estado del pago (antes estaban dentro de la entidad). */
class CicloVidaPagoTest {

    private final CicloVidaPago ciclo = new CicloVidaPago(() -> "REF-FIJA0001");

    private Pago pago(MetodoPago metodo) {
        Pago p = new Pago(7, 5, 90000, metodo, AHORA);
        p.setId(3);
        return p;
    }

    private static ComprobanteTransferencia comprobante() {
        return new ComprobanteTransferencia("Banco Estado", "OP-123", null);
    }

    @Test
    void unPagoNuevoEstaPendiente() {
        assertEquals(EstadoPago.PENDIENTE, pago(MetodoPago.TARJETA).getEstado());
    }

    @Test
    @DisplayName("para iniciar se exige monto mayor a 0 y método")
    void validarInicio() {
        assertThrows(IllegalArgumentException.class, () -> ciclo.validarInicio(0, MetodoPago.TARJETA));
        assertThrows(IllegalArgumentException.class, () -> ciclo.validarInicio(-5, MetodoPago.TARJETA));
        assertThrows(IllegalArgumentException.class, () -> ciclo.validarInicio(100, null));
        assertDoesNotThrow(() -> ciclo.validarInicio(100, MetodoPago.TRANSFERENCIA));
    }

    @Test
    @DisplayName("no se abre otro pago si el último está pendiente o aprobado; sí si fue rechazado o reembolsado")
    void pagoVigente() {
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.exigirSinPagoVigente(7, EstadoPago.PENDIENTE));
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.exigirSinPagoVigente(7, EstadoPago.APROBADO));
        assertDoesNotThrow(() -> ciclo.exigirSinPagoVigente(7, EstadoPago.RECHAZADO));
        assertDoesNotThrow(() -> ciclo.exigirSinPagoVigente(7, EstadoPago.REEMBOLSADO));
        assertDoesNotThrow(() -> ciclo.exigirSinPagoVigente(7, null));
    }

    @Test
    @DisplayName("el comprobante queda ligado al pago y su número de operación es la referencia")
    void registraComprobante() {
        Pago p = pago(MetodoPago.TRANSFERENCIA);
        ciclo.registrarComprobante(p, comprobante());
        assertEquals(3, p.getComprobante().getPagoId());
        assertEquals("OP-123", p.getReferenciaExterna());
    }

    @Test
    @DisplayName("solo las transferencias pendientes llevan comprobante, y con banco y número de operación")
    void reglasDelComprobante() {
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.registrarComprobante(pago(MetodoPago.TARJETA), comprobante()));
        Pago aprobado = pago(MetodoPago.TRANSFERENCIA);
        aprobado.setEstado(EstadoPago.APROBADO);
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.registrarComprobante(aprobado, comprobante()));
        Pago p = pago(MetodoPago.TRANSFERENCIA);
        assertThrows(IllegalArgumentException.class, () -> ciclo.registrarComprobante(p, new ComprobanteTransferencia(" ", "OP", null)));
        assertThrows(IllegalArgumentException.class, () -> ciclo.registrarComprobante(p, new ComprobanteTransferencia("Banco", null, null)));
        assertThrows(IllegalArgumentException.class, () -> ciclo.registrarComprobante(p, null));
        assertNull(p.getComprobante());
    }

    @Test
    @DisplayName("aprobar una transferencia verifica su comprobante")
    void aprobarTransferencia() {
        Pago p = pago(MetodoPago.TRANSFERENCIA);
        ciclo.registrarComprobante(p, comprobante());
        ciclo.aprobar(p);
        assertEquals(EstadoPago.APROBADO, p.getEstado());
        assertTrue(p.getComprobante().isVerificado());
        assertEquals("OP-123", p.getReferenciaExterna()); // conserva la referencia del comprobante
    }

    @Test
    @DisplayName("una transferencia sin comprobante no se puede aprobar")
    void transferenciaSinComprobante() {
        Pago p = pago(MetodoPago.TRANSFERENCIA);
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.aprobar(p));
        assertEquals(EstadoPago.PENDIENTE, p.getEstado());
    }

    @Test
    @DisplayName("un pago con tarjeta se aprueba y recibe una referencia generada")
    void aprobarTarjeta() {
        Pago p = pago(MetodoPago.TARJETA);
        ciclo.aprobar(p);
        assertEquals("REF-FIJA0001", p.getReferenciaExterna());
    }

    @Test
    void soloSeApruebaUnPagoPendiente() {
        Pago p = pago(MetodoPago.TARJETA);
        ciclo.aprobar(p);
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.aprobar(p));
    }

    @Test
    @DisplayName("rechazar exige motivo y un pago pendiente")
    void rechazar() {
        Pago p = pago(MetodoPago.TARJETA);
        assertThrows(IllegalArgumentException.class, () -> ciclo.rechazar(p, " "));
        assertThrows(IllegalArgumentException.class, () -> ciclo.rechazar(p, null));
        ciclo.rechazar(p, "fondos insuficientes");
        assertEquals(EstadoPago.RECHAZADO, p.getEstado());
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.rechazar(p, "otra vez"));
    }

    @Test
    @DisplayName("solo se reembolsa un pago aprobado")
    void reembolsar() {
        Pago p = pago(MetodoPago.TARJETA);
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.reembolsar(p));
        ciclo.aprobar(p);
        ciclo.reembolsar(p);
        assertEquals(EstadoPago.REEMBOLSADO, p.getEstado());
        assertThrows(EstadoPagoInvalidoException.class, () -> ciclo.reembolsar(p));
    }
}
