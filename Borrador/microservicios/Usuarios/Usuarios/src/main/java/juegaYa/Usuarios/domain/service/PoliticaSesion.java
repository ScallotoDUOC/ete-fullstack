package juegaYa.Usuarios.domain.service;

import juegaYa.Usuarios.domain.model.Sesion;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.function.Supplier;

/**
 * Reglas de la sesión: cuánto dura, cómo se abre y cuándo deja de servir. El generador del identificador se inyecta
 * (en producción un UUID aleatorio, que es a la vez el jti del JWT) para que las pruebas sean deterministas.
 */
public final class PoliticaSesion {

    public static final Duration DURACION = Duration.ofHours(8);

    private final Supplier<String> generadorToken;

    public PoliticaSesion(Supplier<String> generadorToken) {
        this.generadorToken = generadorToken;
    }

    /** Abre una sesión nueva que vence {@link #DURACION} después de {@code ahora}. */
    public Sesion abrir(Integer usuarioId, LocalDateTime ahora) {
        return new Sesion(generadorToken.get(), usuarioId, ahora, ahora.plus(DURACION));
    }

    /** La sesión sirve mientras no haya llegado su fecha de expiración (cerrar = adelantarla al momento actual). */
    public boolean estaVigente(Sesion sesion, LocalDateTime ahora) {
        return sesion.getExpiraEn() != null && ahora.isBefore(sesion.getExpiraEn());
    }
}
