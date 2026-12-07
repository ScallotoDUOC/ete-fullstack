package juegaYa.Pedidos.application;

import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.security.Sesion;

/**
 * Quién puede hacer qué con los pedidos. Está separada de la autenticación (JwtFiltro dice QUIÉN es; esta clase decide
 * QUÉ puede hacer) y fuera de los controladores (así la regla vale aunque cambie la API).
 */
public final class PoliticaAcceso {

    /** Crear o listar pedidos "de un usuario": solo ese usuario o un administrador. */
    public void exigirPuedeActuarPor(Sesion sesion, int usuarioId, String mensajeSiNo) {
        if (!sesion.puedeVer(usuarioId)) throw new AccesoDenegadoException(mensajeSiNo);
    }

    /** Operaciones reservadas a administradores (confirmar un pago). */
    public void exigirAdmin(Sesion sesion) {
        if (!sesion.esAdmin()) throw new AccesoDenegadoException("Solo un administrador puede hacer esto");
    }

    /**
     * Ver o modificar un pedido concreto. Si es de otro usuario se responde "no existe" (404) en vez de "prohibido",
     * para no revelar que ese número de pedido existe.
     */
    public void exigirVisible(Sesion sesion, Pedido pedido) {
        if (!sesion.puedeVer(pedido.getUsuarioId())) throw new PedidoNoEncontradoException(pedido.getId());
    }
}
