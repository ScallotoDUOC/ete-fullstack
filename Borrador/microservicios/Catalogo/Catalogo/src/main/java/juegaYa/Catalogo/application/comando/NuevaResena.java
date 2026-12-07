package juegaYa.Catalogo.application.comando;

import java.time.LocalDate;

/** Datos de una reseña nueva. {@code usuarioId} sale de la sesión; {@code fecha} es opcional (null = hoy). */
public record NuevaResena(int usuarioId, String autor, int estrellas, String comentario, LocalDate fecha) { }
