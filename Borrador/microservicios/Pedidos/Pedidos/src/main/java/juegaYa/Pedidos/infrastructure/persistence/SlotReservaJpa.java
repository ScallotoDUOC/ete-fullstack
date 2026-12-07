package juegaYa.Pedidos.infrastructure.persistence;

import juegaYa.Pedidos.domain.model.SlotReserva;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Spring Data JPA de los candados (tabla reserva_slot). */
interface SlotReservaJpa extends JpaRepository<SlotReserva, Long> {
    Optional<SlotReserva> findByJuegoIdAndFecha(String juegoId, LocalDate fecha);
    List<SlotReserva> findByPedidoId(int pedidoId);
    void deleteByPedidoId(int pedidoId);
    void deleteByExpiraBefore(LocalDateTime ahora);
}
