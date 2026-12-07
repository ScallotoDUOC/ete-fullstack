package juegaYa.Catalogo.api;

import juegaYa.Catalogo.api.dto.JuegoRequest;
import juegaYa.Catalogo.api.dto.JuegoResponse;
import juegaYa.Catalogo.api.dto.ResenaRequest;
import juegaYa.Catalogo.application.CatalogoService;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;
import juegaYa.Catalogo.domain.service.FiltroJuegos;
import juegaYa.Catalogo.domain.service.GeneradorIdJuego;
import juegaYa.Catalogo.domain.service.ReglasBloqueo;
import juegaYa.Catalogo.domain.service.ReglasResena;
import juegaYa.Catalogo.security.JwtFiltro;
import juegaYa.Catalogo.security.Sesion;
import juegaYa.Catalogo.security.SesionAusenteException;
import juegaYa.Catalogo.support.Fakes.BloqueosEnMemoria;
import juegaYa.Catalogo.support.Fakes.JuegosEnMemoria;
import juegaYa.Catalogo.support.Fakes.ResenasEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDate;
import java.util.List;

import static juegaYa.Catalogo.support.Fakes.HOY;
import static juegaYa.Catalogo.support.Fakes.RELOJ;
import static juegaYa.Catalogo.support.Fakes.juego;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Capa HTTP con el caso de uso real y puertos en memoria: rutas, códigos y forma de las respuestas. */
class CatalogoControllerTest {

    private static final LocalDate DIA = LocalDate.of(2030, 3, 10);

    private JuegosEnMemoria juegos;
    private BloqueosEnMemoria bloqueos;
    private CatalogoController controller;

    @BeforeEach
    void preparar() {
        juegos = new JuegosEnMemoria();
        bloqueos = new BloqueosEnMemoria();
        controller = new CatalogoController(new CatalogoService(juegos, new ResenasEnMemoria(), bloqueos, new FiltroJuegos(),
                new GeneradorIdJuego(), new ReglasResena(), new ReglasBloqueo(), RELOJ));
        juegos.guardar(juego("castillo", "Castillo", Categoria.INFLABLE, 45000, true));
        juegos.guardar(juego("oculto", "Oculto", Categoria.INTERIOR, 20000, false));
    }

    private static MockHttpServletRequest conSesion(String id, String rol) {
        MockHttpServletRequest r = new MockHttpServletRequest("GET", "/api/catalogo");
        r.setAttribute(JwtFiltro.ATRIBUTO_SESION, new Sesion(id, rol));
        return r;
    }

    private static MockHttpServletRequest sinSesion() {
        return new MockHttpServletRequest("GET", "/api/catalogo");
    }

    private static JuegoRequest nuevo(String nombre) {
        return new JuegoRequest(nombre, Categoria.EXTERIOR, 30000, "d", null, "4", true);
    }

    @Test
    void listarPublicoSoloActivos() {
        List<JuegoResponse> r = controller.listar(null, null, null, null, false, sinSesion());
        assertEquals(1, r.size());
        assertEquals("castillo", r.get(0).id());
        assertEquals(45000, r.get(0).precioJornada());
        assertTrue(r.get(0).activo());
    }

    @Test
    @DisplayName("incluirInactivos solo lo respeta si quien llama es administrador (el filtro ya rechaza a los demás)")
    void incluirInactivos() {
        assertEquals(2, controller.listar(null, null, null, null, true, conSesion("1", "ADMINISTRADOR")).size());
        assertEquals(1, controller.listar(null, null, null, null, true, conSesion("5", "CLIENTE")).size());
        assertEquals(1, controller.listar(null, null, null, null, true, sinSesion()).size());
    }

    @Test
    void listarConFiltrosDePrecio() {
        assertEquals(1, controller.listar(null, null, 40000, null, false, sinSesion()).size());
        assertEquals(0, controller.listar(null, null, null, 40000, false, sinSesion()).size());
        assertEquals(0, controller.listar(Categoria.ACUATICO, null, null, null, false, sinSesion()).size());
    }

    @Test
    void obtenerYDisponibles() {
        assertEquals("Castillo", controller.obtener("castillo").nombre());
        assertThrows(RecursoNoEncontradoException.class, () -> controller.obtener("nada"));
        controller.bloquear("castillo", DIA, 4);
        assertEquals(0, controller.disponibles(DIA).size());
        assertEquals(1, controller.disponibles(DIA.plusDays(1)).size());
    }

    @Test
    void crearEditarEliminar() {
        var creado = controller.crear(nuevo("Piscina"));
        assertEquals(HttpStatus.CREATED, creado.getStatusCode());
        assertEquals("piscina", creado.getBody().id());
        assertTrue(creado.getBody().resenas().isEmpty());
        assertEquals("Piscina 2", controller.editar("piscina", nuevo("Piscina 2")).nombre());
        assertEquals(HttpStatus.NO_CONTENT, controller.eliminar("piscina").getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.eliminar("piscina").getStatusCode());
    }

    @Test
    @DisplayName("la reseña se firma con el usuario del token, no con el usuarioId del cuerpo")
    void resenaUsaLaSesion() {
        var r = controller.agregarResena("castillo", new ResenaRequest(999, "Ana", 5, "bien", null), conSesion("7", "CLIENTE"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        assertEquals(7, r.getBody().usuarioId());
        assertEquals(HOY, r.getBody().fecha());
        assertEquals(1, controller.obtener("castillo").resenas().size());
    }

    @Test
    void resenaSinSesionEs401() {
        assertThrows(SesionAusenteException.class, () -> controller.agregarResena("castillo", new ResenaRequest(1, "Ana", 5, null, null), sinSesion()));
    }

    @Test
    void bloquearYLiberar() {
        var b = controller.bloquear("castillo", DIA, null);
        assertEquals(HttpStatus.CREATED, b.getStatusCode());
        assertEquals(MotivoBloqueo.MANUAL, b.getBody().motivo());
        assertEquals(HttpStatus.NO_CONTENT, controller.desbloquear("castillo", DIA).getStatusCode());
        controller.bloquear("castillo", DIA, 8);
        assertEquals(HttpStatus.NO_CONTENT, controller.liberar(8).getStatusCode());
        assertTrue(bloqueos.datos.isEmpty());
    }
}
