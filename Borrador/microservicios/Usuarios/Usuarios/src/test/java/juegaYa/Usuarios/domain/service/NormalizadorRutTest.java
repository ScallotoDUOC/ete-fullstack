package juegaYa.Usuarios.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NormalizadorRutTest {

    private final NormalizadorRut rut = new NormalizadorRut();

    @Test
    @DisplayName("acepta distintos formatos y devuelve siempre 'cuerpo-dv'")
    void formatos() {
        assertEquals("12345678-5", rut.normalizar("12.345.678-5"));
        assertEquals("12345678-5", rut.normalizar("12345678-5"));
        assertEquals("12345678-5", rut.normalizar(" 123456785 "));
        assertEquals("11111111-1", rut.normalizar("11.111.111-1"));
    }

    @Test
    void digitoVerificadorKyCero() {
        assertEquals("10000013-K", rut.normalizar("10000013-k"));
        assertEquals("6000000-K", rut.normalizar("6.000.000-K"));
    }

    @Test
    void quitaCerosAIzquierda() {
        assertEquals("4-3", rut.normalizar("004-3"));
    }

    @Test
    void rechazaDigitoVerificadorIncorrecto() {
        var e = assertThrows(IllegalArgumentException.class, () -> rut.normalizar("12345678-9"));
        assertEquals("El RUT no es válido (dígito verificador incorrecto)", e.getMessage());
    }

    @Test
    void rechazaVacioLetrasYLargos() {
        assertEquals("El RUT es obligatorio", assertThrows(IllegalArgumentException.class, () -> rut.normalizar(null)).getMessage());
        assertEquals("El RUT es obligatorio", assertThrows(IllegalArgumentException.class, () -> rut.normalizar("  ")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> rut.normalizar("A234567-8"));
        assertThrows(IllegalArgumentException.class, () -> rut.normalizar("5"));
        assertThrows(IllegalArgumentException.class, () -> rut.normalizar("1234567890-1"));
    }
}
