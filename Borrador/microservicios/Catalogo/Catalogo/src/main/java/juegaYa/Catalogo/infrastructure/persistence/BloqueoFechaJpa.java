package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.domain.model.BloqueoFecha;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/** Interfaz de Spring Data para la tabla bloqueo_fecha. */
interface BloqueoFechaJpa extends JpaRepository<BloqueoFecha, Integer> {
    List<BloqueoFecha> findByJuegoId(String juegoId);
    List<BloqueoFecha> findByReservaId(Integer reservaId);
    List<BloqueoFecha> findByJuegoIdAndFecha(String juegoId, LocalDate fecha);
}
