package juegaYa.Usuarios.application;

import juegaYa.Usuarios.application.comando.CambioPerfil;
import juegaYa.Usuarios.application.comando.Registro;
import juegaYa.Usuarios.application.port.FavoritoRepositorio;
import juegaYa.Usuarios.application.port.SesionRepositorio;
import juegaYa.Usuarios.application.port.UsuarioRepositorio;
import juegaYa.Usuarios.domain.exception.AutenticacionException;
import juegaYa.Usuarios.domain.exception.EmailYaRegistradoException;
import juegaYa.Usuarios.domain.exception.RutYaRegistradoException;
import juegaYa.Usuarios.domain.model.Favorito;
import juegaYa.Usuarios.domain.model.Rol;
import juegaYa.Usuarios.domain.model.Sesion;
import juegaYa.Usuarios.domain.model.Usuario;
import juegaYa.Usuarios.domain.service.HasherPassword;
import juegaYa.Usuarios.domain.service.NormalizadorRut;
import juegaYa.Usuarios.domain.service.PoliticaSesion;
import juegaYa.Usuarios.domain.service.ReglasUsuario;
import juegaYa.Usuarios.security.JwtUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Casos de uso de Usuarios: registro, inicio y cierre de sesión, perfil y favoritos.
 *
 * <p>Cómo se relacionan las piezas: el JWT firmado (JwtUtil) prueba QUIÉN eres y que el token no fue alterado ni venció;
 * la sesión guardada en la base (cuyo token es el jti del JWT) permite REVOCAR: al cerrar sesión se adelanta su
 * vencimiento y desde ese momento el mismo JWT deja de servir aquí. Las reglas de datos y de contraseñas están en
 * domain.service; este servicio solo las orquesta y usa los puertos para persistir.
 */
@Service
public class AuthService {

    private final UsuarioRepositorio usuarios;
    private final SesionRepositorio sesiones;
    private final FavoritoRepositorio favoritos;
    private final JwtUtil jwt;
    private final HasherPassword hasher;
    private final ReglasUsuario reglas;
    private final NormalizadorRut ruts;
    private final PoliticaSesion politicaSesion;
    private final Clock reloj;

    public AuthService(UsuarioRepositorio usuarios, SesionRepositorio sesiones, FavoritoRepositorio favoritos, JwtUtil jwt,
                       HasherPassword hasher, ReglasUsuario reglas, NormalizadorRut ruts, PoliticaSesion politicaSesion, Clock reloj) {
        this.usuarios = usuarios;
        this.sesiones = sesiones;
        this.favoritos = favoritos;
        this.jwt = jwt;
        this.hasher = hasher;
        this.reglas = reglas;
        this.ruts = ruts;
        this.politicaSesion = politicaSesion;
        this.reloj = reloj;
    }

    // ---------- cuenta ----------

    /** Crea una cuenta con rol CLIENTE (los administradores no se crean por aquí). La contraseña se guarda hasheada. */
    @Transactional
    public Usuario registrar(Registro datos) {
        reglas.validarRegistro(datos.nombre(), datos.email(), datos.password());
        String rut = ruts.normalizar(datos.rut());
        String email = reglas.normalizarEmail(datos.email());
        if (usuarios.existePorEmail(email)) throw new EmailYaRegistradoException(email);
        if (usuarios.existePorRut(rut)) throw new RutYaRegistradoException(rut);
        Usuario usuario = new Usuario(datos.nombre().trim(), email, hasher.hashear(datos.password()), Rol.CLIENTE, LocalDateTime.now(reloj));
        usuario.setRut(rut);
        return usuarios.guardar(usuario);
    }

