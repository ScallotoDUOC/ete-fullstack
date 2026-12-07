package juegaYa.Pedidos.application;

import juegaYa.Pedidos.application.comando.NuevoItem;
import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.exception.ReservaOcupadaException;
import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.EstadoReserva;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;
import juegaYa.Pedidos.domain.model.SlotReserva;
import juegaYa.Pedidos.domain.service.CalculadoraPedido;
import juegaYa.Pedidos.domain.service.CicloVidaPedido;
import juegaYa.Pedidos.domain.service.ValidadorItem;
import juegaYa.Pedidos.security.Sesion;
import juegaYa.Pedidos.support.Fakes.CandadosEnMemoria;
import juegaYa.Pedidos.support.Fakes.CatalogoFijo;
import juegaYa.Pedidos.support.Fakes.EmisorRegistrador;
import juegaYa.Pedidos.support.Fakes.PedidosEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static juegaYa.Pedidos.support.Fakes.AHORA;
import static juegaYa.Pedidos.support.Fakes.HOY;
import static juegaYa.Pedidos.support.Fakes.RELOJ;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Casos de uso de Pedidos con puertos en memoria (sin base de datos, sin red, sin Spring). */
class PedidoServiceTest {

    private static final LocalDate FECHA = HOY.plusDays(30);
    private static final Sesion DUENIO = new Sesion("5", "CLIENTE");
    private static final Sesion OTRO = new Sesion("6", "CLIENTE");
    private static final Sesion ADMIN = new Sesion("1", "ADMINISTRADOR");
    private static final DatosEntrega ENTREGA = new DatosEntrega("Ana", "911112222", "Calle 1", "");

    private PedidosEnMemoria pedidos;
    private CandadosEnMemoria candados;
    private CatalogoFijo catalogo;
    private EmisorRegistrador emisor;
    private PedidoService service;

    @BeforeEach
    void preparar() {
        pedidos = new PedidosEnMemoria();
        candados = new CandadosEnMemoria();
        catalogo = new CatalogoFijo();
        catalogo.precios.put("castillo", 15000);
        emisor = new EmisorRegistrador();
        CicloVidaPedido ciclo = new CicloVidaPedido(new CalculadoraPedido(), () -> "PED-TEST0001");
        service = new PedidoService(pedidos, candados, catalogo, emisor, ciclo, new ValidadorItem(),
                new PoliticaAcceso(), RELOJ, 15);
    }

    private NuevoItem castillo(int horas) { return new NuevoItem("castillo", FECHA, horas); }

    /** Un pedido de DUENIO (usuario 5) con id 7, ya con el juego y su candado. */
    private Pedido pedidoConJuego() {
        Pedido p = pedidos.existente(7, 5);
        service.agregarItem(DUENIO, 7, castillo(6));
        return p;
    }

    // ---------- borradores ----------

    @Test
    @DisplayName("sin borrador previo se crea uno nuevo")
    void creaBorrador() {
        Pedido p = service.crearBorrador(DUENIO, 5);
        assertEquals(5, p.getUsuarioId());
        assertEquals(EstadoPedido.BORRADOR, p.getEstado());
        assertEquals(1, pedidos.guardados);
    }

    @Test
    @DisplayName("si ya tiene un borrador se reutiliza, vacío y sin candados (no se duplica)")
    void reutilizaBorrador() {
        Pedido previo = pedidoConJuego();
        assertEquals(1, candados.slots.size());

        Pedido p = service.crearBorrador(DUENIO, 5);

        assertEquals(7, p.getId());
        assertTrue(p.getItems().isEmpty());
        assertEquals(0, p.getTotal());
        assertTrue(candados.slots.isEmpty());
        assertEquals(1, pedidos.datos.size());
    }

    @Test
    @DisplayName("un cliente no crea ni lista pedidos a nombre de otro; el administrador sí")
    void permisosPorUsuario() {
        assertThrows(AccesoDenegadoException.class, () -> service.crearBorrador(OTRO, 5));
        assertThrows(AccesoDenegadoException.class, () -> service.listarPorUsuario(OTRO, 5));
        assertEquals(5, service.crearBorrador(ADMIN, 5).getUsuarioId());
        assertEquals(1, service.listarPorUsuario(ADMIN, 5).size());
    }

    // ---------- agregar juegos y candados ----------

    @Test
    @DisplayName("el precio lo pone el servidor: el cliente ni siquiera puede enviarlo")
    void precioDelCatalogo() {
        pedidos.existente(7, 5);
        Pedido p = service.agregarItem(DUENIO, 7, castillo(6));
        assertEquals(1, p.getItems().size());
        assertEquals(15000, p.getItems().get(0).getPrecioHora());
        assertEquals(90000, p.getTotal());
    }

