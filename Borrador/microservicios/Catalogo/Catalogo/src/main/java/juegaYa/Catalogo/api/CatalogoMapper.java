package juegaYa.Catalogo.api;

import juegaYa.Catalogo.api.dto.BloqueoResponse;
import juegaYa.Catalogo.api.dto.JuegoRequest;
import juegaYa.Catalogo.api.dto.JuegoResponse;
import juegaYa.Catalogo.api.dto.ResenaRequest;
import juegaYa.Catalogo.api.dto.ResenaResponse;
import juegaYa.Catalogo.application.JuegoDetalle;
import juegaYa.Catalogo.application.comando.DatosJuego;
import juegaYa.Catalogo.application.comando.NuevaResena;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.Resena;

import java.util.List;

/** Traduce entre el dominio y los DTO de la API (la API nunca expone las entidades JPA directamente). */
public final class CatalogoMapper {

    private CatalogoMapper() { }

    public static JuegoResponse aRespuesta(JuegoDetalle d) {
        Juego j = d.juego();
        return new JuegoResponse(j.getId(), j.getNombre(), j.getCategoria(), j.getPrecioJornada(), j.getDescripcion(),
                j.getImagenUrl(), j.getCapacidad(), j.isActivo(),
                d.resenas().stream().map(CatalogoMapper::aRespuesta).toList(),
                d.bloqueos().stream().map(CatalogoMapper::aRespuesta).toList());
    }

    /** Un juego recién guardado, sin reseñas ni bloqueos. */
    public static JuegoResponse aRespuesta(Juego j) {
        return aRespuesta(new JuegoDetalle(j, List.of(), List.of()));
    }

    public static ResenaResponse aRespuesta(Resena r) {
        return new ResenaResponse(r.getId(), r.getJuegoId(), r.getUsuarioId(), r.getAutor(), r.getEstrellas(), r.getComentario(), r.getFecha());
    }

    public static BloqueoResponse aRespuesta(BloqueoFecha b) {
        return new BloqueoResponse(b.getId(), b.getJuegoId(), b.getFecha(), b.getMotivo(), b.getReservaId());
    }

    public static DatosJuego aComando(JuegoRequest r) {
        return new DatosJuego(r.nombre(), r.categoria(), r.precioJornada(), r.descripcion(), r.imagenUrl(), r.capacidad(), r.activo());
    }

    /** El usuario autor viene de la sesión (token), no del cuerpo de la petición. */
    public static NuevaResena aComando(ResenaRequest r, int usuarioIdDeLaSesion) {
        return new NuevaResena(usuarioIdDeLaSesion, r.autor(), r.estrellas(), r.comentario(), r.fecha());
    }
}
