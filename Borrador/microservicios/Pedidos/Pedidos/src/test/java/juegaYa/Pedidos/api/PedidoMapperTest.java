package juegaYa.Pedidos.api;

import juegaYa.Pedidos.api.dto.AgregarItemRequest;
import juegaYa.Pedidos.api.dto.EntregaDto;
import juegaYa.Pedidos.api.dto.PedidoResponse;
import juegaYa.Pedidos.application.comando.NuevoItem;
import juegaYa.Pedidos.domain.model.Comuna;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pedidos.support.Fakes.HOY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PedidoMapperTest {

    @Test
    @DisplayName("el pedido se expone con los mismos campos que consume el frontend")
    void pedidoARespuesta() {
        Pedido p = new Pedido(5);
        p.setId(7);
        p.setCodigo("PED-1");
        p.setTotal(90000);
        p.setComuna(new Comuna("Maipú", 5000));
        p.setEntrega(new DatosEntrega("Ana", "9", "Calle 1", "timbre"));
        p.getItems().add(new Reserva("castillo", HOY, 6, 15000));

        PedidoResponse r = PedidoMapper.aRespuesta(p);

        assertEquals(7, r.id());
        assertEquals("PED-1", r.codigo());
        assertEquals(5, r.usuarioId());
        assertEquals("BORRADOR", r.estado());
        assertEquals(90000, r.total());
        assertEquals("Maipú", r.comuna());
        assertEquals("Ana", r.entrega().nombre());
        assertEquals(1, r.items().size());
        assertEquals(90000, r.items().get(0).subtotal());
        assertEquals("PENDIENTE", r.items().get(0).estado());
    }

    @Test
    @DisplayName("sin comuna ni entrega los campos quedan en null")
    void sinComunaNiEntrega() {
        PedidoResponse r = PedidoMapper.aRespuesta(new Pedido(5));
        assertNull(r.comuna());
        assertNull(r.entrega());
        assertEquals(0, r.items().size());
    }

    @Test
    @DisplayName("el precio que mande el cliente no llega al comando")
    void elComandoNoLlevaPrecio() {
        NuevoItem c = PedidoMapper.aComando(new AgregarItemRequest("castillo", HOY, 6, 1));
        assertEquals(new NuevoItem("castillo", HOY, 6), c);
    }

    @Test
    void entregaDeIdaYVuelta() {
        DatosEntrega e = PedidoMapper.aModelo(new EntregaDto("Ana", "9", "Calle 1", "x"));
        assertEquals("Calle 1", e.getDireccion());
        assertEquals("x", PedidoMapper.aDto(e).indicaciones());
    }
}
