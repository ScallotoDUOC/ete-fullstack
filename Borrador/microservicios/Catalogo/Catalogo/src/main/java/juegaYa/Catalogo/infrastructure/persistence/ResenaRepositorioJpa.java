package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.application.port.ResenaRepositorio;
import juegaYa.Catalogo.domain.model.Resena;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adaptador del puerto ResenaRepositorio con Spring Data JPA. */
@Repository
class ResenaRepositorioJpa implements ResenaRepositorio {

    private final ResenaJpa jpa;

    ResenaRepositorioJpa(ResenaJpa jpa) {
        this.jpa = jpa;
    }

    @Override public Resena guardar(Resena resena) { return jpa.save(resena); }
    @Override public List<Resena> listarDeJuego(String juegoId) { return jpa.findByJuegoId(juegoId); }
}
