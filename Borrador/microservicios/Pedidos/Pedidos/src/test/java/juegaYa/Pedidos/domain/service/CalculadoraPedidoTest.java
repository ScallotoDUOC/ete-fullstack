package juegaYa.Pedidos.domain.service;

import juegaYa.Pedidos.domain.model.Comuna;
import juegaYa.Pedidos.domain.model.Descuento;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pedidos.support.Fakes.HOY;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regla de precios del pedido, con datos en memoria. */
class CalculadoraPedidoTest {

    private final CalculadoraPedido calc = new CalculadoraPedido();

    private Pedido conJuegos() {
        Pedido p = new Pedido(5);
        p.getItems().add(new Reserva("castillo", HOY.plusDays(10), 6, 15000)); // 90.000
        p.getItems().add(new Reserva("tobogan", HOY.plusDays(10), 3, 16000));  // 48.000
        return p;
    }

    @Test
    @DisplayName("el subtotal de una línea es horas por precio de la hora")
    void subtotalDeLinea() {
        assertEquals(90000, calc.subtotalDe(new Reserva("castillo", HOY, 6, 15000)));
    }

    @Test
    @DisplayName("el total suma todas las líneas")
    void totalDeVariasLineas() {
        Pedido p = conJuegos();
        assertEquals(138000, calc.recalcular(p));
        assertEquals(138000, p.getSubtotal());
        assertEquals(0, p.getTransporte());
        assertEquals(0, p.getDescuento());
    }

    @Test
    @DisplayName("el transporte de la comuna se suma al total")
    void conTransporte() {
        Pedido p = conJuegos();
        p.setComuna(new Comuna("Maipú", 5000));
        assertEquals(143000, calc.recalcular(p));
        assertEquals(5000, p.getTransporte());
    }

    @Test
    @DisplayName("una comuna sin tarifa no suma transporte")
    void comunaSinTarifa() {
        Pedido p = conJuegos();
        Comuna c = new Comuna("Maipú", 0);
        c.setTarifaTransporte(null);
        p.setComuna(c);
        assertEquals(138000, calc.recalcular(p));
    }

    @Test
    @DisplayName("descuento porcentual vigente se resta del total")
    void descuentoPorcentual() {
        Pedido p = conJuegos();
        p.setDescuentoAplicado(new Descuento("JUEGA10", Descuento.PORCENTAJE, 10, true));
        assertEquals(138000 - 13800, calc.recalcular(p));
        assertEquals(13800, p.getDescuento());
    }

    @Test
    @DisplayName("descuento de monto fijo; el tipo se reconoce sin importar mayúsculas")
    void descuentoFijo() {
        assertEquals(5000, calc.montoDescuento(new Descuento("X", Descuento.MONTO, 5000, true), 90000));
        assertEquals(9000, calc.montoDescuento(new Descuento("X", "porcentaje", 10, true), 90000));
    }

    @Test
    @DisplayName("el descuento nunca supera el subtotal")
    void descuentoConTope() {
        assertEquals(3000, calc.montoDescuento(new Descuento("X", Descuento.MONTO, 99999, true), 3000));
        assertEquals(3000, calc.montoDescuento(new Descuento("X", Descuento.PORCENTAJE, 500, true), 3000));
    }

    @Test
    @DisplayName("descuento no vigente, nulo, negativo o sobre subtotal 0 no descuenta")
    void descuentoSinEfecto() {
        assertEquals(0, calc.montoDescuento(new Descuento("X", Descuento.MONTO, 5000, false), 90000));
        assertEquals(0, calc.montoDescuento(null, 90000));
        assertEquals(0, calc.montoDescuento(new Descuento("X", Descuento.MONTO, -500, true), 90000));
        assertEquals(0, calc.montoDescuento(new Descuento("X", Descuento.MONTO, 500, true), 0));
    }

    @Test
    @DisplayName("un pedido vacío queda en cero")
    void pedidoVacio() {
        assertEquals(0, calc.recalcular(new Pedido(5)));
    }
}
