package juegaYa.Pedidos.support;

import juegaYa.Pedidos.application.port.CandadoReservaRepositorio;
import juegaYa.Pedidos.application.port.CatalogoPort;
import juegaYa.Pedidos.application.port.EmisorTokenCobro;
import juegaYa.Pedidos.application.port.PedidoRepositorio;
import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import juegaYa.Pedidos.domain.model.EstadoPedido;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.domain.model.SlotReserva;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Dobles de prueba escritos a mano para los puertos de la aplicación. Se usan en vez de Mockito porque los puertos son
 * interfaces pequeñas: un doble con memoria real se lee mejor y las pruebas verifican el RESULTADO, no las llamadas.
 */
public final class Fakes {

    private Fakes() { }

    /** Reloj congelado: 15-ene-2030 10:00 UTC. Toda fecha de prueba se calcula a partir de HOY. */
    public static final Clock RELOJ = Clock.fixed(Instant.parse("2030-01-15T10:00:00Z"), ZoneOffset.UTC);
    public static final LocalDate HOY = LocalDate.now(RELOJ);
    public static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);

    /** Pedidos en memoria; asigna ids correlativos al guardar un pedido nuevo (como lo haría la base). */
    public static final class PedidosEnMemoria implements PedidoRepositorio {
        public final Map<Integer, Pedido> datos = new HashMap<>();
        public int guardados = 0;
        private int siguienteId = 1;

        public Pedido existente(int id, int usuarioId) {
            Pedido p = new Pedido(usuarioId);
            p.setId(id);
            datos.put(id, p);
            return p;
        }

        @Override
        public Pedido guardar(Pedido pedido) {
            if (pedido.getId() == 0) pedido.setId(siguienteId++);
            datos.put(pedido.getId(), pedido);
            guardados++;
            return pedido;
        }

        @Override
        public Optional<Pedido> buscarPorId(int id) { return Optional.ofNullable(datos.get(id)); }

        @Override
        public List<Pedido> listarPorUsuario(int usuarioId) {
            return datos.values().stream().filter(p -> p.getUsuarioId() == usuarioId)
                    .sorted((a, b) -> Integer.compare(a.getId(), b.getId())).toList();
        }

        @Override
        public Optional<Pedido> buscarBorradorDe(int usuarioId) {
            return datos.values().stream()
                    .filter(p -> p.getUsuarioId() == usuarioId && p.getEstado() == EstadoPedido.BORRADOR)
                    .reduce((a, b) -> a.getId() > b.getId() ? a : b);
        }
    }

    /** Candados en memoria con la misma restricción UNIQUE (juego, fecha) que la tabla real. */
    public static final class CandadosEnMemoria implements CandadoReservaRepositorio {
        public final List<SlotReserva> slots = new ArrayList<>();
        public final List<Integer> pedidosLiberados = new ArrayList<>();
        /** Simula que otro cliente gana la carrera justo entre la consulta y el INSERT. */
        public boolean otroGanaLaCarrera = false;

        @Override
        public Optional<SlotReserva> buscar(String juegoId, LocalDate fecha) {
            return slots.stream().filter(s -> s.getJuegoId().equals(juegoId) && s.getFecha().equals(fecha)).findFirst();
        }

        @Override
        public List<SlotReserva> listarDePedido(int pedidoId) {
            return slots.stream().filter(s -> s.getPedidoId() == pedidoId).toList();
        }

        @Override
        public void guardar(SlotReserva candado) {
            if (!slots.contains(candado)) slots.add(candado);
        }

        @Override
        public void liberarDePedido(int pedidoId) {
            pedidosLiberados.add(pedidoId);
            slots.removeIf(s -> s.getPedidoId() == pedidoId);
        }

        @Override
        public void liberarVencidos(LocalDateTime ahora) {
            slots.removeIf(s -> s.getExpira() != null && s.getExpira().isBefore(ahora));
        }

        @Override
        public boolean intentarTomar(SlotReserva candado) {
            if (otroGanaLaCarrera || buscar(candado.getJuegoId(), candado.getFecha()).isPresent()) return false;
            slots.add(candado);
            return true;
        }
    }

    /** Catálogo con precios fijos; un juego sin precio no existe. */
    public static final class CatalogoFijo implements CatalogoPort {
        public final Map<String, Integer> precios = new HashMap<>();
        public boolean caido = false;
        public int consultas = 0;

        @Override
        public int precioHoraDe(String juegoId) {
            consultas++;
            if (caido) throw new ServicioNoDisponibleException("sin catálogo");
            Integer p = precios.get(juegoId);
            if (p == null) throw new IllegalArgumentException("El juego " + juegoId + " no existe");
            return p;
        }
    }

    /** Emisor que deja registrado qué se firmó. */
    public static final class EmisorRegistrador implements EmisorTokenCobro {
        public int pedidoId, usuarioId, monto;

        @Override
        public String emitir(int pedidoId, int usuarioId, int monto) {
            this.pedidoId = pedidoId;
            this.usuarioId = usuarioId;
            this.monto = monto;
            return "token-" + pedidoId + "-" + usuarioId + "-" + monto;
        }
    }
}
