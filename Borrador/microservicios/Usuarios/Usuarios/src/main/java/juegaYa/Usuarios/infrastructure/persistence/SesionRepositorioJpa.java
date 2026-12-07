package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.application.port.SesionRepositorio;
import juegaYa.Usuarios.domain.model.Sesion;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/** Adaptador del puerto SesionRepositorio con Spring Data JPA. */
@Repository
class SesionRepositorioJpa implements SesionRepositorio {

    private final SesionJpa jpa;

    SesionRepositorioJpa(SesionJpa jpa) {
        this.jpa = jpa;
    }

    @Override public Sesion guardar(Sesion sesion) { return jpa.save(sesion); }
    @Override public Optional<Sesion> buscarPorToken(String token) { return jpa.findById(token); }
    @Override public int cerrar(String token, LocalDateTime ahora) { return jpa.cerrar(token, ahora); }
}
