package juegaYa.Catalogo.application.comando;

import juegaYa.Catalogo.domain.model.Categoria;

/** Datos con los que se crea o edita un juego (el id no va: se genera al crear y viene en la URL al editar). */
public record DatosJuego(String nombre, Categoria categoria, int precioJornada, String descripcion,
                         String imagenUrl, String capacidad, boolean activo) { }
