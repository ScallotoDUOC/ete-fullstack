package juegaYa.Catalogo.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import juegaYa.Catalogo.domain.model.Categoria;

/**
 * Lo que llega del cliente al crear o editar un juego (POST/PUT /api/catalogo). Es una clase aparte de la entidad para
 * no recibir una entidad JPA desde afuera; el id se genera al crear y viene en la URL al editar.
 * Los {@code @Size(max = 255)} coinciden con el largo de las columnas: un texto más largo da 400 en vez de un 500 de la base.
 */
public record JuegoRequest(
        @NotBlank @Size(max = 255) String nombre,
        @NotNull Categoria categoria,
        @Positive int precioJornada,
        @Size(max = 255) String descripcion,
        @Size(max = 255) String imagenUrl,
        @Size(max = 255) String capacidad,
        boolean activo
) { }
