package juegaYa.Pagos.api;

import juegaYa.Pagos.api.error.ErrorResponse;
import juegaYa.Pagos.api.error.ManejadorErrores;
import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.security.SesionAusenteException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ManejadorErroresTest {

    private final ManejadorErrores m = new ManejadorErrores();

    private static void esperar(int status, ResponseEntity<ErrorResponse> r, String mensaje) {
        assertEquals(status, r.getStatusCode().value());
        assertEquals(status, r.getBody().status());
        assertEquals(mensaje, r.getBody().mensaje());
    }

    @Test
    void codigosHttp() {
        esperar(401, m.sinSesion(new SesionAusenteException()), "Debes iniciar sesión");
        esperar(403, m.accesoDenegado(new AccesoDenegadoException("no")), "no");
        esperar(404, m.noEncontrado(PagoNoEncontradoException.porId(9)), "Pago no encontrado: 9");
        esperar(409, m.conflicto(new EstadoPagoInvalidoException("estado")), "estado");
        esperar(400, m.datosInvalidos(new IllegalArgumentException("mal")), "mal");
    }

    @Test
    @DisplayName("un error inesperado responde 500 genérico y no filtra el detalle interno")
    void inesperado() {
        var r = m.inesperado(new RuntimeException("clave de la base = secreto"));
        esperar(500, r, "Error interno del servidor");
        assertFalse(r.getBody().mensaje().contains("secreto"));
    }
}
