package juegaYa.Catalogo.domain.service;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeneradorIdJuegoTest {

    private final GeneradorIdJuego gen = new GeneradorIdJuego();

    @Test
    void slugSinAcentosNiSignos() {
        assertEquals("castillo-aventura", gen.generar("Castillo Aventura", id -> false));
        assertEquals("tobogan-jungla", gen.generar("  Tobogán  Jungla!! ", id -> false));
        assertEquals("ano-nuevo-2", gen.generar("Año-Nuevo 2", id -> false));
    }

    @Test
    void sinLetrasUsaJuego() {
        assertEquals("juego", gen.generar("!!!", id -> false));
        assertEquals("juego", gen.generar(null, id -> false));
        assertEquals("juego", gen.generar("   ", id -> false));
    }

    @Test
    void sufijoSiYaExiste() {
        Set<String> usados = Set.of("hockey", "hockey-2", "hockey-3");
        assertEquals("hockey-4", gen.generar("Hockey", usados::contains));
        assertEquals("taca-taca", gen.generar("Taca taca", usados::contains));
    }
}
