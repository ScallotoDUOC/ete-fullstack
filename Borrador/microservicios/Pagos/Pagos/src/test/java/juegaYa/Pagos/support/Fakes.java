package juegaYa.Pagos.support;

import juegaYa.Pagos.application.port.PagoRepositorio;
import juegaYa.Pagos.domain.model.Pago;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Dobles de prueba a mano para los puertos de Pagos (resultado verificable, sin Mockito). */
public final class Fakes {

    private Fakes() { }

    /** Reloj congelado: 15-ene-2030 10:00 UTC. */
    public static final Clock RELOJ = Clock.fixed(Instant.parse("2030-01-15T10:00:00Z"), ZoneOffset.UTC);
    public static final LocalDateTime AHORA = LocalDateTime.now(RELOJ);

    /** Pagos en memoria con ids correlativos y la misma unicidad de cobro_jti que la tabla real. */
    public static final class PagosEnMemoria implements PagoRepositorio {
        public final Map<Integer, Pago> datos = new HashMap<>();
        private int siguienteId = 1;

        @Override
        public Pago guardar(Pago pago) {
            if (pago.getId() == 0) pago.setId(siguienteId++);
            datos.put(pago.getId(), pago);
            return pago;
        }

        @Override
        public Optional<Pago> buscarPorId(int id) { return Optional.ofNullable(datos.get(id)); }

        @Override
        public Optional<Pago> buscarUltimoDePedido(int pedidoId) {
            return datos.values().stream().filter(p -> p.getPedidoId() == pedidoId).reduce((a, b) -> a.getId() > b.getId() ? a : b);
        }

        @Override
        public boolean existeCobroJti(String jti) {
            return datos.values().stream().anyMatch(p -> jti.equals(p.getCobroJti()));
        }
    }
}
