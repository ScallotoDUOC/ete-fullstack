package juegaYa.Pedidos.api.dto;

import java.time.LocalDate;

/**
 * Cuerpo de POST /pedidos/{id}/items: un juego, la fecha del evento y las horas.
 * {@code precioHora} se acepta solo por compatibilidad con clientes antiguos y se IGNORA: el precio lo fija el Catálogo.
 */
public record AgregarItemRequest(String juegoId, LocalDate fechaEvento, int horas, Integer precioHora) { }
