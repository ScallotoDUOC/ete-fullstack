package juegaYa.Usuarios.api;

import juegaYa.Usuarios.api.dto.LoginResponse;
import juegaYa.Usuarios.api.dto.PerfilRequest;
import juegaYa.Usuarios.api.dto.RegistroRequest;
import juegaYa.Usuarios.api.dto.UsuarioResponse;
import juegaYa.Usuarios.application.SesionIniciada;
import juegaYa.Usuarios.application.comando.CambioPerfil;
import juegaYa.Usuarios.application.comando.Registro;
import juegaYa.Usuarios.domain.model.Usuario;

/** Traduce entre el dominio y los DTO de la API. Garantiza que el hash de la contraseña nunca salga en una respuesta. */
public final class AuthMapper {

    private AuthMapper() { }

    public static UsuarioResponse aRespuesta(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRut(), u.getTelefono(), u.getDireccion(),
                u.getRol(), u.getFechaRegistro());
    }

    public static LoginResponse aRespuesta(SesionIniciada s) {
        return new LoginResponse(s.jwt(), s.expiraEn(), aRespuesta(s.usuario()));
    }

    public static Registro aComando(RegistroRequest r) {
        return new Registro(r.nombre(), r.email(), r.password(), r.rut());
    }

    public static CambioPerfil aComando(PerfilRequest r) {
        return new CambioPerfil(r.nombre(), r.telefono(), r.direccion(), r.rut());
    }
}
