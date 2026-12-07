package juegaYa.Pedidos.infrastructure.persistence;

import juegaYa.Pedidos.application.port.PedidoRepositorio;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.Pedido;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adaptador: implementa el puerto PedidoRepositorio con Spring Data JPA. */
@Repository
class PedidoRepositorioJpa implements PedidoRepositorio {

    private final PedidoJpa jpa;

    PedidoRepositorioJpa(PedidoJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Pedido guardar(Pedido pedido) {
        return jpa.save(pedido);
    }

    @Override
    public Optional<Pedido> buscarPorId(int id) {
        return jpa.findById(id);
    }

    @Override
    public List<Pedido> listarPorUsuario(int usuarioId) {
        return jpa.findByUsuarioIdOrderByIdAsc(usuarioId);
    }

    @Override
    public Optional<Pedido> buscarBorradorDe(int usuarioId) {
        return jpa.findFirstByUsuarioIdAndEstadoOrderByIdDesc(usuarioId, EstadoPedido.BORRADOR);
    }
}
