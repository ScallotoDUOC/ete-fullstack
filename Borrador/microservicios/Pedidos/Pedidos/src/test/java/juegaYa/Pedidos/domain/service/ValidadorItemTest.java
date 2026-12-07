package juegaYa.Pedidos.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pedidos.support.Fakes.HOY;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorItemTest {

    private final ValidadorItem v = new ValidadorItem();

    @Test
    @DisplayName("acepta un item correcto, incluida la fecha de hoy y los límites de horas")
    void valido() {
        assertDoesNotThrow(() -> v.validar("castillo", HOY.plusDays(3), 6, HOY));
        assertDoesNotThrow(() -> v.validar("castillo", HOY, 1, HOY));
        assertDoesNotThrow(() -> v.validar("castillo", HOY, 24, HOY));
    }

    @Test
    void juegoObligatorio() {
        assertEquals("El juego es obligatorio",
                assertThrows(IllegalArgumentException.class, () -> v.validar("  ", HOY, 6, HOY)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> v.validar(null, HOY, 6, HOY));
    }

    @Test
    void fechaObligatoriaYNoPasada() {
        assertEquals("La fecha del evento es obligatoria",
                assertThrows(IllegalArgumentException.class, () -> v.validar("c", null, 6, HOY)).getMessage());
        assertEquals("La fecha del evento ya pasó",
                assertThrows(IllegalArgumentException.class, () -> v.validar("c", HOY.minusDays(1), 6, HOY)).getMessage());
    }

    @Test
    void horasEntre1y24() {
        assertEquals("Las horas deben estar entre 1 y 24",
                assertThrows(IllegalArgumentException.class, () -> v.validar("c", HOY, 0, HOY)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> v.validar("c", HOY, 25, HOY));
    }
}
