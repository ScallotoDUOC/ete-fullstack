package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.model.Resena;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReglasResenaTest {

    private final ReglasResena reglas = new ReglasResena();

    private static Resena r(String autor, int estrellas) {
        return new Resena("j", 1, autor, estrellas, null, LocalDate.of(2030, 1, 1));
    }

    @Test
    void validas() {
        assertDoesNotThrow(() -> reglas.validar(r("Ana", 1)));
        assertDoesNotThrow(() -> reglas.validar(r("Ana", 5)));
    }

    @Test
    void invalidas() {
        assertThrows(IllegalArgumentException.class, () -> reglas.validar(r("", 3)));
        assertThrows(IllegalArgumentException.class, () -> reglas.validar(r(null, 3)));
        assertThrows(IllegalArgumentException.class, () -> reglas.validar(r("Ana", 0)));
        assertThrows(IllegalArgumentException.class, () -> reglas.validar(r("Ana", 6)));
    }

    @Test
    void promedio() {
        assertEquals(0f, reglas.promedioEstrellas(List.of()));
        assertEquals(0f, reglas.promedioEstrellas(null));
        assertEquals(4.5f, reglas.promedioEstrellas(List.of(r("a", 4), r("b", 5))));
    }
}