    @Test
    @DisplayName("al agregar un juego se toma el candado (juego, fecha, pedido) con vencimiento")
    void tomaCandado() {
        pedidos.existente(7, 5);
        service.agregarItem(DUENIO, 7, castillo(6));
        assertEquals(1, candados.slots.size());
        SlotReserva s = candados.slots.get(0);
        assertEquals("castillo", s.getJuegoId());
        assertEquals(FECHA, s.getFecha());
        assertEquals(7, s.getPedidoId());
        assertEquals(AHORA.plusMinutes(15), s.getExpira()); // borrador: el candado vence a los 15 minutos
    }

    @Test
    @DisplayName("si otro pedido tiene el juego ese día responde ReservaOcupada y no guarda nada")
    void juegoOcupado() {
        pedidos.existente(7, 5);
        candados.slots.add(new SlotReserva("castillo", FECHA, 99, AHORA.plusMinutes(5)));
        assertThrows(ReservaOcupadaException.class, () -> service.agregarItem(DUENIO, 7, castillo(6)));
        assertEquals(0, pedidos.guardados);
        assertTrue(pedidos.datos.get(7).getItems().isEmpty());
    }

    @Test
    @DisplayName("un candado vencido de otro pedido se libera y el juego se puede reservar")
    void candadoVencidoSeLibera() {
        pedidos.existente(7, 5);
        candados.slots.add(new SlotReserva("castillo", FECHA, 99, AHORA.minusMinutes(1)));
        Pedido p = service.agregarItem(DUENIO, 7, castillo(6));
        assertEquals(1, p.getItems().size());
        assertEquals(7, candados.buscar("castillo", FECHA).orElseThrow().getPedidoId());
    }

    @Test
    @DisplayName("si la base rechaza el candado por la restricción UNIQUE (carrera), también es ReservaOcupada")
    void carreraEnLaBase() {
        pedidos.existente(7, 5);
        candados.otroGanaLaCarrera = true;
        assertThrows(ReservaOcupadaException.class, () -> service.agregarItem(DUENIO, 7, castillo(6)));
    }

    @Test
    @DisplayName("mismo juego y fecha dos veces en el mismo pedido no duplica la línea ni consulta el catálogo")
    void noDuplicaLinea() {
        pedidoConJuego();
        int consultasAntes = catalogo.consultas;
        Pedido resultado = service.agregarItem(DUENIO, 7, castillo(6));
        assertEquals(1, resultado.getItems().size());
        assertEquals(consultasAntes, catalogo.consultas);
        assertEquals(1, candados.slots.size());
    }

    @Test
    @DisplayName("si el catálogo no responde se informa 503 y no se reserva")
    void catalogoCaido() {
        pedidos.existente(7, 5);
        catalogo.caido = true;
        assertThrows(ServicioNoDisponibleException.class, () -> service.agregarItem(DUENIO, 7, castillo(6)));
        assertTrue(candados.slots.isEmpty());
    }

