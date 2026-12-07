package juegaYa.Usuarios.application.port;

import juegaYa.Usuarios.domain.model.Favorito;

import java.util.List;

/** Puerto de salida: los juegos favoritos de cada usuario. */
public interface FavoritoRepositorio {
    List<Favorito> listarDe(int usuarioId);
    boolean existe(int usuarioId, String juegoId);
    Favorito guardar(Favorito favorito);
    void eliminar(int usuarioId, String juegoId);
}
