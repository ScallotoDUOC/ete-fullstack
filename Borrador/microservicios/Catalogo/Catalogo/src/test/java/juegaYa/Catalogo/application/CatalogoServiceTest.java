package juegaYa.Catalogo.application;

import juegaYa.Catalogo.application.comando.DatosJuego;
import juegaYa.Catalogo.application.comando.NuevaResena;
import juegaYa.Catalogo.domain.exception.ConflictoException;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;
import juegaYa.Catalogo.domain.model.RangoPrecio;
import juegaYa.Catalogo.domain.model.Resena;
import juegaYa.Catalogo.domain.service.FiltroJuegos;
import juegaYa.Catalogo.domain.service.GeneradorIdJuego;
import juegaYa.Catalogo.domain.service.ReglasBloqueo;
import juegaYa.Catalogo.domain.service.ReglasResena;
import juegaYa.Catalogo.support.Fakes.BloqueosEnMemoria;
import juegaYa.Catalogo.support.Fakes.JuegosEnMemoria;
import juegaYa.Catalogo.support.Fakes.ResenasEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static juegaYa.Catalogo.support.Fakes.HOY;
import static juegaYa.Catalogo.support.Fakes.RELOJ;
import static juegaYa.Catalogo.support.Fakes.juego;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Casos de uso del catálogo con puertos en memoria y las reglas reales del dominio. */
class CatalogoServiceTest {

    private static final LocalDate DIA = LocalDate.of(2030, 3, 10);

    private JuegosEnMemoria juegos;
    private ResenasEnMemoria resenas;
    private BloqueosEnMemoria bloqueos;
    private CatalogoService servicio;

    @BeforeEach
    void preparar() {
        juegos = new JuegosEnMemoria();
        resenas = new ResenasEnMemoria();
        bloqueos = new BloqueosEnMemoria();
        servicio = new CatalogoService(juegos, resenas, bloqueos, new FiltroJuegos(), new GeneradorIdJuego(),
                new ReglasResena(), new ReglasBloqueo(), RELOJ);
        juegos.guardar(juego("castillo", "Castillo", Categoria.INFLABLE, 45000, true));
        juegos.guardar(juego("hockey", "Hockey", Categoria.INTERIOR, 70000, true));
        juegos.guardar(juego("oculto", "Oculto", Categoria.INTERIOR, 20000, false));
    }

    private static DatosJuego datos(String nombre, int precio, boolean activo) {
        return new DatosJuego(nombre, Categoria.EXTERIOR, precio, "desc", "http://img", "5 niños", activo);
    }

    // ---------- consultas ----------

    @Test
    void listarTraeResenasPeroNoBloqueos() {
        resenas.guardar(new Resena("castillo", 1, "Ana", 5, "ok", HOY));
        bloqueos.guardar(new BloqueoFecha("castillo", DIA, MotivoBloqueo.MANUAL, null));
        List<JuegoDetalle> r = servicio.listar(null, null, null, false);
        assertEquals(2, r.size());
        JuegoDetalle c = r.get(0);
        assertEquals("castillo", c.juego().getId());
        assertEquals(1, c.resenas().size());
        assertTrue(c.bloqueos().isEmpty());
    }

    @Test
    void listarAplicaFiltrosYVisibilidad() {
        assertEquals(1, servicio.listar(Categoria.INFLABLE, null, null, false).size());
        assertEquals(1, servicio.listar(null, "hoc", null, false).size());
        assertEquals(1, servicio.listar(null, null, new RangoPrecio(60000, null), false).size());
        assertEquals(2, servicio.listar(null, null, null, false).size());
        assertEquals(3, servicio.listar(null, null, null, true).size());
    }

