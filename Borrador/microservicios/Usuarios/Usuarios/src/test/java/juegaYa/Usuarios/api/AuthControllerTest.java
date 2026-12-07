package juegaYa.Usuarios.api;

import juegaYa.Usuarios.api.dto.LoginRequest;
import juegaYa.Usuarios.api.dto.LoginResponse;
import juegaYa.Usuarios.api.dto.PerfilRequest;
import juegaYa.Usuarios.api.dto.RegistroRequest;
import juegaYa.Usuarios.api.dto.UsuarioResponse;
import juegaYa.Usuarios.application.AuthService;
import juegaYa.Usuarios.domain.exception.AutenticacionException;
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
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static juegaYa.Usuarios.support.Fakes.AHORA;
import static juegaYa.Usuarios.support.Fakes.RELOJ;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Capa HTTP con el caso de uso real y puertos en memoria: rutas, códigos y forma de las respuestas. */
class AuthControllerTest {

    private AuthController controller;
    private UsuariosEnMemoria usuarios;
    private HasherPassword hasher;

    @BeforeEach
    void preparar() {
        usuarios = new UsuariosEnMemoria();
        hasher = new HasherPassword(1_000);
        AuthService servicio = new AuthService(usuarios, new SesionesEnMemoria(), new FavoritosEnMemoria(),
                new JwtUtil("secreto-de-prueba-con-mas-de-32-caracteres!!", RELOJ), hasher, new ReglasUsuario(),
                new NormalizadorRut(), new PoliticaSesion(() -> UUID.randomUUID().toString()), RELOJ);
        controller = new AuthController(servicio);
    }

    private String loginComoAna() {
        controller.registrar(new RegistroRequest("Ana", "ana@x.cl", "12.345.678-5", "secreta1"));
        LoginResponse r = controller.iniciarSesion(new LoginRequest("ana@x.cl", "secreta1"));
        return "Bearer " + r.token();
    }

    @Test
    @DisplayName("registro -> 201 y el cuerpo no trae la contraseña")
    void registro() {
        var r = controller.registrar(new RegistroRequest("Ana", "ana@x.cl", "12.345.678-5", "secreta1"));
        assertEquals(HttpStatus.CREATED, r.getStatusCode());
        UsuarioResponse u = r.getBody();
        assertEquals("ana@x.cl", u.email());
        assertEquals("12345678-5", u.rut());
        assertEquals(Rol.CLIENTE, u.rol());
        assertEquals(AHORA, u.fechaRegistro());
        for (var campo : UsuarioResponse.class.getRecordComponents()) {
            assertEquals(false, campo.getName().toLowerCase().contains("password"));
        }
    }

    @Test
    void loginMeYLogout() {
        String bearer = loginComoAna();
        assertEquals("ana@x.cl", controller.yo(bearer).email());
        assertEquals(HttpStatus.NO_CONTENT, controller.cerrarSesion(bearer).getStatusCode());
        assertThrows(AutenticacionException.class, () -> controller.yo(bearer));
    }

    @Test
    void sinHeaderOMalFormadoEs401() {
        assertThrows(AutenticacionException.class, () -> controller.yo(null));
        assertThrows(AutenticacionException.class, () -> controller.yo("Token abc"));
        assertThrows(AutenticacionException.class, () -> controller.cerrarSesion(null));
    }

    @Test
    void perfil() {
        String bearer = loginComoAna();
        UsuarioResponse u = controller.actualizarPerfil(bearer, new PerfilRequest("Ana M", "912345678", "Calle 1", null));
        assertEquals("Ana M", u.nombre());
        assertEquals("912345678", u.telefono());
        assertEquals("Calle 1", u.direccion());
    }

    @Test
    void listaDeUsuariosSoloAdmin() {
        String cliente = loginComoAna();
        assertThrows(AutenticacionException.class, () -> controller.usuarios(cliente));
        usuarios.guardar(new Usuario("Admin", "admin@x.cl", hasher.hashear("admin123"), Rol.ADMINISTRADOR, AHORA));
        String admin = "Bearer " + controller.iniciarSesion(new LoginRequest("admin@x.cl", "admin123")).token();
        assertEquals(2, controller.usuarios(admin).size());
    }

    @Test
    void favoritos() {
        String bearer = loginComoAna();
        assertEquals(HttpStatus.NO_CONTENT, controller.agregarFavorito(bearer, "j1").getStatusCode());
        controller.agregarFavorito(bearer, "j2");
        assertEquals(List.of("j1", "j2"), controller.favoritos(bearer));
        assertEquals(HttpStatus.NO_CONTENT, controller.quitarFavorito(bearer, "j1").getStatusCode());
        assertEquals(List.of("j2"), controller.favoritos(bearer));
    }

    @Test
    void bearerTokenRecortaEspacios() {
        assertEquals("abc", BearerToken.de("Bearer  abc "));
    }
}
