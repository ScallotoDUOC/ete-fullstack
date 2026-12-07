package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.application.port.FavoritoRepositorio;
import juegaYa.Usuarios.domain.model.Favorito;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Adaptador del puerto FavoritoRepositorio con Spring Data JPA. */
@Repository
class FavoritoRepositorioJpa implements FavoritoRepositorio {

    private final FavoritoJpa jpa;

    FavoritoRepositorioJpa(FavoritoJpa jpa) {
        this.jpa = jpa;
    }

    @Override public List<Favorito> listarDe(int usuarioId) { return jpa.findByUsuarioId(usuarioId); }
    @Override public boolean existe(int usuarioId, String juegoId) { return jpa.existsByUsuarioIdAndJuegoId(usuarioId, juegoId); }
    @Override public Favorito guardar(Favorito favorito) { return jpa.save(favorito); }

    /** Los DELETE derivados de Spring Data exigen transacción: dentro de un caso de uso se une a la existente. */
    @Override
    @Transactional
    public void eliminar(int usuarioId, String juegoId) { jpa.deleteByUsuarioIdAndJuegoId(usuarioId, juegoId); }
}
