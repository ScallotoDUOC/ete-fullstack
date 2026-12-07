package juegaYa.Pedidos.application.port;

import juegaYa.Pedidos.domain.model.SlotReserva;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Puerto de salida: los candados (juego, fecha) que impiden reservar lo mismo dos veces. */
public interface CandadoReservaRepositorio {
    Optional<SlotReserva> buscar(String juegoId, LocalDate fecha);
    List<SlotReserva> listarDePedido(int pedidoId);
    void guardar(SlotReserva candado);
    /** Libera todos los candados de un pedido (cancelación o borrador reutilizado). */
    void liberarDePedido(int pedidoId);
    /** Libera, y confirma en la base antes de seguir, los candados de borradores abandonados cuyo plazo venció. */
    void liberarVencidos(LocalDateTime ahora);
    /**
     * Intenta crear el candado. Devuelve false si la base rechazó el INSERT porque otro pedido ya tiene ese
     * (juego, fecha): la restricción UNIQUE es la que decide quién gana una carrera, no el código.
     */
    boolean intentarTomar(SlotReserva candado);
}
