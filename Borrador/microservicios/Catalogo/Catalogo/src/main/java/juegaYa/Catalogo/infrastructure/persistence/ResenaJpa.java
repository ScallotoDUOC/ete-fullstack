package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.domain.model.Resena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Interfaz de Spring Data para la tabla resena. */
interface ResenaJpa extends JpaRepository<Resena, Integer> {
    List<Resena> findByJuegoId(String juegoId);
}
