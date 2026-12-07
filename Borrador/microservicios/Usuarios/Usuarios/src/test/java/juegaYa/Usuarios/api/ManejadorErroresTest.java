package juegaYa.Usuarios.api;

import juegaYa.Usuarios.api.error.ErrorResponse;
import juegaYa.Usuarios.api.error.ManejadorErrores;
import juegaYa.Usuarios.domain.exception.AutenticacionException;
import juegaYa.Usuarios.domain.exception.EmailYaRegistradoException;
import juegaYa.Usuarios.domain.exception.RutYaRegistradoException;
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
        esperar(401, m.autenticacion(new AutenticacionException("no")), "no");
        esperar(409, m.duplicado(new EmailYaRegistradoException("a@x.cl")), new EmailYaRegistradoException("a@x.cl").getMessage());
        esperar(409, m.duplicado(new RutYaRegistradoException("1-9")), new RutYaRegistradoException("1-9").getMessage());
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
