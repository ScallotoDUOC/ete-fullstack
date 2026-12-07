package juegaYa.Pedidos.domain.service;

import java.time.LocalDate;

/**
 * Reglas de entrada de un juego nuevo en un pedido. Validar aquí (y no en el controlador) hace que la regla
 * valga igual venga la petición de la API, de otro servicio o de una prueba.
 */
public final class ValidadorItem {

    public static final int HORAS_MINIMAS = 1;
    public static final int HORAS_MAXIMAS = 24;

    /** Lanza IllegalArgumentException (HTTP 400) con el mensaje que ve el usuario si algún dato no es válido. */
    public void validar(String juegoId, LocalDate fechaEvento, int horas, LocalDate hoy) {
        if (juegoId == null || juegoId.isBlank()) {
            throw new IllegalArgumentException("El juego es obligatorio");
        }
        if (fechaEvento == null) {
            throw new IllegalArgumentException("La fecha del evento es obligatoria");
        }
        if (fechaEvento.isBefore(hoy)) {
            throw new IllegalArgumentException("La fecha del evento ya pasó");
        }
        if (horas < HORAS_MINIMAS || horas > HORAS_MAXIMAS) {
            throw new IllegalArgumentException("Las horas deben estar entre " + HORAS_MINIMAS + " y " + HORAS_MAXIMAS);
        }
    }
}
