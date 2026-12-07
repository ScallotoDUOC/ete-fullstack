package juegaYa.Pagos.infrastructure.persistence;

import juegaYa.Pagos.application.PagoService;
import juegaYa.Pagos.application.comando.IniciarPago;
import juegaYa.Pagos.application.port.PagoRepositorio;
import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.EstadoPago;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;
import juegaYa.Pagos.security.Sesion;
import juegaYa.Pagos.security.TokenCobro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración: contexto de Spring completo + JPA/Hibernate reales sobre H2 en memoria (no necesita MySQL).
 * Verifica el mapeo de tablas (pago, comprobante_transferencia), la unicidad del jti del token de cobro y el flujo completo.
 * El token de cobro se firma con el MISMO secreto que Pedidos (cobro.secret), igual que en producción.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pagos_it;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PagoIntegracionTest {

    private static final Sesion DUENIO = new Sesion("5", "CLIENTE");
    private static final Sesion ADMIN = new Sesion("1", "ADMINISTRADOR");

    @Autowired PagoService service;
    @Autowired PagoJpa pagosJpa;
    @Autowired PagoRepositorio repositorio;
    @Value("${cobro.secret}") String cobroSecret;

    @BeforeEach
    void limpiar() {
        pagosJpa.deleteAll();
    }

    private String token(int pedido, int usuario, int monto) {
        return new TokenCobro(cobroSecret).generar(pedido, usuario, monto);
    }

    @Test
    @DisplayName("el contexto arranca: beans, mapeo JPA y tablas se crean sin errores")
    void contextoCarga() {
        assertNotNull(service);
    }

    @Test
    @DisplayName("flujo completo persistido: iniciar -> comprobante -> confirmar -> reembolsar")
    void flujoCompleto() {
        Pago p = service.iniciarPago(DUENIO, new IniciarPago(7, token(7, 5, 90000), MetodoPago.TRANSFERENCIA));
        service.registrarComprobante(DUENIO, p.getId(), new ComprobanteTransferencia("Banco Estado", "OP-123", null));
        service.confirmarPago(ADMIN, p.getId());

        Pago guardado = pagosJpa.findById(p.getId()).orElseThrow();
        assertEquals(EstadoPago.APROBADO, guardado.getEstado());
        assertEquals(90000, guardado.getMontoTotal());
        assertEquals("OP-123", guardado.getReferenciaExterna());
        assertTrue(guardado.getComprobante().isVerificado());
        assertEquals(p.getId(), guardado.getComprobante().getPagoId());
        assertNotNull(guardado.getFecha());

        service.reembolsar(ADMIN, p.getId());
        assertEquals(EstadoPago.REEMBOLSADO, pagosJpa.findById(p.getId()).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("el mismo token de cobro no inicia dos pagos (el jti queda guardado y la consulta lo encuentra)")
    void tokenDeUnSoloUso() {
        String t = token(7, 5, 90000);
        Pago p = service.iniciarPago(DUENIO, new IniciarPago(7, t, MetodoPago.TARJETA));
        assertTrue(repositorio.existeCobroJti(p.getCobroJti()));
        assertFalse(repositorio.existeCobroJti("otro-jti"));
        assertThrows(EstadoPagoInvalidoException.class, () -> service.iniciarPago(DUENIO, new IniciarPago(7, t, MetodoPago.TARJETA)));
        assertEquals(1, pagosJpa.count());
    }

    @Test
    @DisplayName("el último pago de un pedido es el más reciente")
    void ultimoPago() {
        Pago primero = service.iniciarPago(DUENIO, new IniciarPago(7, token(7, 5, 100), MetodoPago.TARJETA));
        service.confirmarPago(ADMIN, primero.getId());
        service.reembolsar(ADMIN, primero.getId());
        Pago segundo = service.iniciarPago(DUENIO, new IniciarPago(7, token(7, 5, 100), MetodoPago.TARJETA));
        assertEquals(segundo.getId(), repositorio.buscarUltimoDePedido(7).orElseThrow().getId());
    }
}
