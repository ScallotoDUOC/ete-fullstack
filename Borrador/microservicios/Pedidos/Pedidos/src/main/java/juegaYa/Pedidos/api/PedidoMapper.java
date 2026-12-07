package juegaYa.Pedidos.api;

import juegaYa.Pedidos.api.dto.AgregarItemRequest;
import juegaYa.Pedidos.api.dto.EntregaDto;
import juegaYa.Pedidos.api.dto.ItemResponse;
import juegaYa.Pedidos.api.dto.PedidoResponse;
import juegaYa.Pedidos.application.comando.NuevoItem;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;

import java.util.List;

/**
 * Traduce entre el modelo del dominio y los DTO de la API. Mantener esta frontera explícita permite cambiar las
 * tablas sin romper el contrato HTTP, y al revés. El subtotal de cada línea se calcula aquí solo para mostrarlo.
 */
public final class PedidoMapper {

    private PedidoMapper() { }

    public static PedidoResponse aRespuesta(Pedido p) {
        List<ItemResponse> items = p.getItems().stream().map(PedidoMapper::aRespuesta).toList();
        return new PedidoResponse(p.getId(), p.getCodigo(), p.getUsuarioId(), p.getEstado().name(), p.getSubtotal(),
                p.getTransporte(), p.getDescuento(), p.getTotal(),
                p.getComuna() != null ? p.getComuna().getNombre() : null,
                p.getEntrega() != null ? aDto(p.getEntrega()) : null,
                items);
    }

    public static ItemResponse aRespuesta(Reserva r) {
        return new ItemResponse(r.getJuegoId(), r.getFechaEvento(), r.getHoras(), r.getPrecioHora(),
                r.getHoras() * r.getPrecioHora(), r.getEstado().name());
    }

    public static EntregaDto aDto(DatosEntrega e) {
        return new EntregaDto(e.getNombre(), e.getTelefono(), e.getDireccion(), e.getIndicaciones());
    }

    public static DatosEntrega aModelo(EntregaDto d) {
        return new DatosEntrega(d.nombre(), d.telefono(), d.direccion(), d.indicaciones());
    }

    public static NuevoItem aComando(AgregarItemRequest r) {
        return new NuevoItem(r.juegoId(), r.fechaEvento(), r.horas());
    }
}
