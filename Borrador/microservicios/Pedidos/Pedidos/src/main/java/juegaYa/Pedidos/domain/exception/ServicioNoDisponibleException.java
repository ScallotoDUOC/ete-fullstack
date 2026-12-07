package juegaYa.Pedidos.domain.exception;

/** Un servicio del que depende este (Catálogo) no respondió o respondió algo inesperado (HTTP 503). */
public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String mensaje) { super(mensaje); }
}
