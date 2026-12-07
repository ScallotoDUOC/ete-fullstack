package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.domain.model.Juego;
import org.springframework.data.jpa.repository.JpaRepository;

/** Interfaz de Spring Data para la tabla juego. Package-private: solo el adaptador la usa. */
interface JuegoJpa extends JpaRepository<Juego, String> { }
