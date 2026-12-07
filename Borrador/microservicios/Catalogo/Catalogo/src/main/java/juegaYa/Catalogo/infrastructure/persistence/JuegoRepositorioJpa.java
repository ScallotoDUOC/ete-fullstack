package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.application.port.JuegoRepositorio;
import juegaYa.Catalogo.domain.model.Juego;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adaptador del puerto JuegoRepositorio con Spring Data JPA. */
@Repository
class JuegoRepositorioJpa implements JuegoRepositorio {

    private final JuegoJpa jpa;

    JuegoRepositorioJpa(JuegoJpa jpa) {
        this.jpa = jpa;
    }

    @Override public Juego guardar(Juego juego) { return jpa.save(juego); }
    @Override public Optional<Juego> buscarPorId(String id) { return jpa.findById(id); }
    @Override public boolean existe(String id) { return jpa.existsById(id); }
    @Override public void eliminar(String id) { jpa.deleteById(id); }
    @Override public List<Juego> listar() { return jpa.findAll(); }
    @Override public long contar() { return jpa.count(); }
}
