package juegaYa.Catalogo.domain.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.Objects;

/**
 * Un juego/inflable que se puede arrendar (tabla juego). Modelo "anémico": solo datos.
 * Las reseñas y los bloqueos viven en sus propias tablas y se enlazan por {@code juegoId} (no por relación JPA); quien
 * los junta con el juego es la capa de aplicación (JuegoDetalle). El id es un "slug" del nombre (ver GeneradorIdJuego).
 * Las anotaciones de validación son la última barrera de integridad al persistir.
 */
@Entity
@Table(name = "juego")
public class Juego {

    @Id
    private String id;

    @NotBlank
    private String nombre;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Categoria categoria;

    @Positive
    private int precioJornada;

    private String descripcion;

    private String imagenUrl;

    private String capacidad;

    /** Un juego inactivo no aparece en el catálogo público (solo el administrador lo ve, para poder reactivarlo). */
    private boolean activo = true;

    protected Juego() {
        // requerido por JPA
    }

    public Juego(String id, String nombre, Categoria categoria, int precioJornada,
                 String descripcion, String imagenUrl, String capacidad, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precioJornada = precioJornada;
        this.descripcion = descripcion;
        this.imagenUrl = imagenUrl;
        this.capacidad = capacidad;
        this.activo = activo;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public int getPrecioJornada() { return precioJornada; }
    public void setPrecioJornada(int precioJornada) { this.precioJornada = precioJornada; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }
    public String getCapacidad() { return capacidad; }
    public void setCapacidad(String capacidad) { this.capacidad = capacidad; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Juego juego)) return false;
        return Objects.equals(id, juego.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Juego{id='" + id + "', nombre='" + nombre + "', categoria=" + categoria
                + ", precioJornada=" + precioJornada + ", activo=" + activo + "}";
    }
}
