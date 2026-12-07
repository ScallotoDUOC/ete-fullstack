package juegaYa.Usuarios.application;

import juegaYa.Usuarios.application.comando.CambioPerfil;
import juegaYa.Usuarios.application.comando.Registro;
import juegaYa.Usuarios.domain.exception.AutenticacionException;
import juegaYa.Usuarios.domain.exception.EmailYaRegistradoException;
import juegaYa.Usuarios.domain.exception.RutYaRegistradoException;
import juegaYa.Usuarios.domain.model.Rol;
import juegaYa.Usuarios.domain.model.Usuario;
import juegaYa.Usuarios.domain.service.HasherPassword;
import juegaYa.Usuarios.domain.service.NormalizadorRut;
import juegaYa.Usuarios.domain.service.PoliticaSesion;
import juegaYa.Usuarios.domain.service.ReglasUsuario;
import juegaYa.Usuarios.security.JwtUtil;
import juegaYa.Usuarios.support.Fakes.FavoritosEnMemoria;
import juegaYa.Usuarios.support.Fakes.SesionesEnMemoria;
import juegaYa.Usuarios.support.Fakes.UsuariosEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;

import static juegaYa.Usuarios.support.Fakes.AHORA;
import static juegaYa.Usuarios.support.Fakes.INSTANTE;
import static juegaYa.Usuarios.support.Fakes.RELOJ;
import static juegaYa.Usuarios.support.Fakes.relojEn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Casos de uso de Usuarios con puertos en memoria y el JwtUtil real (la firma y el vencimiento se prueban de verdad). */
class AuthServiceTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres!!";
    private static final String RUT_OK = "12.345.678-5";

    private UsuariosEnMemoria usuarios;
    private SesionesEnMemoria sesiones;
    private FavoritosEnMemoria favoritos;
    private HasherPassword hasher;
    private AuthService auth;

    private AuthService servicio(Clock reloj) {
        AtomicInteger n = new AtomicInteger();
        return new AuthService(usuarios, sesiones, favoritos, new JwtUtil(SECRETO, reloj), hasher, new ReglasUsuario(),
                new NormalizadorRut(), new PoliticaSesion(() -> "tok-" + n.incrementAndGet()), reloj);
    }

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosEnMemoria();
        sesiones = new SesionesEnMemoria();
        favoritos = new FavoritosEnMemoria();
        hasher = new HasherPassword(1_000);
        auth = servicio(RELOJ);
    }

    private Usuario registrarAna() {
        return auth.registrar(new Registro("  Ana Pérez ", "Ana@X.cl", "secreta1", RUT_OK));
    }

    // ---------- registro ----------

    @Test
    @DisplayName("registrar crea un CLIENTE con email/RUT normalizados y la clave hasheada")
    void registrar() {
        Usuario u = registrarAna();
        assertEquals("Ana Pérez", u.getNombre());
        assertEquals("ana@x.cl", u.getEmail());
        assertEquals("12345678-5", u.getRut());
        assertEquals(Rol.CLIENTE, u.getRol());
        assertEquals(AHORA, u.getFechaRegistro());
        assertNotEquals("secreta1", u.getPassword());
        assertTrue(hasher.verificar("secreta1", u.getPassword()));
    }

    @Test
    void registrarRechazaDuplicadosYDatosMalos() {
        registrarAna();
        assertThrows(EmailYaRegistradoException.class, () -> auth.registrar(new Registro("Otra", "ANA@x.cl ", "secreta1", "11.111.111-1")));
        assertThrows(RutYaRegistradoException.class, () -> auth.registrar(new Registro("Otra", "otra@x.cl", "secreta1", "12345678-5")));
        assertThrows(IllegalArgumentException.class, () -> auth.registrar(new Registro("Otra", "otra@x.cl", "123", "11.111.111-1")));
        assertThrows(IllegalArgumentException.class, () -> auth.registrar(new Registro("Otra", "otra@x.cl", "secreta1", "11.111.111-2")));
    }

    // ---------- login / validar / logout ----------

    @Test
    void loginEmiteJwtConJtiDeLaSesion() {
        Usuario u = registrarAna();
        SesionIniciada s = auth.iniciarSesion(" ANA@x.cl", "secreta1");
        assertEquals(AHORA.plusHours(8), s.expiraEn());
        assertEquals(u, s.usuario());
        JwtUtil.Claims c = new JwtUtil(SECRETO, RELOJ).verificar(s.jwt());
        assertEquals(String.valueOf(u.getId()), c.sub());
        assertEquals("CLIENTE", c.rol());
        assertEquals("tok-1", c.jti());
        assertEquals(INSTANTE.getEpochSecond(), c.iat());
        assertEquals(INSTANTE.plusSeconds(8 * 3600).getEpochSecond(), c.exp());
        assertEquals(u, auth.validarToken(s.jwt()));
    }

    @Test
    @DisplayName("todas las fallas de login dan el mismo mensaje (no se filtra qué falló)")
    void loginFallaIgual() {
        Usuario u = registrarAna();
        String msg = "Email o contraseña incorrectos";
        assertEquals(msg, assertThrows(AutenticacionException.class, () -> auth.iniciarSesion("ana@x.cl", "mala")).getMessage());
        assertEquals(msg, assertThrows(AutenticacionException.class, () -> auth.iniciarSesion("nadie@x.cl", "secreta1")).getMessage());
        assertEquals(msg, assertThrows(AutenticacionException.class, () -> auth.iniciarSesion(null, "secreta1")).getMessage());
        u.setActivo(false);
        assertEquals(msg, assertThrows(AutenticacionException.class, () -> auth.iniciarSesion("ana@x.cl", "secreta1")).getMessage());
    }

    @Test
    @DisplayName("cerrar sesión revoca el JWT; cerrar dos veces no falla")
    void logout() {
        registrarAna();
        String jwt = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        auth.cerrarSesion(jwt);
        assertThrows(AutenticacionException.class, () -> auth.validarToken(jwt));
        auth.cerrarSesion(jwt);
    }

    @Test
    void sesionVencidaNoSirve() {
        registrarAna();
        String jwt = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        AuthService nueve = servicio(relojEn(INSTANTE.plusSeconds(8 * 3600 - 1)));
        assertEquals("ana@x.cl", nueve.validarToken(jwt).getEmail());
        AuthService despues = servicio(relojEn(INSTANTE.plusSeconds(8 * 3600 + 1)));
        assertThrows(AutenticacionException.class, () -> despues.validarToken(jwt));
    }

    @Test
    void tokensInvalidos() {
        registrarAna();
        String jwt = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        assertThrows(AutenticacionException.class, () -> auth.validarToken(null));
        assertThrows(AutenticacionException.class, () -> auth.validarToken(" "));
        assertThrows(AutenticacionException.class, () -> auth.validarToken("basura"));
        assertThrows(AutenticacionException.class, () -> auth.validarToken(jwt + "x"));
        // firmado con otra clave
        String ajeno = new JwtUtil("otro-secreto-de-prueba-con-mas-de-32-caracteres", RELOJ)
                .generar("1", "CLIENTE", "tok-1", INSTANTE.getEpochSecond(), INSTANTE.getEpochSecond() + 100);
        assertThrows(AutenticacionException.class, () -> auth.validarToken(ajeno));
        // firma correcta pero jti que no es una sesión
        String sinSesion = new JwtUtil(SECRETO, RELOJ).generar("1", "CLIENTE", "no-existe", INSTANTE.getEpochSecond(), INSTANTE.getEpochSecond() + 100);
        assertThrows(AutenticacionException.class, () -> auth.validarToken(sinSesion));
        // firma y jti correctos pero sub de otro usuario
        String otroSub = new JwtUtil(SECRETO, RELOJ).generar("999", "CLIENTE", "tok-1", INSTANTE.getEpochSecond(), INSTANTE.getEpochSecond() + 100);
        assertThrows(AutenticacionException.class, () -> auth.validarToken(otroSub));
    }

    @Test
    void cuentaDesactivadaDejaDeValidar() {
        Usuario u = registrarAna();
        String jwt = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        u.setActivo(false);
        assertThrows(AutenticacionException.class, () -> auth.validarToken(jwt));
    }

    // ---------- perfil ----------

    @Test
    void actualizarPerfil() {
        registrarAna();
        String jwt = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        Usuario u = auth.actualizarPerfil(jwt, new CambioPerfil(" Ana María ", "912345678", " Calle 1 ", "99.999.999-9"));
        assertEquals("Ana María", u.getNombre());
        assertEquals("912345678", u.getTelefono());
        assertEquals("Calle 1", u.getDireccion());
        assertEquals("12345678-5", u.getRut());
        Usuario vacios = auth.actualizarPerfil(jwt, new CambioPerfil("Ana", "", "  ", null));
        assertNull(vacios.getTelefono());
        assertNull(vacios.getDireccion());
        assertThrows(IllegalArgumentException.class, () -> auth.actualizarPerfil(jwt, new CambioPerfil(" ", null, null, null)));
    }

    @Test
    @DisplayName("una cuenta sin RUT puede fijarlo una vez, y no el de otra persona")
    void rutEnPerfil() {
        registrarAna();
        Usuario antigua = new Usuario("Vieja", "vieja@x.cl", hasher.hashear("secreta1"), Rol.CLIENTE, AHORA);
        usuarios.guardar(antigua);
        String jwt = auth.iniciarSesion("vieja@x.cl", "secreta1").jwt();
        assertThrows(RutYaRegistradoException.class, () -> auth.actualizarPerfil(jwt, new CambioPerfil("Vieja", null, null, RUT_OK)));
        assertThrows(IllegalArgumentException.class, () -> auth.actualizarPerfil(jwt, new CambioPerfil("Vieja", null, null, "1-8")));
        assertEquals("11111111-1", auth.actualizarPerfil(jwt, new CambioPerfil("Vieja", null, null, "11.111.111-1")).getRut());
    }

    // ---------- lista de usuarios ----------

    @Test
    void soloAdminListaUsuarios() {
        registrarAna();
        usuarios.guardar(new Usuario("Admin", "admin@x.cl", hasher.hashear("admin123"), Rol.ADMINISTRADOR, AHORA));
        String cliente = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        String admin = auth.iniciarSesion("admin@x.cl", "admin123").jwt();
        assertThrows(AutenticacionException.class, () -> auth.listarUsuarios(cliente));
        assertEquals(2, auth.listarUsuarios(admin).size());
    }

    // ---------- favoritos ----------

    @Test
    void favoritosSonPorUsuarioEIdempotentes() {
        registrarAna();
        auth.registrar(new Registro("Beto", "beto@x.cl", "secreta1", "11.111.111-1"));
        String ana = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        String beto = auth.iniciarSesion("beto@x.cl", "secreta1").jwt();

        auth.agregarFavorito(ana, "j1");
        auth.agregarFavorito(ana, "j1");
        auth.agregarFavorito(ana, "j2");
        auth.agregarFavorito(beto, "j3");
        assertEquals(java.util.List.of("j1", "j2"), auth.listarFavoritos(ana));
        assertEquals(java.util.List.of("j3"), auth.listarFavoritos(beto));

        auth.quitarFavorito(ana, "j1");
        auth.quitarFavorito(ana, "no-estaba");
        assertEquals(java.util.List.of("j2"), auth.listarFavoritos(ana));
        assertFalse(auth.listarFavoritos(beto).isEmpty());
    }

    @Test
    void favoritoExigeSesionYJuego() {
        registrarAna();
        String ana = auth.iniciarSesion("ana@x.cl", "secreta1").jwt();
        assertThrows(AutenticacionException.class, () -> auth.agregarFavorito("x", "j1"));
        assertThrows(IllegalArgumentException.class, () -> auth.agregarFavorito(ana, " "));
    }
}
