package juegaYa.Catalogo.domain.exception;

/** Se intentó algo que choca con el estado actual (p. ej. bloquear una fecha ya ocupada) -> HTTP 409. */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
