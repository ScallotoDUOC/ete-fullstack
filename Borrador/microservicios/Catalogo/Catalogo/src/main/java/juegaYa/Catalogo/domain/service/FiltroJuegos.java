package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.RangoPrecio;

import java.util.List;
import java.util.Locale;

/**
 * Filtros del catálogo. Todos son opcionales y se combinan (null/vacío = no se aplica ese filtro). Se filtra en memoria
 * porque la combinatoria es amplia y el catálogo es chico; si crece mucho convendría pasar a una Specification de JPA.
 */
public final class FiltroJuegos {

    /**
     * @param incluirInactivos false (lo normal) deja fuera los juegos ocultos; true es solo para el administrador
     * @param texto            se busca dentro del nombre, sin distinguir mayúsculas
     */
    public List<Juego> filtrar(List<Juego> juegos, boolean incluirInactivos, Categoria categoria, String texto, RangoPrecio rango) {
        String buscado = (texto == null) ? "" : texto.trim().toLowerCase(Locale.ROOT);
        return juegos.stream()
                .filter(j -> incluirInactivos || j.isActivo())
                .filter(j -> categoria == null || categoria.equals(j.getCategoria()))
                .filter(j -> buscado.isEmpty() || j.getNombre().toLowerCase(Locale.ROOT).contains(buscado))
                .filter(j -> rango == null || rango.contiene(j.getPrecioJornada()))
                .toList();
    }
}
