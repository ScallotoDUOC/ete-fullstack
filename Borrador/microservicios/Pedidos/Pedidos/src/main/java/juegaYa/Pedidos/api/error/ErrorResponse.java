package juegaYa.Pedidos.api.error;

import java.time.LocalDateTime;

/** Cuerpo JSON uniforme de todos los errores. El frontend muestra {@code mensaje}. */
public record ErrorResponse(LocalDateTime fecha, int status, String error, String mensaje) {

    public static ErrorResponse de(int status, String error, String mensaje) {
        return new ErrorResponse(LocalDateTime.now(), status, error, mensaje);
    }
}