    @Test
    @DisplayName("un juego que no existe en el catálogo es un dato inválido (400) y no toma candado")
    void juegoInexistente() {
        pedidos.existente(7, 5);
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("fantasma", FECHA, 3)));
        assertTrue(candados.slots.isEmpty());
    }

    @Test
    @DisplayName("se validan fecha, horas y juego en el servidor")
    void validaciones() {
        pedidos.existente(7, 5);
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("castillo", null, 6)));
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("castillo", HOY.minusDays(1), 6)));
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("castillo", FECHA, 0)));
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("castillo", FECHA, 25)));
        assertThrows(IllegalArgumentException.class, () -> service.agregarItem(DUENIO, 7, new NuevoItem("  ", FECHA, 6)));
        assertTrue(candados.slots.isEmpty());
    }

    @Test
    @DisplayName("no se agregan juegos a un pedido que ya no es borrador")
    void soloEnBorrador() {
        pedidos.existente(7, 5).setEstado(EstadoPedido.PENDIENTE);
        assertThrows(EstadoInvalidoException.class, () -> service.agregarItem(DUENIO, 7, castillo(6)));
    }

    // ---------- permisos sobre un pedido ----------

    @Test
    @DisplayName("un pedido de otro usuario responde 'no existe' en cada operación; el administrador sí lo ve")
    void pedidoAjeno() {
        pedidos.existente(20, 6);
        assertThrows(PedidoNoEncontradoException.class, () -> service.obtener(DUENIO, 20));
        assertThrows(PedidoNoEncontradoException.class, () -> service.agregarItem(DUENIO, 20, castillo(6)));
        assertThrows(PedidoNoEncontradoException.class, () -> service.confirmar(DUENIO, 20, ENTREGA));
        assertThrows(PedidoNoEncontradoException.class, () -> service.cancelar(DUENIO, 20));
        assertThrows(PedidoNoEncontradoException.class, () -> service.emitirTokenCobro(DUENIO, 20));
        assertEquals(20, service.obtener(ADMIN, 20).getId());
    }

    @Test
    @DisplayName("un pedido inexistente da PedidoNoEncontrado (404)")
    void noExiste() {
        assertThrows(PedidoNoEncontradoException.class, () -> service.obtener(DUENIO, 404));
    }

    // ---------- confirmar ----------

    @Test
    @DisplayName("confirmar deja el pedido PENDIENTE, con código, y el candado permanente (sin vencimiento)")
    void confirmaYFijaCandado() {
        pedidoConJuego();
        Pedido confirmado = service.confirmar(DUENIO, 7, ENTREGA);
        assertEquals(EstadoPedido.PENDIENTE, confirmado.getEstado());
        assertEquals(90000, confirmado.getTotal());
        assertEquals("PED-TEST0001", confirmado.getCodigo());
        assertEquals("Ana", confirmado.getEntrega().getNombre());
        assertNull(candados.slots.get(0).getExpira());
    }

    @Test
    @DisplayName("si mientras tanto otro cliente tomó el juego, no se confirma")
    void noConfirmaSiPerdioElCandado() {
        Pedido p = pedidoConJuego();
        candados.slots.clear();
        candados.slots.add(new SlotReserva("castillo", FECHA, 99, null));
        assertThrows(ReservaOcupadaException.class, () -> service.confirmar(DUENIO, 7, ENTREGA));
        assertEquals(EstadoPedido.BORRADOR, p.getEstado());
    }

    @Test
    @DisplayName("si el plazo del borrador venció pero nadie más tomó el juego, se confirma y se vuelve a tomar el candado")
    void confirmaTrasVencerElCandado() {
        pedidoConJuego();
        candados.slots.get(0).setExpira(AHORA.minusMinutes(1)); // venció
        Pedido confirmado = service.confirmar(DUENIO, 7, ENTREGA);
        assertEquals(EstadoPedido.PENDIENTE, confirmado.getEstado());
        assertEquals(1, candados.slots.size());
        assertNull(candados.slots.get(0).getExpira());
    }

    @Test
    @DisplayName("confirmar dos veces (doble clic) falla la segunda con 409")
    void dobleConfirmacion() {
        pedidoConJuego();
        service.confirmar(DUENIO, 7, ENTREGA);
        assertThrows(EstadoInvalidoException.class, () -> service.confirmar(DUENIO, 7, ENTREGA));
    }

    @Test
    @DisplayName("no se confirma un pedido sin juegos")
    void confirmarVacio() {
        pedidos.existente(7, 5);
        assertThrows(EstadoInvalidoException.class, () -> service.confirmar(DUENIO, 7, ENTREGA));
    }

    // ---------- cancelar y pagar ----------

    @Test
    @DisplayName("cancelar libera los candados del pedido y cancela sus reservas")
    void cancelarLibera() {
        pedidoConJuego();
        Pedido cancelado = service.cancelar(DUENIO, 7);
        assertEquals(EstadoPedido.CANCELADO, cancelado.getEstado());
        assertEquals(EstadoReserva.CANCELADA, cancelado.getItems().get(0).getEstado());
        assertTrue(candados.slots.isEmpty());
        assertTrue(candados.pedidosLiberados.contains(7));
    }

    @Test
    @DisplayName("marcar pagado es solo del administrador y solo sobre un pedido pendiente")
    void pagadoSoloAdminYPendiente() {
        Pedido p = pedidoConJuego();
        assertThrows(AccesoDenegadoException.class, () -> service.marcarPagado(DUENIO, 7));
        assertThrows(EstadoInvalidoException.class, () -> service.marcarPagado(ADMIN, 7)); // aún borrador
        service.confirmar(DUENIO, 7, ENTREGA);
        assertEquals(EstadoPedido.CONFIRMADO, service.marcarPagado(ADMIN, 7).getEstado());
        assertEquals(EstadoReserva.CONFIRMADA, p.getItems().get(0).getEstado());
    }

    // ---------- token de cobro ----------

    @Test
    @DisplayName("el token de cobro se firma con pedido, dueño y total del pedido")
    void emiteTokenCobro() {
        pedidoConJuego();
        service.confirmar(DUENIO, 7, ENTREGA);
        String token = service.emitirTokenCobro(DUENIO, 7);
        assertNotNull(token);
        assertEquals(7, emisor.pedidoId);
        assertEquals(5, emisor.usuarioId);
        assertEquals(90000, emisor.monto);
    }

    @Test
    @DisplayName("no se emite token de cobro para un pedido que no está pendiente")
    void tokenSoloPendiente() {
        pedidos.existente(7, 5); // borrador
        assertThrows(EstadoInvalidoException.class, () -> service.emitirTokenCobro(DUENIO, 7));
    }
}
