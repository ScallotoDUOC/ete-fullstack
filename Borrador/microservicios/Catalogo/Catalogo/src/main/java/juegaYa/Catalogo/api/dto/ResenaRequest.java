package juegaYa.Catalogo.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Lo que manda el cliente al dejar una reseña (POST /api/catalogo/{id}/resenas). El juego viene en la URL.
 * {@code usuarioId} se acepta por compatibilidad con el frontend pero se IGNORA: el autor real es el dueño del token,
 * así nadie firma una reseña como otro usuario. {@code fecha} es opcional (por defecto, hoy).
 */
public record ResenaRequest(
        int usuarioId,
        @NotBlank @Size(max = 255) String autor,
        @Min(1) @Max(5) int estrellas,
        @Size(max = 255) String comentario,
        LocalDate fecha
) { }
