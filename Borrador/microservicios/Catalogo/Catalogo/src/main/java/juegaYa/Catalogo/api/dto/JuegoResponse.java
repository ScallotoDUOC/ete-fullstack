package juegaYa.Catalogo.api.dto;

import juegaYa.Catalogo.domain.model.Categoria;

import java.util.List;

/**
 * Un juego con sus reseñas y bloqueos (la misma forma JSON que siempre devolvió la API; Pedidos lee de aquí
 * {@code precioJornada} y {@code activo}). {@code resenas} y {@code bloqueos} van vacías cuando la consulta no las trae.
 */
public record JuegoResponse(String id, String nombre, Categoria categoria, int precioJornada, String descripcion,
                            String imagenUrl, String capacidad, boolean activo,
                            List<ResenaResponse> resenas, List<BloqueoResponse> bloqueos) { }
