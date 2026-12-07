package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.model.Resena;

import java.util.List;

/** Reglas de las reseñas. */
public final class ReglasResena {

    /** Una reseña necesita autor y entre 1 y 5 estrellas. @throws IllegalArgumentException (HTTP 400) si no los tiene */
    public void validar(Resena resena) {
        boolean autorOk = resena.getAutor() != null && !resena.getAutor().isBlank();
        boolean estrellasOk = resena.getEstrellas() >= 1 && resena.getEstrellas() <= 5;
        if (!autorOk || !estrellasOk) {
            throw new IllegalArgumentException("La reseña no es válida: falta autor o las estrellas no están entre 1 y 5");
        }
    }

    /** Promedio de estrellas de un juego; 0 si aún no tiene reseñas. */
    public float promedioEstrellas(List<Resena> resenas) {
        if (resenas == null || resenas.isEmpty()) return 0f;
        return (float) (resenas.stream().mapToInt(Resena::getEstrellas).sum() / (double) resenas.size());
    }
}
