package juegaYa.Usuarios.support;

import juegaYa.Usuarios.application.port.FavoritoRepositorio;
import juegaYa.Usuarios.application.port.SesionRepositorio;
import juegaYa.Usuarios.application.port.UsuarioRepositorio;
import juegaYa.Usuarios.domain.model.Favorito;
import juegaYa.Usuarios.domain.model.Sesion;
import juegaYa.Usuarios.domain.model.Usuario;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dobles en memoria de los puertos de Usuarios y un reloj fijo, para probar los casos de uso sin base de datos. */
public final class Fakes {

    private Fakes() { }

    /** Reloj congelado; las pruebas lo "avanzan" creando otro con {@link #relojEn}. */
    public static final Instant INSTANTE = Instant.parse("2030-01-15T10:00:00Z");
    public static final Clock RELOJ = Clock.fixed(INSTANTE, ZoneOffset.UTC);
    public static final LocalDateTime AHORA = LocalDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);

    public static Clock relojEn(Instant instante) {
        return Clock.fixed(instante, ZoneOffset.UTC);
    }

    public static final class UsuariosEnMemoria implements UsuarioRepositorio {
        private final Map<Integer, Usuario> datos = new LinkedHashMap<>();
        private int siguiente = 1;

        @Override
        public Usuario guardar(Usuario usuario) {
            if (usuario.getId() == null) usuario.setId(siguiente++);
            datos.put(usuario.getId(), usuario);
            return usuario;
        }

        @Override public Optional<Usuario> buscarPorId(int id) { return Optional.ofNullable(datos.get(id)); }

        @Override
        public Optional<Usuario> buscarPorEmail(String email) {
            return datos.values().stream().filter(u -> u.getEmail().equals(email)).findFirst();
        }

        @Override public boolean existePorEmail(String email) { return buscarPorEmail(email).isPresent(); }

        @Override
        public boolean existePorRut(String rut) {
            return datos.values().stream().anyMatch(u -> rut.equals(u.getRut()));
        }

        @Override public List<Usuario> listar() { return new ArrayList<>(datos.values()); }
    }

    public static final class SesionesEnMemoria implements SesionRepositorio {
        public final Map<String, Sesion> datos = new LinkedHashMap<>();

        @Override
        public Sesion guardar(Sesion sesion) {
            datos.put(sesion.getToken(), sesion);
            return sesion;
        }

        @Override public Optional<Sesion> buscarPorToken(String token) { return Optional.ofNullable(datos.get(token)); }

        /** Misma semántica que el UPDATE real: solo cambia las sesiones que aún no vencían. */
        @Override
        public int cerrar(String token, LocalDateTime ahora) {
            Sesion s = datos.get(token);
            if (s == null || !s.getExpiraEn().isAfter(ahora)) return 0;
            s.setExpiraEn(ahora);
            return 1;
        }
    }

    public static final class FavoritosEnMemoria implements FavoritoRepositorio {
        private final List<Favorito> datos = new ArrayList<>();

        @Override
        public List<Favorito> listarDe(int usuarioId) {
            return datos.stream().filter(f -> f.getUsuarioId() == usuarioId).toList();
        }

        @Override
        public boolean existe(int usuarioId, String juegoId) {
            return datos.stream().anyMatch(f -> f.getUsuarioId() == usuarioId && f.getJuegoId().equals(juegoId));
        }

        @Override
        public Favorito guardar(Favorito favorito) {
            datos.add(favorito);
            return favorito;
        }

        @Override
        public void eliminar(int usuarioId, String juegoId) {
            datos.removeIf(f -> f.getUsuarioId() == usuarioId && f.getJuegoId().equals(juegoId));
        }
    }
}
