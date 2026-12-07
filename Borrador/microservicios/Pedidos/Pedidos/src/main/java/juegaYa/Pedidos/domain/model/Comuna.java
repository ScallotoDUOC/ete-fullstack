package juegaYa.Pedidos.domain.model;

import jakarta.persistence.Embeddable;

/**
 * Comuna de entrega y su tarifa de transporte. Se guarda en las columnas comuna_nombre y comuna_tarifa de pedido.
 * La tarifa es Integer (no int) para que la columna admita NULL cuando el pedido no tiene comuna.
 */
@Embeddable
public class Comuna {

    private String nombre;
    private Integer tarifaTransporte;

    protected Comuna() {
        // requerido por JPA
    }

    public Comuna(String nombre, int tarifaTransporte) {
        this.nombre = nombre;
        this.tarifaTransporte = tarifaTransporte;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Integer getTarifaTransporte() { return tarifaTransporte; }
    public void setTarifaTransporte(Integer tarifaTransporte) { this.tarifaTransporte = tarifaTransporte; }
}
