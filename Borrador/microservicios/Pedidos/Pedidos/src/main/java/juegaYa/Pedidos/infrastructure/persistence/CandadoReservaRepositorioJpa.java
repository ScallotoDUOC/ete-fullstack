package juegaYa.Pedidos.infrastructure.persistence;

import juegaYa.Pedidos.application.port.CandadoReservaRepositorio;
import juegaYa.Pedidos.domain.model.SlotReserva;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Adaptador de los candados con Spring Data JPA. Aquí vive el detalle técnico que la aplicación no debe conocer:
 * cuándo hacer flush y cómo se detecta la violación de la restricción UNIQUE(juego_id, fecha).
 */
@Repository
class CandadoReservaRepositorioJpa implements CandadoReservaRepositorio {

    private final SlotReservaJpa jpa;

    CandadoReservaRepositorioJpa(SlotReservaJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<SlotReserva> buscar(String juegoId, LocalDate fecha) {
        return jpa.findByJuegoIdAndFecha(juegoId, fecha);
    }

    @Override
    public List<SlotReserva> listarDePedido(int pedidoId) {
        return jpa.findByPedidoId(pedidoId);
    }

    @Override
    public void guardar(SlotReserva candado) {
        jpa.save(candado);
    }

    /** Los DELETE derivados de Spring Data exigen una transacción: dentro de un caso de uso se une a la existente. */
    @Override
    @Transactional
    public void liberarDePedido(int pedidoId) {
        jpa.deleteByPedidoId(pedidoId);
    }

    @Override
    @Transactional
    public void liberarVencidos(LocalDateTime ahora) {
        jpa.deleteByExpiraBefore(ahora);
        // flush: que el DELETE llegue a la base antes de un posible INSERT (Hibernate ejecuta los INSERT primero si no)
        jpa.flush();
    }

    /**
     * SUPPORTS (no REQUIRED): si falla el INSERT, la transacción del repositorio queda marcada para deshacer; si esta
     * operación abriera su propia transacción externa, el "return false" terminaría en UnexpectedRollbackException.
     * Dentro de un caso de uso se une a la transacción de PedidoService (que de todos modos se deshace al lanzar 409).
     */
    @Override
    @Transactional(propagation = Propagation.SUPPORTS)
    public boolean intentarTomar(SlotReserva candado) {
        try {
            // saveAndFlush: si otro pedido ganó la carrera, la restricción UNIQUE de la base falla aquí mismo
            jpa.saveAndFlush(candado);
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }
}
