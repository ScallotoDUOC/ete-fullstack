package juegaYa.Usuarios.api;

import jakarta.validation.Valid;
import juegaYa.Usuarios.api.dto.LoginRequest;
import juegaYa.Usuarios.api.dto.LoginResponse;
import juegaYa.Usuarios.api.dto.PerfilRequest;
import juegaYa.Usuarios.api.dto.RegistroRequest;
import juegaYa.Usuarios.api.dto.UsuarioResponse;
import juegaYa.Usuarios.application.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Capa HTTP de Usuarios. Solo traduce request/response y delega en AuthService; los errores los convierte
 * ManejadorErrores. Nunca devuelve la entidad Usuario (traería el hash de la contraseña): siempre un DTO.
 * Las rutas protegidas leen el JWT del header Authorization; AuthService lo valida, incluida su revocación.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /** POST /api/auth/registro -> 201 con el usuario creado. */
    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthMapper.aRespuesta(auth.registrar(AuthMapper.aComando(dto))));
    }

    /** POST /api/auth/login -> JWT + datos del usuario. */
    @PostMapping("/login")
    public LoginResponse iniciarSesion(@Valid @RequestBody LoginRequest dto) {
        return AuthMapper.aRespuesta(auth.iniciarSesion(dto.email(), dto.password()));
    }

    /** POST /api/auth/logout con "Authorization: Bearer <token>" -> 204. */
    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(@RequestHeader(value = "Authorization", required = false) String authorization) {
        auth.cerrarSesion(BearerToken.de(authorization));
        return ResponseEntity.noContent().build();
    }

    /** GET /api/auth/me -> el usuario dueño del token. */
    @GetMapping("/me")
    public UsuarioResponse yo(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return AuthMapper.aRespuesta(auth.validarToken(BearerToken.de(authorization)));
    }

    /** PUT /api/auth/me: el dueño del token edita su nombre, teléfono y dirección (y el RUT si aún no tenía). */
    @PutMapping("/me")
    public UsuarioResponse actualizarPerfil(@RequestHeader(value = "Authorization", required = false) String authorization,
                                            @Valid @RequestBody PerfilRequest dto) {
        return AuthMapper.aRespuesta(auth.actualizarPerfil(BearerToken.de(authorization), AuthMapper.aComando(dto)));
    }

    /** GET /api/auth/usuarios: lista de usuarios. Solo administradores. */
    @GetMapping("/usuarios")
    public List<UsuarioResponse> usuarios(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return auth.listarUsuarios(BearerToken.de(authorization)).stream().map(AuthMapper::aRespuesta).toList();
    }

    /** GET /api/auth/favoritos: ids de los juegos favoritos del usuario del token. */
    @GetMapping("/favoritos")
    public List<String> favoritos(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return auth.listarFavoritos(BearerToken.de(authorization));
    }

    /** PUT /api/auth/favoritos/{juegoId}: marca el juego como favorito (idempotente) -> 204. */
    @PutMapping("/favoritos/{juegoId}")
    public ResponseEntity<Void> agregarFavorito(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                @PathVariable String juegoId) {
        auth.agregarFavorito(BearerToken.de(authorization), juegoId);
        return ResponseEntity.noContent().build();
    }

    /** DELETE /api/auth/favoritos/{juegoId}: quita el juego de los favoritos -> 204. */
    @DeleteMapping("/favoritos/{juegoId}")
    public ResponseEntity<Void> quitarFavorito(@RequestHeader(value = "Authorization", required = false) String authorization,
                                               @PathVariable String juegoId) {
        auth.quitarFavorito(BearerToken.de(authorization), juegoId);
        return ResponseEntity.noContent().build();
    }
}
