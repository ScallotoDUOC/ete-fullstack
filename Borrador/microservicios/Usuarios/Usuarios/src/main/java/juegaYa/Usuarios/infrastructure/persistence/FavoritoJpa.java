package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.domain.model.Favorito;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Interfaz de Spring Data para la tabla favorito. */
interface FavoritoJpa extends JpaRepository<Favorito, Long> {
    List<Favorito> findByUsuarioId(Integer usuarioId);
    boolean existsByUsuarioIdAndJuegoId(Integer usuarioId, String juegoId);
    void deleteByUsuarioIdAndJuegoId(Integer usuarioId, String juegoId);
}
