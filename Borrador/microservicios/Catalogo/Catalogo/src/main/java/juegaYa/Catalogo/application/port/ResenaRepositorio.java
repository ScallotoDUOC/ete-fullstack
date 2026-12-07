package juegaYa.Catalogo.application.port;

import juegaYa.Catalogo.domain.model.Resena;

import java.util.List;

/** Puerto de salida: las reseñas de los juegos. */
public interface ResenaRepositorio {
    Resena guardar(Resena resena);
    List<Resena> listarDeJuego(String juegoId);
}
