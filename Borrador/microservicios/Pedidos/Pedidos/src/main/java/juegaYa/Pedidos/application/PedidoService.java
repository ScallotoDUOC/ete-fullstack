package juegaYa.Pedidos.application;

import juegaYa.Pedidos.application.comando.NuevoItem;
import juegaYa.Pedidos.application.port.CandadoReservaRepositorio;
import juegaYa.Pedidos.application.port.CatalogoPort;
import juegaYa.Pedidos.application.port.EmisorTokenCobro;
import juegaYa.Pedidos.application.port.PedidoRepositorio;
import juegaYa.Pedidos.domain.exception.EstadoInvalidoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.exception.ReservaOcupadaException;
import juegaYa.Pedidos.domain.model.DatosEntrega;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.Reserva;
import juegaYa.Pedidos.domain.model.SlotReserva;
import juegaYa.Pedidos.domain.service.CicloVidaPedido;
import juegaYa.Pedidos.domain.service.ValidadorItem;
import juegaYa.Pedidos.security.Sesion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Casos de uso de Pedidos. Orquesta: comprueba permisos (PoliticaAcceso), aplica las reglas del dominio
 * (CicloVidaPedido, ValidadorItem) y usa los puertos para persistir, consultar precios y firmar tokens.
 * No contiene reglas de precios ni de estados (están en domain.service) ni detalles HTTP (están en api).
 *
 * <p>Cada método público es una transacción: si algo falla (por ejemplo el candado de otro cliente) se deshace todo.
 */
@Service
@Transactional
public class PedidoService {

    private final PedidoRepositorio pedidos;
    private final CandadoReservaRepositorio candados;
    private final CatalogoPort catalogo;
    private final EmisorTokenCobro emisorCobro;
    private final CicloVidaPedido ciclo;
    private final ValidadorItem validador;
    private final PoliticaAcceso acceso;
    private final Clock reloj;
    private final long retencionMinutos;

    public PedidoService(PedidoRepositorio pedidos, CandadoReservaRepositorio candados, CatalogoPort catalogo,
                         EmisorTokenCobro emisorCobro, CicloVidaPedido ciclo, ValidadorItem validador,
                         PoliticaAcceso acceso, Clock reloj,
                         @Value("${reserva.retencion-minutos:15}") long retencionMinutos) {
        this.pedidos = pedidos;
        this.candados = candados;
        this.catalogo = catalogo;
        this.emisorCobro = emisorCobro;
        this.ciclo = ciclo;
        this.validador = validador;
        this.acceso = acceso;
        this.reloj = reloj;
        this.retencionMinutos = retencionMinutos;
    }

    /**
     * Anti-duplicados: un usuario tiene como máximo UN borrador. Si ya existe se reutiliza (vaciado y con sus candados
     * liberados) en vez de crear otro; así pulsar dos veces "Solicitar reserva" no llena la base de pedidos.
     */
    public Pedido crearBorrador(Sesion sesion, int usuarioId) {
        acceso.exigirPuedeActuarPor(sesion, usuarioId, "No puedes crear pedidos a nombre de otro usuario");
        var previo = pedidos.buscarBorradorDe(usuarioId);
        if (previo.isPresent()) {
            Pedido p = previo.get();
            candados.liberarDePedido(p.getId());
            ciclo.vaciar(p);
            return pedidos.guardar(p);
        }
        return pedidos.guardar(new Pedido(usuarioId));
    }

    @Transactional(readOnly = true)
    public List<Pedido> listarPorUsuario(Sesion sesion, int usuarioId) {
        acceso.exigirPuedeActuarPor(sesion, usuarioId, "No puedes ver los pedidos de otro usuario");
        return pedidos.listarPorUsuario(usuarioId);
    }

    @Transactional(readOnly = true)
    public Pedido obtener(Sesion sesion, int pedidoId) {
        return visible(sesion, pedidoId);
    }

