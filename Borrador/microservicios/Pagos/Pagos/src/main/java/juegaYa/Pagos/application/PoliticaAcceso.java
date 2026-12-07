package juegaYa.Pagos.application;

import juegaYa.Pagos.domain.exception.AccesoDenegadoException;
import juegaYa.Pagos.domain.exception.PagoNoEncontradoException;
import juegaYa.Pagos.domain.model.Pago;
import juegaYa.Pagos.security.Sesion;

/** Quién puede hacer qué con los pagos (la autenticación la hace JwtFiltro; aquí solo se decide el permiso). */
public final class PoliticaAcceso {

    /** Confirmar, reembolsar y ver el detalle (con comprobante) son solo del administrador. */
    public void exigirAdmin(Sesion sesion) {
        if (!sesion.esAdmin()) throw new AccesoDenegadoException("Solo un administrador puede hacer esto");
    }

    /** Un pago ajeno responde "no existe" (404) para no revelar que ese número de pago existe. */
    public void exigirVisibleDelPago(Sesion sesion, Pago pago) {
        if (!sesion.puedeVer(pago.getUsuarioId())) throw PagoNoEncontradoException.porId(pago.getId());
    }

    /** Igual que el anterior, pero la búsqueda fue por pedido y el mensaje habla del pedido. */
    public void exigirVisibleDelPedido(Sesion sesion, Pago pago, int pedidoId) {
        if (!sesion.puedeVer(pago.getUsuarioId())) throw PagoNoEncontradoException.porPedido(pedidoId);
    }
}
