package juegaYa.Pedidos.infrastructure.persistence;

import juegaYa.Pedidos.application.PedidoService;
import juegaYa.Pedidos.application.comando.NuevoItem;
import juegaYa.Pedidos.application.port.CandadoReservaRepositorio;
import juegaYa.Pedidos.application.port.CatalogoPort;
import juegaYa.Pedidos.domain.exception.ReservaOcupadaException;
import juegaYa.Pedidos.domain.model.Comuna;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.Descuento;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.EstadoReserva;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.SlotReserva;
import juegaYa.Pedidos.domain.service.CalculadoraPedido;
import juegaYa.Pedidos.security.Sesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración: contexto de Spring completo + JPA/Hibernate reales sobre H2 en memoria (no necesita MySQL).
 * Comprueba lo que las pruebas con dobles no pueden: que el mapeo de tablas y columnas es válido, que la restricción
 * UNIQUE(juego_id, fecha) realmente impide reservar dos veces lo mismo y que el flujo completo persiste cada estado.
 * Solo el Catálogo (otro servicio por HTTP) se reemplaza por un doble con precio fijo.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pedidos_it;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PedidoIntegracionTest {

    @TestConfiguration
    static class ConfigDePrueba {
        /** El Catálogo real es otro microservicio; aquí cualquier juego cuesta $15.000 la hora. */
        @Bean
        @Primary
        CatalogoPort catalogoFijo() {
            return juegoId -> 15000;
        }
    }

    private static final Sesion DUENIO = new Sesion("5", "CLIENTE");
    private static final Sesion ADMIN = new Sesion("1", "ADMINISTRADOR");
    private static final LocalDate FECHA = LocalDate.now().plusDays(20);

    @Autowired PedidoService service;
    @Autowired PedidoJpa pedidosJpa;
    @Autowired SlotReservaJpa slotsJpa;
    @Autowired CandadoReservaRepositorio candados;

    @BeforeEach
    void limpiar() {
        slotsJpa.deleteAll();
        pedidosJpa.deleteAll();
    }

    @Test
    @DisplayName("el contexto arranca: beans, mapeo JPA y tablas se crean sin errores")
    void contextoCarga() {
        assertNotNull(service);
    }

    @Test
    @DisplayName("flujo completo persistido: borrador -> juego -> confirmar -> token -> pagado")
    void flujoCompleto() {
        Pedido borrador = service.crearBorrador(DUENIO, 5);
        service.agregarItem(DUENIO, borrador.getId(), new NuevoItem("castillo", FECHA, 6));
        service.confirmar(DUENIO, borrador.getId(), new DatosEntrega("Ana", "911112222", "Calle 1", "timbre"));
        assertNotNull(service.emitirTokenCobro(DUENIO, borrador.getId()));
        service.marcarPagado(ADMIN, borrador.getId());

        Pedido guardado = pedidosJpa.findById(borrador.getId()).orElseThrow();
        assertEquals(EstadoPedido.CONFIRMADO, guardado.getEstado());
        assertEquals(90000, guardado.getTotal());
        assertTrue(guardado.getCodigo().startsWith("PED-"));
        assertEquals("Ana", guardado.getEntrega().getNombre());
        assertEquals("timbre", guardado.getEntrega().getIndicaciones());
        assertEquals(1, guardado.getItems().size());
        assertEquals(EstadoReserva.CONFIRMADA, guardado.getItems().get(0).getEstado());
        assertNull(guardado.getComuna());
        assertNull(guardado.getDescuentoAplicado());
        // el candado quedó permanente (sin vencimiento) al confirmar
        assertNull(slotsJpa.findByJuegoIdAndFecha("castillo", FECHA).orElseThrow().getExpira());
    }

    @Test
    @DisplayName("dos clientes no pueden reservar el mismo juego el mismo día")
    void noSePuedeReservarDosVeces() {
        Pedido a = service.crearBorrador(DUENIO, 5);
        Pedido b = service.crearBorrador(new Sesion("6", "CLIENTE"), 6);
        service.agregarItem(DUENIO, a.getId(), new NuevoItem("castillo", FECHA, 4));
        assertThrows(ReservaOcupadaException.class,
                () -> service.agregarItem(new Sesion("6", "CLIENTE"), b.getId(), new NuevoItem("castillo", FECHA, 4)));
        // y el segundo pedido quedó sin juegos (la transacción se deshizo)
        assertTrue(pedidosJpa.findById(b.getId()).orElseThrow().getItems().isEmpty());
    }

    @Test
    @DisplayName("la restricción UNIQUE de la base es la que decide una carrera: el segundo INSERT devuelve false")
    void restriccionUnique() {
        assertTrue(candados.intentarTomar(new SlotReserva("tobogan", FECHA, 1, LocalDateTime.now().plusMinutes(15))));
        assertFalse(candados.intentarTomar(new SlotReserva("tobogan", FECHA, 2, LocalDateTime.now().plusMinutes(15))));
        assertEquals(1, slotsJpa.count());
    }

    @Test
    @DisplayName("los candados vencidos se borran de verdad; los permanentes no")
    void liberarVencidos() {
        candados.intentarTomar(new SlotReserva("a", FECHA, 1, LocalDateTime.now().minusMinutes(1)));
        candados.intentarTomar(new SlotReserva("b", FECHA, 2, null));
        candados.liberarVencidos(LocalDateTime.now());
        assertFalse(candados.buscar("a", FECHA).isPresent());
        assertTrue(candados.buscar("b", FECHA).isPresent());
    }

    @Test
    @DisplayName("comuna y descuento (columnas comuna_* y desc_*) se guardan y se leen de vuelta")
    void comunaYDescuentoPersisten() {
        Pedido p = service.crearBorrador(DUENIO, 5);
        service.agregarItem(DUENIO, p.getId(), new NuevoItem("castillo", FECHA, 6));
        Pedido cargado = pedidosJpa.findById(p.getId()).orElseThrow();
        cargado.setComuna(new Comuna("Maipú", 5000));
        cargado.setDescuentoAplicado(new Descuento("JUEGA10", Descuento.PORCENTAJE, 10, true));
        new CalculadoraPedido().recalcular(cargado);
        pedidosJpa.save(cargado);

        Pedido releido = pedidosJpa.findById(p.getId()).orElseThrow();
        assertEquals("Maipú", releido.getComuna().getNombre());
        assertEquals(5000, releido.getComuna().getTarifaTransporte().intValue());
        assertEquals("JUEGA10", releido.getDescuentoAplicado().getCodigo());
        assertEquals(9000, releido.getDescuento());
        assertEquals(90000 + 5000 - 9000, releido.getTotal());
    }

    @Test
    @DisplayName("un usuario solo conserva un borrador aunque pida crearlo varias veces")
    void unSoloBorrador() {
        Pedido primero = service.crearBorrador(DUENIO, 5);
        Pedido segundo = service.crearBorrador(DUENIO, 5);
        assertEquals(primero.getId(), segundo.getId());
        assertEquals(1, pedidosJpa.count());
    }
}
