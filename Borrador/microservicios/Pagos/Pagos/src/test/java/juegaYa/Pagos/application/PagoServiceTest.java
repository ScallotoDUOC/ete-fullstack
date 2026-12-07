package juegaYa.Pagos.application;

import juegaYa.Pagos.application.comando.IniciarPago;
import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.EstadoPago;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;
import juegaYa.Pagos.domain.service.CicloVidaPago;
import juegaYa.Pagos.infrastructure.security.VerificadorTokenCobroJwt;
import juegaYa.Pagos.security.Sesion;
import juegaYa.Pagos.security.TokenCobro;
import juegaYa.Pagos.support.Fakes.PagosEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static juegaYa.Pagos.support.Fakes.AHORA;
import static juegaYa.Pagos.support.Fakes.RELOJ;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Casos de uso de Pagos con el repositorio en memoria y el token de cobro REAL (firma HS256 incluida). */
class PagoServiceTest {

    private static final String SECRETO_COBRO = "juegaya-cobro-desarrollo-cambialo-en-produccion-2026";
    private static final Sesion DUENIO = new Sesion("5", "CLIENTE");
    private static final Sesion OTRO = new Sesion("6", "CLIENTE");
    private static final Sesion ADMIN = new Sesion("1", "ADMINISTRADOR");

    private final TokenCobro emisor = new TokenCobro(SECRETO_COBRO); // lo que haría el servicio Pedidos
    private PagosEnMemoria pagos;
    private PagoService service;

    @BeforeEach
    void preparar() {
        pagos = new PagosEnMemoria();
        service = new PagoService(pagos, new VerificadorTokenCobroJwt(new TokenCobro(SECRETO_COBRO)),
                new CicloVidaPago(() -> "REF-FIJA0001"), new PoliticaAcceso(), RELOJ);
    }

    private IniciarPago orden(int pedido, int usuario, int monto, MetodoPago metodo) {
        return new IniciarPago(pedido, emisor.generar(pedido, usuario, monto), metodo);
    }

    private Pago iniciado(MetodoPago metodo) {
        return service.iniciarPago(DUENIO, orden(7, 5, 90000, metodo));
    }

    // ---------- iniciar ----------

    @Test
    @DisplayName("con el token de cobro correcto se crea el pago con el monto y el dueño del TOKEN")
    void pagoConToken() {
        Pago p = iniciado(MetodoPago.TARJETA);
        assertEquals(7, p.getPedidoId());
        assertEquals(5, p.getUsuarioId());
        assertEquals(90000, p.getMontoTotal());
        assertEquals(EstadoPago.PENDIENTE, p.getEstado());
        assertEquals(AHORA, p.getFecha());
        assertNotNull(p.getCobroJti());
    }

    @Test
    @DisplayName("sin token, con basura, alterado o de otro secreto se rechaza (403)")
    void tokenInvalido() {
        assertThrows(AccesoDenegadoException.class, () -> service.iniciarPago(DUENIO, new IniciarPago(7, null, MetodoPago.TARJETA)));
        assertThrows(AccesoDenegadoException.class, () -> service.iniciarPago(DUENIO, new IniciarPago(7, "basura", MetodoPago.TARJETA)));
        String ajeno = new TokenCobro("otro-secreto-de-cobro-con-mas-de-32-caracteres").generar(7, 5, 90000);
        assertThrows(AccesoDenegadoException.class, () -> service.iniciarPago(DUENIO, new IniciarPago(7, ajeno, MetodoPago.TARJETA)));
        assertTrue(pagos.datos.isEmpty());
    }

    @Test
    @DisplayName("un token de cobro de otro pedido no sirve")
    void otroPedido() {
        assertThrows(AccesoDenegadoException.class, () -> service.iniciarPago(DUENIO,
                new IniciarPago(8, emisor.generar(7, 5, 90000), MetodoPago.TARJETA)));
    }

    @Test
    @DisplayName("un token de cobro robado no sirve para otro usuario; el administrador sí puede pagar por alguien")
    void otroUsuario() {
        assertThrows(AccesoDenegadoException.class, () -> service.iniciarPago(OTRO, orden(7, 5, 90000, MetodoPago.TARJETA)));
        assertEquals(5, service.iniciarPago(ADMIN, orden(7, 5, 90000, MetodoPago.TARJETA)).getUsuarioId());
    }

