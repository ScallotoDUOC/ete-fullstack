package juegaYa.Pedidos.domain.service;

import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.EstadoReserva;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;

import java.util.function.Supplier;

/**
 * Máquina de estados del pedido: qué transiciones están permitidas y qué efecto tienen sobre sus reservas.
 *
 * <pre>
 * BORRADOR --confirmar--> PENDIENTE --marcarPagado--> CONFIRMADO
 *     \________________ cancelar (desde cualquier estado) ________> CANCELADO
 * </pre>
 *
 * El generador del código se inyecta (en producción un UUID corto) para que las pruebas sean deterministas.
 */
public final class CicloVidaPedido {

    private final CalculadoraPedido calculadora;
    private final Supplier<String> generadorCodigo;

    public CicloVidaPedido(CalculadoraPedido calculadora, Supplier<String> generadorCodigo) {
        this.calculadora = calculadora;
        this.generadorCodigo = generadorCodigo;
    }

    /** Agrega una línea al borrador y recalcula los totales. */
    public void agregarItem(Pedido pedido, Reserva reserva) {
        if (pedido.getEstado() != EstadoPedido.BORRADOR) {
            throw new EstadoInvalidoException("Solo se pueden agregar juegos a un pedido en borrador");
        }
        if (reserva == null || reserva.getJuegoId() == null || reserva.getJuegoId().isBlank()) {
            throw new IllegalArgumentException("El juego es obligatorio");
        }
        if (reserva.getHoras() <= 0 || reserva.getPrecioHora() <= 0) {
            throw new IllegalArgumentException("Las horas y el precio por hora deben ser mayores a 0");
        }
        pedido.getItems().add(reserva);
        calculadora.recalcular(pedido);
    }

    /** Quita del pedido las líneas de ese juego (no recalcula: lo hace quien lo usa junto con otros cambios). */
    public void quitarItem(Pedido pedido, String juegoId) {
        pedido.getItems().removeIf(r -> r.getJuegoId() != null && r.getJuegoId().equals(juegoId));
    }

    /** Deja el borrador vacío y con totales en cero (se reutiliza en vez de crear otro; ver PedidoService.crearBorrador). */
    public void vaciar(Pedido pedido) {
        pedido.getItems().clear();
        calculadora.recalcular(pedido);
    }

    /**
     * Comprueba que el pedido se puede confirmar (es borrador y tiene juegos) sin cambiar nada.
     * PedidoService lo llama antes de tomar los candados, para no tocar la base si el pedido ya no es confirmable.
     */
    public void verificarConfirmable(Pedido pedido) {
        if (pedido.getEstado() != EstadoPedido.BORRADOR) {
            throw new EstadoInvalidoException("Solo se puede confirmar un pedido en borrador");
        }
        if (pedido.getItems().isEmpty()) {
            throw new EstadoInvalidoException("El pedido no tiene items");
        }
    }

    /** BORRADOR -> PENDIENTE: fija la entrega, congela el total y asigna el código si aún no tiene. */
    public void confirmar(Pedido pedido, DatosEntrega entrega) {
        verificarConfirmable(pedido);
        pedido.setEntrega(entrega);
        calculadora.recalcular(pedido);
        if (pedido.getCodigo() == null) {
            pedido.setCodigo(generadorCodigo.get());
        }
        pedido.setEstado(EstadoPedido.PENDIENTE);
    }

    /** PENDIENTE -> CONFIRMADO: el pago se aprobó; sus reservas quedan confirmadas. */
    public void marcarPagado(Pedido pedido) {
        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            throw new EstadoInvalidoException("Solo se puede pagar un pedido pendiente");
        }
        for (Reserva r : pedido.getItems()) {
            if (r.getEstado() == EstadoReserva.CANCELADA) {
                throw new EstadoInvalidoException("No se puede confirmar una reserva cancelada");
            }
        }
        pedido.setEstado(EstadoPedido.CONFIRMADO);
        pedido.getItems().forEach(r -> r.setEstado(EstadoReserva.CONFIRMADA));
    }

    /** Cualquier estado -> CANCELADO: las reservas se cancelan (el candado se libera en PedidoService). */
    public void cancelar(Pedido pedido) {
        pedido.setEstado(EstadoPedido.CANCELADO);
        pedido.getItems().forEach(r -> r.setEstado(EstadoReserva.CANCELADA));
    }
}
