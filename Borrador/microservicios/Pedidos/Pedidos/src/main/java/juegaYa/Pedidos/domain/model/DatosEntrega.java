package juegaYa.Pedidos.domain.model;

import jakarta.persistence.Embeddable;

/** Datos de entrega. Se guardan como columnas dentro de la tabla pedido (ver los AttributeOverride de Pedido). */
@Embeddable
public class DatosEntrega {

    private String nombre;
    private String telefono;
    private String direccion;
    private String indicaciones;

    protected DatosEntrega() {
        // requerido por JPA
    }

    public DatosEntrega(String nombre, String telefono, String direccion, String indicaciones) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.direccion = direccion;
        this.indicaciones = indicaciones;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
}
