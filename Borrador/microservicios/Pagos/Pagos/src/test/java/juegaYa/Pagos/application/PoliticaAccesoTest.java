package juegaYa.Pagos.application;

import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;
import juegaYa.Pagos.security.Sesion;
import org.junit.jupiter.api.Test;

import static juegaYa.Pagos.support.Fakes.AHORA;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PoliticaAccesoTest {

    private final PoliticaAcceso politica = new PoliticaAcceso();
    private final Sesion cliente = new Sesion("5", "CLIENTE");
    private final Sesion admin = new Sesion("1", "ADMINISTRADOR");

    @Test
    void soloAdmin() {
        assertDoesNotThrow(() -> politica.exigirAdmin(admin));
        assertThrows(AccesoDenegadoException.class, () -> politica.exigirAdmin(cliente));
    }

    @Test
    void pagoAjenoSeVeComoInexistente() {
        Pago deOtro = new Pago(7, 6, 100, MetodoPago.TARJETA, AHORA);
        deOtro.setId(9);
        assertEquals("Pago no encontrado: 9",
                assertThrows(PagoNoEncontradoException.class, () -> politica.exigirVisibleDelPago(cliente, deOtro)).getMessage());
        assertEquals("No hay pago para el pedido: 7",
                assertThrows(PagoNoEncontradoException.class, () -> politica.exigirVisibleDelPedido(cliente, deOtro, 7)).getMessage());
        assertDoesNotThrow(() -> politica.exigirVisibleDelPago(admin, deOtro));
        assertDoesNotThrow(() -> politica.exigirVisibleDelPago(new Sesion("6", "CLIENTE"), deOtro));
    }
}
