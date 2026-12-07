package juegaYa.Pagos.api;

import juegaYa.Pagos.api.dto.ComprobanteRequest;
import juegaYa.Pagos.api.dto.IniciarPagoRequest;
import juegaYa.Pagos.application.PagoService;
import juegaYa.Pagos.application.PoliticaAcceso;
import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.service.CicloVidaPago;
import juegaYa.Pagos.infrastructure.security.VerificadorTokenCobroJwt;
import juegaYa.Pagos.security.JwtFiltro;
import juegaYa.Pagos.security.Sesion;
import juegaYa.Pagos.security.SesionAusenteException;
import juegaYa.Pagos.security.TokenCobro;
import juegaYa.Pagos.support.Fakes.PagosEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import static juegaYa.Pagos.support.Fakes.RELOJ;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Capa HTTP con el caso de uso real: la sesión del token decide los permisos y cada ruta responde lo que espera el frontend. */
class PagoControllerTest {

    private static final String SECRETO = "juegaya-cobro-desarrollo-cambialo-en-produccion-2026";
    private final TokenCobro emisor = new TokenCobro(SECRETO);
    private PagoController controller;

    private static MockHttpServletRequest como(String id, String rol) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setAttribute(JwtFiltro.ATRIBUTO_SESION, new Sesion(id, rol));
        return r;
    }

    private static MockHttpServletRequest cliente(String id) { return como(id, "CLIENTE"); }
    private static MockHttpServletRequest admin() { return como("1", "ADMINISTRADOR"); }

    @BeforeEach
    void preparar() {
        PagoService service = new PagoService(new PagosEnMemoria(), new VerificadorTokenCobroJwt(new TokenCobro(SECRETO)),
                new CicloVidaPago(() -> "REF-FIJA0001"), new PoliticaAcceso(), RELOJ);
        controller = new PagoController(service);
    }

    private IniciarPagoRequest orden(int pedido, int usuario, int monto) {
        return new IniciarPagoRequest(pedido, MetodoPago.TARJETA, emisor.generar(pedido, usuario, monto));
    }

    @Test
    @DisplayName("con el token de cobro correcto el pago se crea (201) con el monto y el dueño del TOKEN")
    void pagoConToken() {
        var r = controller.iniciarPago(orden(7, 5, 90000), cliente("5"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        assertEquals(90000, r.getBody().montoTotal());
        assertEquals(5, r.getBody().usuarioId());
    }

    @Test
    @DisplayName("sin token o con token basura se rechaza")
    void tokenInvalido() {
        assertThrows(AccesoDenegadoException.class, () -> controller.iniciarPago(new IniciarPagoRequest(7, MetodoPago.TARJETA, null), cliente("5")));
        assertThrows(AccesoDenegadoException.class, () -> controller.iniciarPago(new IniciarPagoRequest(7, MetodoPago.TARJETA, "x.y.z"), cliente("5")));
    }

    @Test
    @DisplayName("un token de cobro de otro pedido o de otro usuario no sirve")
    void tokenAjeno() {
        assertThrows(AccesoDenegadoException.class, () -> controller.iniciarPago(
                new IniciarPagoRequest(8, MetodoPago.TARJETA, emisor.generar(7, 5, 90000)), cliente("5")));
        assertThrows(AccesoDenegadoException.class, () -> controller.iniciarPago(orden(7, 5, 90000), cliente("6")));
    }

    @Test
    @DisplayName("confirmar, reembolsar y ver el detalle son solo del administrador; el admin sí puede")
    void soloAdmin() {
        int id = controller.iniciarPago(orden(7, 5, 90000), cliente("5")).getBody().id();
        assertThrows(AccesoDenegadoException.class, () -> controller.confirmarPago(id, cliente("5")));
        assertThrows(AccesoDenegadoException.class, () -> controller.reembolsar(id, cliente("5")));
        assertThrows(AccesoDenegadoException.class, () -> controller.detalleDe(7, cliente("5")));
        assertEquals("APROBADO", controller.confirmarPago(id, admin()).estado());
        assertEquals("REEMBOLSADO", controller.reembolsar(id, admin()).estado());
        assertEquals(90000, controller.detalleDe(7, admin()).montoTotal());
    }

    @Test
    @DisplayName("el estado de pago de otro usuario responde 'no existe'; el del dueño y el admin pasan")
    void estado() {
        controller.iniciarPago(orden(7, 5, 90000), cliente("5"));
        assertThrows(PagoNoEncontradoException.class, () -> controller.estadoDe(7, cliente("6")));
        assertEquals("PENDIENTE", controller.estadoDe(7, cliente("5")).estado());
        assertEquals("PENDIENTE", controller.estadoDe(7, admin()).estado());
    }

    @Test
    @DisplayName("el comprobante: 201 para el dueño y 'no existe' para otro usuario")
    void comprobante() {
        var transferencia = new IniciarPagoRequest(7, MetodoPago.TRANSFERENCIA, emisor.generar(7, 5, 90000));
        int id = controller.iniciarPago(transferencia, cliente("5")).getBody().id();
        var datos = new ComprobanteRequest("Banco", "OP-1", null);
        assertThrows(PagoNoEncontradoException.class, () -> controller.registrarComprobante(id, datos, cliente("6")));
        var r = controller.registrarComprobante(id, datos, cliente("5"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        assertEquals("OP-1", r.getBody().numeroOperacion());
    }

    @Test
    @DisplayName("sin sesión en la petición el controlador nunca asume permiso")
    void sinSesion() {
        assertThrows(SesionAusenteException.class, () -> controller.estadoDe(7, new MockHttpServletRequest()));
    }
}
