package juegaYa.Catalogo.application.port;

import juegaYa.Catalogo.domain.model.Juego;

import java.util.List;
import java.util.Optional;

/** Puerto de salida: dónde se guardan los juegos (JPA en infrastructure.persistence). */
public interface JuegoRepositorio {
    Juego guardar(Juego juego);
    Optional<Juego> buscarPorId(String id);
    boolean existe(String id);
    void eliminar(String id);
    List<Juego> listar();
    long contar();
}
