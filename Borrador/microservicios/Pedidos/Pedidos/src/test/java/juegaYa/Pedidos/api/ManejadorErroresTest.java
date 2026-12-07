package juegaYa.Pedidos.api;

import juegaYa.Pedidos.api.error.ErrorResponse;
import juegaYa.Pedidos.api.error.ManejadorErrores;
import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.exception.ReservaOcupadaException;
import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import juegaYa.Pedidos.security.SesionAusenteException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Tabla de errores de negocio -> código HTTP. */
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
        esperar(404, m.noEncontrado(new PedidoNoEncontradoException(9)), "Pedido no encontrado: 9");
        esperar(409, m.conflicto(new EstadoInvalidoException("estado")), "estado");
        esperar(409, m.conflicto(new ReservaOcupadaException("ocupado")), "ocupado");
        esperar(503, m.noDisponible(new ServicioNoDisponibleException("caído")), "caído");
        esperar(400, m.datosInvalidos(new IllegalArgumentException("mal")), "mal");
    }

    @Test
    @DisplayName("un error inesperado responde 500 genérico y no filtra el mensaje interno")
    void inesperado() {
        var r = m.inesperado(new RuntimeException("password de la base = secreto"));
        esperar(500, r, "Error interno del servidor");
        assertFalse(r.getBody().mensaje().contains("secreto"));
    }
}
