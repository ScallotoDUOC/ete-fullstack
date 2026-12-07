package juegaYa.Pagos.application;

import juegaYa.Pagos.application.comando.IniciarPago;
import juegaYa.Pagos.application.port.PagoRepositorio;
import juegaYa.Pagos.application.port.VerificadorTokenCobro;
import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.Pago;
import juegaYa.Pagos.domain.service.CicloVidaPago;
import juegaYa.Pagos.security.Sesion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Casos de uso de Pagos. Orquesta: valida el token de cobro, comprueba permisos (PoliticaAcceso), aplica las reglas del
 * pago (CicloVidaPago) y persiste mediante el puerto. No contiene reglas de estados ni detalles HTTP.
 */
@Service
@Transactional
public class PagoService {

    private final PagoRepositorio pagos;
    private final VerificadorTokenCobro verificador;
    private final CicloVidaPago ciclo;
    private final PoliticaAcceso acceso;
    private final Clock reloj;

    public PagoService(PagoRepositorio pagos, VerificadorTokenCobro verificador, CicloVidaPago ciclo,
                       PoliticaAcceso acceso, Clock reloj) {
        this.pagos = pagos;
        this.verificador = verificador;
        this.ciclo = ciclo;
        this.acceso = acceso;
        this.reloj = reloj;
    }

    /**
     * Inicia el pago. Exige el token de cobro que Pedidos emitió para ESTE pedido y ESTE usuario: el monto y el dueño se
     * leen del token (nunca del cuerpo), así que no se puede pagar otro pedido, otro monto ni a nombre de otro.
     * Cada token sirve para iniciar un solo pago: su jti queda guardado y un segundo intento responde 409.
     */
    public Pago iniciarPago(Sesion sesion, IniciarPago comando) {
        VerificadorTokenCobro.DatosCobro d;
        try {
            d = verificador.verificar(comando.tokenCobro());
        } catch (VerificadorTokenCobro.TokenInvalido e) {
            throw new AccesoDenegadoException(e.getMessage());
        }
        if (d.pedidoId() != comando.pedidoId()) throw new AccesoDenegadoException("El token de cobro es de otro pedido");
        if (!sesion.puedeVer(d.usuarioId())) throw new AccesoDenegadoException("El token de cobro es de otro usuario");
        ciclo.validarInicio(d.monto(), comando.metodo());
        if (pagos.existeCobroJti(d.jti())) {
            throw new EstadoPagoInvalidoException("Este token de cobro ya se usó; vuelve a confirmar el pedido para pagar");
        }
        pagos.buscarUltimoDePedido(d.pedidoId()).ifPresent(u -> ciclo.exigirSinPagoVigente(d.pedidoId(), u.getEstado()));

        Pago pago = new Pago(d.pedidoId(), d.usuarioId(), d.monto(), comando.metodo(), LocalDateTime.now(reloj));
        pago.setCobroJti(d.jti());
        return pagos.guardar(pago);
    }

    /** El dueño del pago (o un administrador) adjunta el comprobante de su transferencia. */
    public ComprobanteTransferencia registrarComprobante(Sesion sesion, int pagoId, ComprobanteTransferencia datos) {
        Pago pago = buscar(pagoId);
        acceso.exigirVisibleDelPago(sesion, pago);
        ciclo.registrarComprobante(pago, datos);
        return pagos.guardar(pago).getComprobante();
    }

    /** Solo administrador: aprueba el pago (verifica el comprobante de la transferencia). */
    public Pago confirmarPago(Sesion sesion, int pagoId) {
        acceso.exigirAdmin(sesion);
        Pago pago = buscar(pagoId);
        ciclo.aprobar(pago);
        return pagos.guardar(pago);
    }

    /** Solo administrador: devuelve el dinero de un pago aprobado. */
    public Pago reembolsar(Sesion sesion, int pagoId) {
        acceso.exigirAdmin(sesion);
        Pago pago = buscar(pagoId);
        ciclo.reembolsar(pago);
        return pagos.guardar(pago);
    }

    /** Solo administrador: detalle completo del pago de un pedido (método, monto y comprobante). */
    @Transactional(readOnly = true)
    public Pago detalleDePedido(Sesion sesion, int pedidoId) {
        acceso.exigirAdmin(sesion);
        return ultimoDe(pedidoId);
    }

    /** Estado del pago de un pedido, visible para su dueño y los administradores. */
    @Transactional(readOnly = true)
    public Pago estadoDePedido(Sesion sesion, int pedidoId) {
        Pago pago = ultimoDe(pedidoId);
        acceso.exigirVisibleDelPedido(sesion, pago, pedidoId);
        return pago;
    }

    private Pago buscar(int pagoId) {
        return pagos.buscarPorId(pagoId).orElseThrow(() -> PagoNoEncontradoException.porId(pagoId));
    }

    private Pago ultimoDe(int pedidoId) {
        return pagos.buscarUltimoDePedido(pedidoId).orElseThrow(() -> PagoNoEncontradoException.porPedido(pedidoId));
    }
}
