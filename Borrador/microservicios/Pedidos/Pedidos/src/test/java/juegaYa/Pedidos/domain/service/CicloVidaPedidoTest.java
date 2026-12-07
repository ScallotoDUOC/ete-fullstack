package juegaYa.Pedidos.domain.service;

import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.EstadoReserva;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pedidos.support.Fakes.HOY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Transiciones de estado del pedido (antes estaban dentro de la entidad). */
class CicloVidaPedidoTest {

    private static final DatosEntrega ENTREGA = new DatosEntrega("Ana", "911112222", "Calle 1", "");

    private final CicloVidaPedido ciclo = new CicloVidaPedido(new CalculadoraPedido(), () -> "PED-TEST0001");

    private Pedido conUnJuego() {
        Pedido p = new Pedido(5);
        ciclo.agregarItem(p, new Reserva("castillo", HOY.plusDays(10), 6, 15000));
        return p;
    }

    @Test
    void empiezaEnBorrador() {
        assertEquals(EstadoPedido.BORRADOR, new Pedido(5).getEstado());
    }

    @Test
    @DisplayName("agregar juegos recalcula el total: horas por precio de cada línea")
    void elTotalEsHorasPorPrecio() {
        Pedido p = conUnJuego();
        ciclo.agregarItem(p, new Reserva("tobogan", HOY.plusDays(10), 3, 16000));
        assertEquals(90000 + 48000, p.getTotal());
    }

    @Test
    void noAceptaHorasNiPrecioEnCero() {
        Pedido p = new Pedido(5);
        assertThrows(IllegalArgumentException.class, () -> ciclo.agregarItem(p, new Reserva("castillo", HOY, 0, 15000)));
        assertThrows(IllegalArgumentException.class, () -> ciclo.agregarItem(p, new Reserva("castillo", HOY, 6, 0)));
        assertThrows(IllegalArgumentException.class, () -> ciclo.agregarItem(p, new Reserva(" ", HOY, 6, 100)));
        assertThrows(IllegalArgumentException.class, () -> ciclo.agregarItem(p, null));
    }

    @Test
    @DisplayName("confirmar guarda la entrega, genera el código y pasa a PENDIENTE")
    void confirmarGeneraCodigoYPasaAPendiente() {
        Pedido p = conUnJuego();
        ciclo.confirmar(p, ENTREGA);
        assertEquals(EstadoPedido.PENDIENTE, p.getEstado());
        assertEquals("PED-TEST0001", p.getCodigo());
        assertEquals("Ana", p.getEntrega().getNombre());
        assertEquals(90000, p.getTotal());
    }

    @Test
    @DisplayName("si el pedido ya tenía código, confirmar no lo cambia")
    void conservaCodigoExistente() {
        Pedido p = conUnJuego();
        p.setCodigo("PED-VIEJO");
        ciclo.confirmar(p, ENTREGA);
        assertEquals("PED-VIEJO", p.getCodigo());
    }

    @Test
    void noSeConfirmaVacioNiDosVeces() {
        assertThrows(EstadoInvalidoException.class, () -> ciclo.confirmar(new Pedido(5), ENTREGA));
        Pedido p = conUnJuego();
        ciclo.confirmar(p, ENTREGA);
        assertThrows(EstadoInvalidoException.class, () -> ciclo.confirmar(p, ENTREGA));
    }

    @Test
    void pagarSoloUnPedidoPendiente() {
        Pedido p = conUnJuego();
        assertThrows(EstadoInvalidoException.class, () -> ciclo.marcarPagado(p));
        ciclo.confirmar(p, ENTREGA);
        ciclo.marcarPagado(p);
        assertEquals(EstadoPedido.CONFIRMADO, p.getEstado());
        assertEquals(EstadoReserva.CONFIRMADA, p.getItems().get(0).getEstado());
    }

    @Test
    @DisplayName("no se confirma el pago si alguna reserva ya estaba cancelada")
    void noPagaReservaCancelada() {
        Pedido p = conUnJuego();
        ciclo.confirmar(p, ENTREGA);
        p.getItems().get(0).setEstado(EstadoReserva.CANCELADA);
        assertThrows(EstadoInvalidoException.class, () -> ciclo.marcarPagado(p));
        assertEquals(EstadoPedido.PENDIENTE, p.getEstado());
    }

    @Test
    void cancelarCancelaSusReservas() {
        Pedido p = conUnJuego();
        ciclo.cancelar(p);
        assertEquals(EstadoPedido.CANCELADO, p.getEstado());
        assertEquals(EstadoReserva.CANCELADA, p.getItems().get(0).getEstado());
    }

    @Test
    void noSeAgreganJuegosFueraDeBorrador() {
        Pedido p = conUnJuego();
        ciclo.confirmar(p, ENTREGA);
        assertThrows(EstadoInvalidoException.class,
                () -> ciclo.agregarItem(p, new Reserva("tobogan", HOY.plusDays(10), 3, 16000)));
    }

    @Test
    @DisplayName("vaciar deja el borrador sin juegos y en cero")
    void vaciar() {
        Pedido p = conUnJuego();
        ciclo.vaciar(p);
        assertTrue(p.getItems().isEmpty());
        assertEquals(0, p.getTotal());
    }

    @Test
    void quitarItemBorraPorJuego() {
        Pedido p = conUnJuego();
        ciclo.quitarItem(p, "otro");
        assertEquals(1, p.getItems().size());
        ciclo.quitarItem(p, "castillo");
        assertTrue(p.getItems().isEmpty());
    }

    @Test
    @DisplayName("el generador real produce códigos PED-XXXXXXXX distintos")
    void codigoReal() {
        CicloVidaPedido real = new CicloVidaPedido(new CalculadoraPedido(),
                () -> "PED-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        Pedido a = conUnJuego();
        Pedido b = conUnJuego();
        real.confirmar(a, ENTREGA);
        real.confirmar(b, ENTREGA);
        assertNotNull(a.getCodigo());
        assertTrue(a.getCodigo().matches("PED-[0-9A-F]{8}"));
        assertTrue(!a.getCodigo().equals(b.getCodigo()));
    }
}
