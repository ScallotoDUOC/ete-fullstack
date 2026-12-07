package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.application.CatalogoService;
import juegaYa.Catalogo.application.comando.DatosJuego;
import juegaYa.Catalogo.application.comando.NuevaResena;
import juegaYa.Catalogo.domain.exception.ConflictoException;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración: contexto completo de Spring + JPA/Hibernate reales sobre H2 en memoria (no necesita MySQL).
 * Comprueba el mapeo de tablas, la carga de datos iniciales y el flujo de bloqueos contra una base de verdad.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalogo_it;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CatalogoIntegracionTest {

    private static final LocalDate DIA = LocalDate.now().plusDays(30);

    @Autowired CatalogoService catalogo;
    @Autowired BloqueoFechaJpa bloqueosJpa;

    @Test
    @DisplayName("al arrancar se cargan los 5 juegos de fábrica con 3 reseñas")
    void datosIniciales() {
        var todos = catalogo.listar(null, null, null, false);
        assertTrue(todos.size() >= 5);
        var castillo = catalogo.obtener("castillo-aventura");
        assertEquals(45000, castillo.juego().getPrecioJornada());
        assertEquals(1, castillo.resenas().size());
    }

    @Test
    @DisplayName("crear, ocultar (solo lo ve el administrador), reseñar y eliminar")
    void ciclo() {
        var creado = catalogo.crear(new DatosJuego("Juego de Prueba", Categoria.EXTERIOR, 12000, "d", null, "3", true));
        assertEquals("juego-de-prueba", creado.getId());
        catalogo.agregarResena("juego-de-prueba", new NuevaResena(5, "Ana", 4, "ok", null));
        assertEquals(1, catalogo.obtener("juego-de-prueba").resenas().size());

        catalogo.editar("juego-de-prueba", new DatosJuego("Juego de Prueba", Categoria.EXTERIOR, 12000, "d", null, "3", false));
        assertFalse(catalogo.listar(null, "prueba", null, false).stream().anyMatch(d -> d.juego().getId().equals("juego-de-prueba")));
        assertTrue(catalogo.listar(null, "prueba", null, true).stream().anyMatch(d -> d.juego().getId().equals("juego-de-prueba")));

        assertTrue(catalogo.eliminar("juego-de-prueba"));
        assertFalse(catalogo.eliminar("juego-de-prueba"));
    }

    @Test
    @DisplayName("bloqueos: uno por juego y día, disponibilidad y liberación por pedido")
    void bloqueos() {
        BloqueoFecha b = catalogo.bloquear("hockey", DIA, 501);
        assertEquals(MotivoBloqueo.RESERVA, b.getMotivo());
        assertThrows(ConflictoException.class, () -> catalogo.bloquear("hockey", DIA, null));
        assertFalse(catalogo.juegosDisponibles(DIA).stream().anyMatch(d -> d.juego().getId().equals("hockey")));
        assertTrue(catalogo.juegosDisponibles(DIA).stream().anyMatch(d -> d.juego().getId().equals("taca-taca")));

        catalogo.liberar(501);
        assertTrue(bloqueosJpa.findByReservaId(501).isEmpty());
        assertTrue(catalogo.juegosDisponibles(DIA).stream().anyMatch(d -> d.juego().getId().equals("hockey")));
    }
}
