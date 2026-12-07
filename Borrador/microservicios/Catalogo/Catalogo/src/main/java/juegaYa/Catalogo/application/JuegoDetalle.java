package juegaYa.Catalogo.application;

import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.Resena;

import java.util.List;

/**
 * Un juego junto con los datos que viven en otras tablas. Cada consulta llena solo lo que necesita (como siempre lo
 * hizo la API): el listado trae reseñas, "disponibles" trae bloqueos y el detalle trae ambos.
 */
public record JuegoDetalle(Juego juego, List<Resena> resenas, List<BloqueoFecha> bloqueos) {

    static JuegoDetalle conResenas(Juego j, List<Resena> resenas) { return new JuegoDetalle(j, resenas, List.of()); }
    static JuegoDetalle conBloqueos(Juego j, List<BloqueoFecha> bloqueos) { return new JuegoDetalle(j, List.of(), bloqueos); }
}
