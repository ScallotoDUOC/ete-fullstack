package juegaYa.Catalogo.domain.exception;

/** El juego (u otro recurso) pedido no existe -> HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
