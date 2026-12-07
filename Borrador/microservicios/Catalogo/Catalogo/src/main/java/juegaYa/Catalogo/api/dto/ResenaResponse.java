package juegaYa.Catalogo.api.dto;

import java.time.LocalDate;

/** Una reseña tal como la ve el cliente. */
public record ResenaResponse(Integer id, String juegoId, int usuarioId, String autor, int estrellas, String comentario, LocalDate fecha) { }
