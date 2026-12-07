package juegaYa.Pedidos.api;

import juegaYa.Pedidos.api.dto.AgregarItemRequest;
import juegaYa.Pedidos.api.dto.EntregaDto;
import juegaYa.Pedidos.api.dto.PedidoResponse;
import juegaYa.Pedidos.application.PedidoService;
import juegaYa.Pedidos.application.PoliticaAcceso;
import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.service.CalculadoraPedido;
import juegaYa.Pedidos.domain.service.CicloVidaPedido;
import juegaYa.Pedidos.domain.service.ValidadorItem;
import juegaYa.Pedidos.security.JwtFiltro;
import juegaYa.Pedidos.security.Sesion;
import juegaYa.Pedidos.security.SesionAusenteException;
import juegaYa.Pedidos.support.Fakes.CandadosEnMemoria;
import juegaYa.Pedidos.support.Fakes.CatalogoFijo;
import juegaYa.Pedidos.support.Fakes.EmisorRegistrador;
import juegaYa.Pedidos.support.Fakes.PedidosEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import static juegaYa.Pedidos.support.Fakes.HOY;
import static juegaYa.Pedidos.support.Fakes.RELOJ;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Capa HTTP con el caso de uso real y puertos en memoria: se comprueba que la sesión del token (no los parámetros)
 * decide los permisos, y que cada ruta devuelve el código y el cuerpo que espera el frontend.
 */
class PedidoControllerTest {

    private PedidosEnMemoria pedidos;
    private PedidoController controller;

    private static MockHttpServletRequest como(String id, String rol) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setAttribute(JwtFiltro.ATRIBUTO_SESION, new Sesion(id, rol));
        return r;
    }

    private static MockHttpServletRequest cliente(String id) { return como(id, "CLIENTE"); }
    private static MockHttpServletRequest admin() { return como("1", "ADMINISTRADOR"); }

    @BeforeEach
    void preparar() {
        pedidos = new PedidosEnMemoria();
        CatalogoFijo catalogo = new CatalogoFijo();
        catalogo.precios.put("castillo", 15000);
        PedidoService service = new PedidoService(pedidos, new CandadosEnMemoria(), catalogo, new EmisorRegistrador(),
                new CicloVidaPedido(new CalculadoraPedido(), () -> "PED-TEST0001"), new ValidadorItem(),
                new PoliticaAcceso(), RELOJ, 15);
        controller = new PedidoController(service);
        pedidos.existente(10, 5); // pedido del usuario 5
        pedidos.existente(20, 6); // pedido del usuario 6
    }

    @Test
    @DisplayName("un cliente crea su propio pedido (201)")
    void creaElSuyo() {
        var r = controller.crearBorrador(5, cliente("5"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        assertEquals(5, r.getBody().usuarioId());
    }

    @Test
    @DisplayName("un cliente no puede crear pedidos a nombre de otro")
    void noCreaAjeno() {
        assertThrows(AccesoDenegadoException.class, () -> controller.crearBorrador(6, cliente("5")));
    }

    @Test
    @DisplayName("un cliente no puede listar los pedidos de otro, el admin sí")
    void listar() {
        assertThrows(AccesoDenegadoException.class, () -> controller.listarPorUsuario(6, cliente("5")));
        assertEquals(1, controller.listarPorUsuario(6, admin()).size());
    }

    @Test
    @DisplayName("ver un pedido ajeno responde 'no existe'; el propio y el admin pasan")
    void obtener() {
        assertThrows(PedidoNoEncontradoException.class, () -> controller.obtener(20, cliente("5")));
        assertEquals(10, controller.obtener(10, cliente("5")).id());
        assertEquals(20, controller.obtener(20, admin()).id());
    }

    @Test
    @DisplayName("agregar un juego responde 201 y el precio es el del catálogo aunque el cliente mande otro")
    void agregarItem() {
        var r = controller.agregarItem(10, new AgregarItemRequest("castillo", HOY.plusDays(5), 6, 1), cliente("5"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        assertEquals(90000, r.getBody().total());
        assertEquals(15000, r.getBody().items().get(0).precioHora());
    }

    @Test
    @DisplayName("confirmar y pedir el token de cobro: solo el dueño; el token sale en {tokenCobro}")
    void confirmarYTokenCobro() {
        controller.agregarItem(10, new AgregarItemRequest("castillo", HOY.plusDays(5), 6, null), cliente("5"));
        PedidoResponse c = controller.confirmar(10, new EntregaDto("Ana", "9", "Calle 1", ""), cliente("5"));
        assertEquals("PENDIENTE", c.estado());
        assertThrows(PedidoNoEncontradoException.class, () -> controller.tokenCobro(10, cliente("6")));
        assertEquals("token-10-5-90000", controller.tokenCobro(10, cliente("5")).tokenCobro());
    }

    @Test
    @DisplayName("un cliente no puede cancelar un pedido ajeno")
    void cancelarAjeno() {
        assertThrows(PedidoNoEncontradoException.class, () -> controller.cancelar(20, cliente("5")));
        assertEquals("BORRADOR", pedidos.datos.get(20).getEstado().name());
        assertEquals("CANCELADO", controller.cancelar(10, cliente("5")).estado());
    }

    @Test
    @DisplayName("marcar pagado es solo del administrador (rol del token)")
    void pagadoSoloAdmin() {
        controller.agregarItem(10, new AgregarItemRequest("castillo", HOY.plusDays(5), 6, null), cliente("5"));
        controller.confirmar(10, new EntregaDto("Ana", "9", "Calle 1", ""), cliente("5"));
        assertThrows(AccesoDenegadoException.class, () -> controller.pagado(10, cliente("5")));
        assertEquals("CONFIRMADO", controller.pagado(10, admin()).estado());
    }

    @Test
    @DisplayName("sin sesión en la petición el controlador nunca asume permiso")
    void sinSesion() {
        assertThrows(SesionAusenteException.class, () -> controller.obtener(10, new MockHttpServletRequest()));
        assertTrue(pedidos.datos.get(10).getItems().isEmpty());
    }
}
