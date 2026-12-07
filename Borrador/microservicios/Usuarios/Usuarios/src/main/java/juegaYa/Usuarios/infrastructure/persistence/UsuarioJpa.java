package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.domain.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Interfaz de Spring Data para la tabla usuario. Package-private: solo el adaptador la usa. */
interface UsuarioJpa extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
    boolean existsByRut(String rut);
}
