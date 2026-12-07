package juegaYa.Usuarios.application.port;

import juegaYa.Usuarios.domain.model.Sesion;

import java.time.LocalDateTime;
import java.util.Optional;

/** Puerto de salida: las sesiones abiertas (la llave es el token = jti del JWT). */
public interface SesionRepositorio {
    Sesion guardar(Sesion sesion);
    Optional<Sesion> buscarPorToken(String token);
    /**
     * Cierra la sesión con UN solo UPDATE atómico (adelanta su expiración a {@code ahora} si aún no vencía), sin leerla y
     * guardarla. Así varios "cerrar sesión" seguidos no se pelean por la fila. Devuelve cuántas filas cambió (0 si ya estaba cerrada).
     */
    int cerrar(String token, LocalDateTime ahora);
}