    /**
     * Agrega un juego al pedido y toma el candado (juego, fecha). El precio lo pone el servidor (Catálogo), no el cliente.
     * Si otro pedido ya tiene ese juego ese día -> ReservaOcupadaException (409).
     */
    public Pedido agregarItem(Sesion sesion, int pedidoId, NuevoItem item) {
        Pedido pedido = visible(sesion, pedidoId);
        if (pedido.getEstado() != EstadoPedido.BORRADOR) {
            throw new EstadoInvalidoException("Solo se pueden agregar juegos a un pedido en borrador");
        }
        validador.validar(item.juegoId(), item.fechaEvento(), item.horas(), LocalDate.now(reloj));

        boolean yaEsta = pedido.getItems().stream().anyMatch(i ->
                i.getJuegoId().equals(item.juegoId()) && item.fechaEvento().equals(i.getFechaEvento()));
        if (yaEsta) return pedido; // mismo juego y fecha en el mismo pedido: no se duplica la línea

        int precio = catalogo.precioHoraDe(item.juegoId());
        tomarCandado(item.juegoId(), item.fechaEvento(), pedidoId);
        ciclo.agregarItem(pedido, new Reserva(item.juegoId(), item.fechaEvento(), item.horas(), precio));
        return pedidos.guardar(pedido);
    }

    /** BORRADOR -> PENDIENTE. Revalida los candados porque el plazo de un borrador puede haber vencido. */
    public Pedido confirmar(Sesion sesion, int pedidoId, DatosEntrega entrega) {
        Pedido pedido = visible(sesion, pedidoId);
        ciclo.verificarConfirmable(pedido); // doble envío -> 409, antes de tocar los candados
        for (Reserva r : pedido.getItems()) tomarCandado(r.getJuegoId(), r.getFechaEvento(), pedidoId);
        ciclo.confirmar(pedido, entrega);
        // pedido confirmado: el candado deja de vencer
        for (SlotReserva s : candados.listarDePedido(pedidoId)) {
            s.setExpira(null);
            candados.guardar(s);
        }
        return pedidos.guardar(pedido);
    }

    /** Solo administrador: confirma que el pago llegó (transferencia). PENDIENTE -> CONFIRMADO. */
    public Pedido marcarPagado(Sesion sesion, int pedidoId) {
        acceso.exigirAdmin(sesion);
        Pedido pedido = buscar(pedidoId);
        ciclo.marcarPagado(pedido);
        return pedidos.guardar(pedido);
    }

    public Pedido cancelar(Sesion sesion, int pedidoId) {
        Pedido pedido = visible(sesion, pedidoId);
        ciclo.cancelar(pedido);
        candados.liberarDePedido(pedidoId); // el juego vuelve a quedar libre para otros
        return pedidos.guardar(pedido);
    }

    /** Token de cobro firmado (pedido + dueño + monto) que Pagos exige para iniciar el pago. Solo para pedidos pendientes. */
    @Transactional(readOnly = true)
    public String emitirTokenCobro(Sesion sesion, int pedidoId) {
        Pedido p = visible(sesion, pedidoId);
        if (p.getEstado() != EstadoPedido.PENDIENTE) {
            throw new EstadoInvalidoException("Solo se puede pagar un pedido pendiente");
        }
        return emisorCobro.emitir(p.getId(), p.getUsuarioId(), p.getTotal());
    }

    // ---------- candados de reserva ----------

    /**
     * Toma (o renueva) el candado de (juego, fecha) para este pedido. Pasos:
     * 1) libera los candados vencidos de borradores abandonados; 2) si ya existe, es nuestro (se renueva) o de otro (409);
     * 3) si no existe, lo crea y deja que la restricción UNIQUE de la base resuelva una carrera simultánea.
     */
    private void tomarCandado(String juegoId, LocalDate fecha, int pedidoId) {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        candados.liberarVencidos(ahora);
        var existente = candados.buscar(juegoId, fecha);
        if (existente.isPresent()) {
            SlotReserva s = existente.get();
            if (s.getPedidoId() != pedidoId) throw ocupado(fecha);
            if (s.getExpira() != null) { // los permanentes no vencen; los de borrador renuevan su plazo
                s.setExpira(ahora.plusMinutes(retencionMinutos));
                candados.guardar(s);
            }
            return;
        }
        if (!candados.intentarTomar(new SlotReserva(juegoId, fecha, pedidoId, ahora.plusMinutes(retencionMinutos)))) {
            throw ocupado(fecha);
        }
    }

    private static ReservaOcupadaException ocupado(LocalDate fecha) {
        return new ReservaOcupadaException("Ese juego ya está reservado el " + fecha + " por otro pedido");
    }

    /** Carga el pedido y comprueba que quien pregunta puede verlo (404 si no existe o es de otro). */
    private Pedido visible(Sesion sesion, int pedidoId) {
        Pedido p = buscar(pedidoId);
        acceso.exigirVisible(sesion, p);
        return p;
    }

    private Pedido buscar(int pedidoId) {
        return pedidos.buscarPorId(pedidoId).orElseThrow(() -> new PedidoNoEncontradoException(pedidoId));
    }
}
