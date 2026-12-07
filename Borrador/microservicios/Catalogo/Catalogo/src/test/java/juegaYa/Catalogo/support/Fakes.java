package juegaYa.Catalogo.support;

import juegaYa.Catalogo.application.port.BloqueoRepositorio;
import juegaYa.Catalogo.application.port.JuegoRepositorio;
import juegaYa.Catalogo.application.port.ResenaRepositorio;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.Resena;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dobles en memoria de los puertos del Catálogo y un reloj fijo, para probar los casos de uso sin base de datos. */
public final class Fakes {

    private Fakes() { }

    public static final Instant INSTANTE = Instant.parse("2030-01-15T10:00:00Z");
    public static final Clock RELOJ = Clock.fixed(INSTANTE, ZoneOffset.UTC);
    public static final LocalDate HOY = LocalDate.of(2030, 1, 15);

    public static Juego juego(String id, String nombre, Categoria cat, int precio, boolean activo) {
        return new Juego(id, nombre, cat, precio, null, null, null, activo);
    }

    public static final class JuegosEnMemoria implements JuegoRepositorio {
        public final Map<String, Juego> datos = new LinkedHashMap<>();

        @Override public Juego guardar(Juego j) { datos.put(j.getId(), j); return j; }
        @Override public Optional<Juego> buscarPorId(String id) { return Optional.ofNullable(datos.get(id)); }
        @Override public boolean existe(String id) { return datos.containsKey(id); }
        @Override public void eliminar(String id) { datos.remove(id); }
        @Override public List<Juego> listar() { return new ArrayList<>(datos.values()); }
        @Override public long contar() { return datos.size(); }
    }

    public static final class ResenasEnMemoria implements ResenaRepositorio {
        public final List<Resena> datos = new ArrayList<>();
        private int siguiente = 1;

        @Override
        public Resena guardar(Resena r) {
            if (r.getId() == null) r.setId(siguiente++);
            datos.add(r);
            return r;
        }

        @Override public List<Resena> listarDeJuego(String juegoId) { return datos.stream().filter(r -> r.getJuegoId().equals(juegoId)).toList(); }
    }

    public static final class BloqueosEnMemoria implements BloqueoRepositorio {
        public final List<BloqueoFecha> datos = new ArrayList<>();
        private int siguiente = 1;

        @Override
        public BloqueoFecha guardar(BloqueoFecha b) {
            if (b.getId() == null) b.setId(siguiente++);
            datos.add(b);
            return b;
        }

        @Override public List<BloqueoFecha> listarDeJuego(String juegoId) { return datos.stream().filter(b -> b.getJuegoId().equals(juegoId)).toList(); }

        @Override
        public List<BloqueoFecha> listarDeJuegoYFecha(String juegoId, LocalDate fecha) {
            return datos.stream().filter(b -> b.getJuegoId().equals(juegoId) && b.getFecha().equals(fecha)).toList();
        }

        @Override
        public List<BloqueoFecha> listarDeReserva(Integer reservaId) {
            return datos.stream().filter(b -> reservaId.equals(b.getReservaId())).toList();
        }

        @Override public void eliminar(List<BloqueoFecha> bloqueos) { datos.removeAll(bloqueos); }
    }
}