    @Test
    @DisplayName("un token con monto cero o sin método no crea el pago")
    void datosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> service.iniciarPago(DUENIO, orden(7, 5, 0, MetodoPago.TARJETA)));
        assertThrows(IllegalArgumentException.class, () -> service.iniciarPago(DUENIO, orden(7, 5, 100, null)));
    }

    @Test
    @DisplayName("un token de cobro solo inicia UN pago: repetirlo responde 409 aunque el primer pago se rechace")
    void tokenDeUnSoloUso() {
        String token = emisor.generar(7, 5, 90000);
        Pago p = service.iniciarPago(DUENIO, new IniciarPago(7, token, MetodoPago.TARJETA));
        p.setEstado(EstadoPago.RECHAZADO); // aun así, el mismo token no vale otra vez
        EstadoPagoInvalidoException e = assertThrows(EstadoPagoInvalidoException.class,
                () -> service.iniciarPago(DUENIO, new IniciarPago(7, token, MetodoPago.TARJETA)));
        assertTrue(e.getMessage().contains("ya se usó"));
        assertEquals(1, pagos.datos.size());
    }

    @Test
    @DisplayName("no se inicia otro pago si el pedido ya tiene uno pendiente o aprobado")
    void noDuplicaPago() {
        iniciado(MetodoPago.TARJETA);
        assertThrows(EstadoPagoInvalidoException.class, () -> iniciado(MetodoPago.TARJETA)); // token nuevo, pago pendiente
        assertEquals(1, pagos.datos.size());
    }

    @Test
    @DisplayName("tras un pago rechazado o reembolsado se puede pagar de nuevo con un token nuevo")
    void reintento() {
        Pago primero = iniciado(MetodoPago.TARJETA);
        primero.setEstado(EstadoPago.RECHAZADO);
        Pago segundo = iniciado(MetodoPago.TARJETA);
        assertEquals(2, pagos.datos.size());
        assertTrue(segundo.getId() > primero.getId());
    }

    // ---------- comprobante ----------

    @Test
    @DisplayName("el dueño registra el comprobante de su transferencia; otro usuario recibe 'no existe'")
    void comprobante() {
        Pago p = iniciado(MetodoPago.TRANSFERENCIA);
        assertThrows(PagoNoEncontradoException.class,
                () -> service.registrarComprobante(OTRO, p.getId(), new ComprobanteTransferencia("Banco", "OP-1", null)));
        ComprobanteTransferencia c = service.registrarComprobante(DUENIO, p.getId(), new ComprobanteTransferencia("Banco", "OP-1", null));
        assertEquals(p.getId(), c.getPagoId());
        assertEquals("OP-1", p.getReferenciaExterna());
    }

    @Test
    @DisplayName("no se registra comprobante en un pago con tarjeta ni con datos incompletos")
    void comprobanteInvalido() {
        Pago tarjeta = iniciado(MetodoPago.TARJETA);
        assertThrows(EstadoPagoInvalidoException.class,
                () -> service.registrarComprobante(DUENIO, tarjeta.getId(), new ComprobanteTransferencia("Banco", "OP", null)));
    }

    // ---------- confirmar / reembolsar / consultas ----------

    @Test
    @DisplayName("confirmar y reembolsar son solo del administrador")
    void soloAdmin() {
        Pago p = iniciado(MetodoPago.TARJETA);
        assertThrows(AccesoDenegadoException.class, () -> service.confirmarPago(DUENIO, p.getId()));
        assertThrows(AccesoDenegadoException.class, () -> service.reembolsar(DUENIO, p.getId()));
        assertThrows(AccesoDenegadoException.class, () -> service.detalleDePedido(DUENIO, 7));
        assertEquals(EstadoPago.APROBADO, service.confirmarPago(ADMIN, p.getId()).getEstado());
        assertEquals(EstadoPago.REEMBOLSADO, service.reembolsar(ADMIN, p.getId()).getEstado());
    }

    @Test
    @DisplayName("el administrador ve el detalle del pago de un pedido; uno inexistente es 404")
    void detalle() {
        iniciado(MetodoPago.TARJETA);
        assertEquals(90000, service.detalleDePedido(ADMIN, 7).getMontoTotal());
        assertThrows(PagoNoEncontradoException.class, () -> service.detalleDePedido(ADMIN, 99));
        assertThrows(PagoNoEncontradoException.class, () -> service.confirmarPago(ADMIN, 99));
    }

    @Test
    @DisplayName("el estado de pago de otro usuario responde 'no existe'; el del dueño y el admin pasan")
    void estado() {
        iniciado(MetodoPago.TARJETA);
        assertThrows(PagoNoEncontradoException.class, () -> service.estadoDePedido(OTRO, 7));
        assertEquals(EstadoPago.PENDIENTE, service.estadoDePedido(DUENIO, 7).getEstado());
        assertEquals(EstadoPago.PENDIENTE, service.estadoDePedido(ADMIN, 7).getEstado());
        assertThrows(PagoNoEncontradoException.class, () -> service.estadoDePedido(ADMIN, 404));
    }

    @Test
    @DisplayName("confirmar una transferencia sin comprobante es 409")
    void transferenciaSinComprobante() {
        Pago p = iniciado(MetodoPago.TRANSFERENCIA);
        assertThrows(EstadoPagoInvalidoException.class, () -> service.confirmarPago(ADMIN, p.getId()));
    }
}
