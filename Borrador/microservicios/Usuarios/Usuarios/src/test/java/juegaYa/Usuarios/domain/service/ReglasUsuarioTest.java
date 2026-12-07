package juegaYa.Usuarios.domain.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReglasUsuarioTest {

    private final ReglasUsuario reglas = new ReglasUsuario();

    @Test
    void registroValido() {
        assertDoesNotThrow(() -> reglas.validarRegistro("Ana", "ana@x.cl", "123456"));
    }

    @Test
    void registroInvalido() {
        assertEquals("El nombre es obligatorio", assertThrows(IllegalArgumentException.class, () -> reglas.validarRegistro(" ", "a@x.cl", "123456")).getMessage());
        assertEquals("El email no es válido", assertThrows(IllegalArgumentException.class, () -> reglas.validarRegistro("Ana", "sin-arroba", "123456")).getMessage());
        assertEquals("El email no es válido", assertThrows(IllegalArgumentException.class, () -> reglas.validarRegistro("Ana", null, "123456")).getMessage());
        assertEquals("La contraseña debe tener al menos 6 caracteres", assertThrows(IllegalArgumentException.class, () -> reglas.validarRegistro("Ana", "a@x.cl", "12345")).getMessage());
    }

    @Test
    void emailSeNormaliza() {
        assertEquals("ana@x.cl", reglas.normalizarEmail("  Ana@X.CL "));
    }

    @Test
    void opcionalesVaciosSonNull() {
        assertNull(reglas.limpiarOpcional(null));
        assertNull(reglas.limpiarOpcional("   "));
        assertEquals("Calle 1", reglas.limpiarOpcional(" Calle 1 "));
    }
}
