package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.RangoPrecio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static juegaYa.Catalogo.support.Fakes.juego;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiltroJuegosTest {

    private final FiltroJuegos filtro = new FiltroJuegos();
    private List<Juego> todos;

    @BeforeEach
    void datos() {
        todos = List.of(
                juego("castillo", "Castillo Aventura", Categoria.INFLABLE, 45000, true),
                juego("tobogan", "Tobogán Jungla", Categoria.ACUATICO, 95000, true),
                juego("hockey", "Hockey", Categoria.INTERIOR, 70000, true),
                juego("oculto", "Castillo Oculto", Categoria.INFLABLE, 30000, false));
    }

    private List<String> ids(List<Juego> js) { return js.stream().map(Juego::getId).toList(); }

    @Test
    @DisplayName("sin filtros solo salen los activos")
    void soloActivos() {
        assertEquals(List.of("castillo", "tobogan", "hockey"), ids(filtro.filtrar(todos, false, null, null, null)));
    }

    @Test
    @DisplayName("el administrador puede pedir también los inactivos")
    void incluirInactivos() {
        assertEquals(4, filtro.filtrar(todos, true, null, null, null).size());
    }

    @Test
    void porCategoriaTextoYPrecio() {
        assertEquals(List.of("castillo"), ids(filtro.filtrar(todos, false, Categoria.INFLABLE, null, null)));
        assertEquals(List.of("castillo"), ids(filtro.filtrar(todos, false, null, "  CAST ", null)));
        assertEquals(List.of("tobogan", "hockey"), ids(filtro.filtrar(todos, false, null, null, new RangoPrecio(60000, null))));
        assertEquals(List.of("castillo"), ids(filtro.filtrar(todos, false, null, null, new RangoPrecio(null, 50000))));
        assertEquals(List.of("hockey"), ids(filtro.filtrar(todos, false, Categoria.INTERIOR, "ho", new RangoPrecio(70000, 70000))));
        assertTrue(filtro.filtrar(todos, false, Categoria.EXTERIOR, null, null).isEmpty());
    }

    @Test
    void rangoIncluyeLosExtremos() {
        RangoPrecio r = new RangoPrecio(10, 20);
        assertTrue(r.contiene(10));
        assertTrue(r.contiene(20));
        assertFalse(r.contiene(9));
        assertFalse(r.contiene(21));
    }
}
