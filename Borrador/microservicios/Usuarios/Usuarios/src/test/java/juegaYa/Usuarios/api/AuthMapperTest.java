package juegaYa.Usuarios.api;

import juegaYa.Usuarios.api.dto.LoginResponse;
import juegaYa.Usuarios.api.dto.PerfilRequest;
import juegaYa.Usuarios.api.dto.RegistroRequest;
import juegaYa.Usuarios.application.SesionIniciada;
import juegaYa.Usuarios.domain.model.Rol;
import juegaYa.Usuarios.domain.model.Usuario;
import org.junit.jupiter.api.Test;

import static juegaYa.Usuarios.support.Fakes.AHORA;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthMapperTest {

    @Test
    void usuarioARespuestaCopiaLosCampos() {
        Usuario u = new Usuario("Ana", "ana@x.cl", "HASH", Rol.ADMINISTRADOR, AHORA);
        u.setId(4);
        u.setRut("12345678-5");
        u.setTelefono("912345678");
        u.setDireccion("Calle 1");
        var r = AuthMapper.aRespuesta(u);
        assertEquals(4, r.id());
        assertEquals("Ana", r.nombre());
        assertEquals("12345678-5", r.rut());
        assertEquals(Rol.ADMINISTRADOR, r.rol());
        assertEquals(AHORA, r.fechaRegistro());
    }

    @Test
    void loginRespuestaLlevaJwtYVencimiento() {
        Usuario u = new Usuario("Ana", "ana@x.cl", "HASH", Rol.CLIENTE, AHORA);
        LoginResponse r = AuthMapper.aRespuesta(new SesionIniciada("jwt.x.y", AHORA.plusHours(8), u));
        assertEquals("jwt.x.y", r.token());
        assertEquals(AHORA.plusHours(8), r.expiraEn());
        assertEquals("ana@x.cl", r.usuario().email());
    }

    @Test
    void requestsAComandos() {
        var reg = AuthMapper.aComando(new RegistroRequest("Ana", "a@x.cl", "1-9", "clave1"));
        assertEquals("Ana", reg.nombre());
        assertEquals("clave1", reg.password());
        assertEquals("1-9", reg.rut());
        var per = AuthMapper.aComando(new PerfilRequest("Ana", "912345678", "Calle", "1-9"));
        assertEquals("912345678", per.telefono());
        assertEquals("Calle", per.direccion());
    }
}
