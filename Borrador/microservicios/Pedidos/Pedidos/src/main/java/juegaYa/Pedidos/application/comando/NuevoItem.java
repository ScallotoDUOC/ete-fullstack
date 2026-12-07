package juegaYa.Pedidos.application.comando;

import java.time.LocalDate;

/**
 * Lo que el cliente decide al reservar un juego. No lleva precio: lo pone el servidor consultando el Catálogo.
 */
public record NuevoItem(String juegoId, LocalDate fechaEvento, int horas) { }
