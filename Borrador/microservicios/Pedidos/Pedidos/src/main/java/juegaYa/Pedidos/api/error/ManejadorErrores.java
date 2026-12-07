package juegaYa.Pedidos.api.error;

import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.exception.ReservaOcupadaException;
import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import juegaYa.Pedidos.security.SesionAusenteException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Único lugar que decide qué código HTTP corresponde a cada error del negocio. Así los controladores y servicios
 * lanzan excepciones con significado y nunca construyen respuestas de error a mano.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(SesionAusenteException.class)
    public ResponseEntity<ErrorResponse> sinSesion(SesionAusenteException e) {
        return respuesta(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ErrorResponse> accesoDenegado(AccesoDenegadoException e) {
        return respuesta(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(PedidoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrado(PedidoNoEncontradoException e) {
        return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({EstadoInvalidoException.class, ReservaOcupadaException.class})
    public ResponseEntity<ErrorResponse> conflicto(RuntimeException e) {
        return respuesta(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ErrorResponse> noDisponible(ServicioNoDisponibleException e) {
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> datosInvalidos(IllegalArgumentException e) {
        return respuesta(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    /** Red de seguridad: el detalle se registra en el log, pero al cliente nunca se le filtra la traza ni el mensaje interno. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> inesperado(Exception e) {
        log.error("Error inesperado (se devuelve 500 al cliente): {}", e.toString(), e);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    private ResponseEntity<ErrorResponse> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(ErrorResponse.de(status.value(), status.getReasonPhrase(), mensaje));
    }
}
