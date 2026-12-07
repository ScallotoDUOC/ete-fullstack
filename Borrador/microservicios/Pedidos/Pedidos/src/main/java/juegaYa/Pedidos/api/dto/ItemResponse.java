package juegaYa.Pedidos.api.dto;

import java.time.LocalDate;

/** Un juego dentro de la respuesta del pedido. */
public record ItemResponse(String juegoId, LocalDate fechaEvento, int horas, int precioHora, int subtotal, String estado) { }