    /**
     * Cambia nombre, teléfono y dirección del dueño del token. El RUT solo se puede fijar si la cuenta aún no tiene uno;
     * si ya lo tiene, se ignora lo que llegue.
     */
    @Transactional
    public Usuario actualizarPerfil(String token, CambioPerfil cambio) {
        Usuario usuario = validarToken(token);
        if (cambio.nombre() == null || cambio.nombre().isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        usuario.setNombre(cambio.nombre().trim());
        usuario.setTelefono(reglas.limpiarOpcional(cambio.telefono()));
        usuario.setDireccion(reglas.limpiarOpcional(cambio.direccion()));
        if (usuario.getRut() == null && cambio.rut() != null && !cambio.rut().isBlank()) {
            String rut = ruts.normalizar(cambio.rut());
            if (usuarios.existePorRut(rut)) throw new RutYaRegistradoException(rut);
            usuario.setRut(rut);
        }
        return usuarios.guardar(usuario);
    }

    /** Solo un administrador puede ver la lista completa de usuarios. */
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios(String token) {
        if (validarToken(token).getRol() != Rol.ADMINISTRADOR) {
            throw new AutenticacionException("Solo un administrador puede ver la lista de usuarios");
        }
        return usuarios.listar();
    }

    // ---------- sesión ----------

    /**
     * Abre una sesión si el email y la contraseña coinciden y la cuenta está activa, y emite su JWT.
     * Ante cualquier falla responde lo mismo, para no filtrar qué parte falló (email inexistente, clave mala o cuenta inactiva).
     */
    @Transactional
    public SesionIniciada iniciarSesion(String email, String password) {
        Usuario usuario = (email == null) ? null : usuarios.buscarPorEmail(reglas.normalizarEmail(email)).orElse(null);
        if (usuario == null || !usuario.isActivo() || !hasher.verificar(password, usuario.getPassword())) {
            throw new AutenticacionException("Email o contraseña incorrectos");
        }
        Sesion sesion = sesiones.guardar(politicaSesion.abrir(usuario.getId(), LocalDateTime.now(reloj)));
        return new SesionIniciada(emitirJwt(usuario, sesion), sesion.getExpiraEn(), usuario);
    }

    /** Cierra la sesión del token (y por tanto lo revoca). Cerrar dos veces es inofensivo; un token desconocido es 401. */
    @Transactional
    public void cerrarSesion(String token) {
        Sesion sesion = buscarSesion(token);
        sesiones.cerrar(sesion.getToken(), LocalDateTime.now(reloj));
    }

    /** Devuelve el usuario dueño del token, siempre que la sesión siga vigente y la cuenta activa. */
    @Transactional(readOnly = true)
    public Usuario validarToken(String token) {
        Sesion sesion = buscarSesion(token);
        if (!politicaSesion.estaVigente(sesion, LocalDateTime.now(reloj))) {
            throw new AutenticacionException("La sesión expiró o fue cerrada");
        }
        return usuarios.buscarPorId(sesion.getUsuarioId())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new AutenticacionException("La cuenta ya no está disponible"));
    }

    /**
     * JWT de una sesión recién abierta: sub = id del usuario, rol, jti = token de la sesión (permite revocar) y
     * exp = vencimiento de la sesión.
     */
    private String emitirJwt(Usuario usuario, Sesion sesion) {
        long iat = reloj.instant().getEpochSecond();
        long exp = sesion.getExpiraEn().atZone(reloj.getZone()).toEpochSecond();
        return jwt.generar(String.valueOf(usuario.getId()), usuario.getRol().name(), sesion.getToken(), iat, exp);
    }

    /** Comprueba el JWT (firma y vencimiento) y que su jti sea una sesión conocida de ese mismo usuario. */
    private Sesion buscarSesion(String token) {
        if (token == null || token.isBlank()) {
            throw new AutenticacionException("Falta el token de sesión");
        }
        JwtUtil.Claims claims;
        try {
            claims = jwt.verificar(token);
        } catch (JwtUtil.JwtException e) {
            throw new AutenticacionException("Token inválido: " + e.getMessage());
        }
        Sesion sesion = sesiones.buscarPorToken(claims.jti())
                .orElseThrow(() -> new AutenticacionException("Token de sesión inválido"));
        if (!String.valueOf(sesion.getUsuarioId()).equals(claims.sub())) {
            throw new AutenticacionException("Token de sesión inválido");
        }
        return sesion;
    }

    // ---------- favoritos ----------

    /** Ids de los juegos favoritos del dueño del token (cada usuario ve solo los suyos). */
    @Transactional(readOnly = true)
    public List<String> listarFavoritos(String token) {
        Usuario usuario = validarToken(token);
        return favoritos.listarDe(usuario.getId()).stream().map(Favorito::getJuegoId).toList();
    }

    /** Marca un juego como favorito del dueño del token. Si ya lo era, no pasa nada. */
    @Transactional
    public void agregarFavorito(String token, String juegoId) {
        Usuario usuario = validarToken(token);
        if (juegoId == null || juegoId.isBlank()) {
            throw new IllegalArgumentException("El juego es obligatorio");
        }
        if (!favoritos.existe(usuario.getId(), juegoId)) {
            favoritos.guardar(new Favorito(usuario.getId(), juegoId));
        }
    }

    /** Quita un juego de los favoritos del dueño del token. Si no estaba, no pasa nada. */
    @Transactional
    public void quitarFavorito(String token, String juegoId) {
        Usuario usuario = validarToken(token);
        favoritos.eliminar(usuario.getId(), juegoId);
    }
}