    @Test
    void obtenerTraeResenasYBloqueos() {
        resenas.guardar(new Resena("castillo", 1, "Ana", 4, null, HOY));
        bloqueos.guardar(new BloqueoFecha("castillo", DIA, MotivoBloqueo.MANUAL, null));
        JuegoDetalle d = servicio.obtener("castillo");
        assertEquals(1, d.resenas().size());
        assertEquals(1, d.bloqueos().size());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtener("nada"));
    }

    @Test
    @DisplayName("disponibles: activos y sin bloqueo ese día")
    void disponibles() {
        bloqueos.guardar(new BloqueoFecha("castillo", DIA, MotivoBloqueo.RESERVA, 9));
        assertEquals(List.of("hockey"), servicio.juegosDisponibles(DIA).stream().map(d -> d.juego().getId()).toList());
        assertEquals(2, servicio.juegosDisponibles(DIA.plusDays(1)).size());
    }

    // ---------- administración ----------

    @Test
    void crearGeneraIdUnico() {
        Juego a = servicio.crear(datos("Castillo", 10000, true));
        assertEquals("castillo-2", a.getId());
        Juego b = servicio.crear(datos("Árbol Gigante", 10000, true));
        assertEquals("arbol-gigante", b.getId());
        assertEquals(Categoria.EXTERIOR, b.getCategoria());
        assertTrue(juegos.existe("arbol-gigante"));
    }

    @Test
    void editarReemplazaTodosLosCampos() {
        Juego j = servicio.editar("castillo", datos("Castillo Nuevo", 50000, false));
        assertEquals("castillo", j.getId());
        assertEquals("Castillo Nuevo", j.getNombre());
        assertEquals(50000, j.getPrecioJornada());
        assertEquals("5 niños", j.getCapacidad());
        assertFalse(j.isActivo());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.editar("nada", datos("x", 1, true)));
    }

    @Test
    void eliminar() {
        assertTrue(servicio.eliminar("castillo"));
        assertFalse(juegos.existe("castillo"));
        assertFalse(servicio.eliminar("castillo"));
    }

    // ---------- reseñas ----------

    @Test
    void agregarResenaUsaFechaDeHoyPorDefecto() {
        Resena r = servicio.agregarResena("castillo", new NuevaResena(7, "Ana", 5, "genial", null));
        assertEquals(7, r.getUsuarioId());
        assertEquals("castillo", r.getJuegoId());
        assertEquals(HOY, r.getFecha());
        assertEquals(LocalDate.of(2029, 12, 1), servicio.agregarResena("castillo", new NuevaResena(7, "Ana", 4, null, LocalDate.of(2029, 12, 1))).getFecha());
    }

    @Test
    void resenaInvalidaOJuegoInexistente() {
        assertThrows(IllegalArgumentException.class, () -> servicio.agregarResena("castillo", new NuevaResena(1, " ", 5, null, null)));
        assertThrows(IllegalArgumentException.class, () -> servicio.agregarResena("castillo", new NuevaResena(1, "Ana", 9, null, null)));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.agregarResena("nada", new NuevaResena(1, "Ana", 5, null, null)));
        assertTrue(resenas.datos.isEmpty());
    }

    // ---------- bloqueos ----------

    @Test
    void bloquearConYSinReserva() {
        BloqueoFecha manual = servicio.bloquear("castillo", DIA, null);
        assertEquals(MotivoBloqueo.MANUAL, manual.getMotivo());
        assertNull(manual.getReservaId());
        BloqueoFecha reserva = servicio.bloquear("hockey", DIA, 42);
        assertEquals(MotivoBloqueo.RESERVA, reserva.getMotivo());
        assertEquals(42, reserva.getReservaId());
    }

    @Test
    @DisplayName("no se puede bloquear dos veces el mismo día ni un juego que no existe")
    void bloquearRechazos() {
        servicio.bloquear("castillo", DIA, 1);
        assertThrows(ConflictoException.class, () -> servicio.bloquear("castillo", DIA, null));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.bloquear("nada", DIA, null));
        assertEquals(1, bloqueos.datos.size());
    }

    @Test
    void liberarPorPedido() {
        servicio.bloquear("castillo", DIA, 5);
        servicio.bloquear("hockey", DIA, 5);
        servicio.bloquear("castillo", DIA.plusDays(1), 6);
        servicio.liberar(5);
        assertEquals(1, bloqueos.datos.size());
        assertEquals(6, bloqueos.datos.get(0).getReservaId());
        servicio.liberar(99);
        assertEquals(1, bloqueos.datos.size());
    }

    @Test
    @DisplayName("desbloquear quita el manual pero no el de reserva")
    void desbloquear() {
        servicio.bloquear("castillo", DIA, null);
        servicio.desbloquearFecha("castillo", DIA);
        assertTrue(bloqueos.datos.isEmpty());
        servicio.bloquear("castillo", DIA, 3);
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.desbloquearFecha("castillo", DIA));
        assertEquals(1, bloqueos.datos.size());
    }
}
