package juegaYa.Catalogo.api;

import juegaYa.Catalogo.api.error.ErrorResponse;
import juegaYa.Catalogo.api.error.ManejadorErrores;
import juegaYa.Catalogo.domain.exception.ConflictoException;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.security.SesionAusenteException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tabla de errores de negocio -> código HTTP. */
class ManejadorErroresTest {

    private final ManejadorErrores m = new ManejadorErrores();

    private static void esperar(int status, ResponseEntity<ErrorResponse> r, String mensaje) {
        assertEquals(status, r.getStatusCode().value());
        assertEquals(status, r.getBody().status());
        assertEquals(mensaje, r.getBody().mensaje());
        assertNull(r.getBody().errores());
    }

    @Test
    void codigosHttp() {
        esperar(401, m.sinSesion(new SesionAusenteException()), "Debes iniciar sesión");
        esperar(404, m.noEncontrado(new RecursoNoEncontradoException("no hay")), "no hay");
        esperar(409, m.conflicto(new ConflictoException("ocupado")), "ocupado");
        esperar(400, m.argumentoInvalido(new IllegalArgumentException("mal")), "mal");
    }

    @Test
    @DisplayName("un error inesperado responde 500 genérico y no filtra el mensaje interno")
    void inesperado() {
        var r = m.inesperado(new RuntimeException("clave de la base = secreto"));
        esperar(500, r, "Ocurrió un error inesperado");
        assertFalse(r.getBody().mensaje().contains("secreto"));
    }
}
