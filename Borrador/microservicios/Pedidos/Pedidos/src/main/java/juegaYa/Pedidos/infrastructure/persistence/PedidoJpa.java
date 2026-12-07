package juegaYa.Pedidos.infrastructure.persistence;

import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Spring Data JPA: los nombres de los métodos son consultas derivadas (dependen de los nombres de campo de Pedido). */
interface PedidoJpa extends JpaRepository<Pedido, Integer> {
    List<Pedido> findByUsuarioIdOrderByIdAsc(int usuarioId);
    Optional<Pedido> findFirstByUsuarioIdAndEstadoOrderByIdDesc(int usuarioId, EstadoPedido estado);
}
