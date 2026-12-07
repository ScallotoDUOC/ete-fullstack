package juegaYa.Pedidos.domain.model;

import jakarta.persistence.Embeddable;

/**
 * Descuento aplicado a un pedido. Se guarda en las columnas desc_* de pedido.
 * Solo datos: el cálculo del monto a descontar está en CalculadoraPedido.
 */
@Embeddable
public class Descuento {

    public static final String PORCENTAJE = "PORCENTAJE";
    public static final String MONTO = "MONTO";

    private String codigo;
    private String tipo;
    private Float valor;
    private Boolean vigente;

    protected Descuento() {
        // requerido por JPA
    }

    public Descuento(String codigo, String tipo, float valor, boolean vigente) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.valor = valor;
        this.vigente = vigente;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Float getValor() { return valor; }
    public void setValor(Float valor) { this.valor = valor; }
    public Boolean getVigente() { return vigente; }
    public void setVigente(Boolean vigente) { this.vigente = vigente; }
}
