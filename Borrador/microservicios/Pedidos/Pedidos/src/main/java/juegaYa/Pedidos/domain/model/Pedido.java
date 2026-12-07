package juegaYa.Pedidos.domain.model;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

/**
 * Pedido guardado en MySQL (tabla pedido; sus juegos van en item_pedido).
 * Modelo "anémico": solo datos. Los totales, las transiciones de estado y la generación del código las hacen
 * CalculadoraPedido y CicloVidaPedido (domain.service); este objeto no decide nada.
 * La comuna y el descuento son @Embedded: se guardan como columnas simples (comuna_*, desc_*) en esta misma tabla.
 */
@Entity
@Table(name = "pedido")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(unique = true, length = 20)
    private String codigo;

    @Column(name = "usuario_id", nullable = false)
    private int usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoPedido estado = EstadoPedido.BORRADOR;

    private int subtotal;
    private int transporte;
    private int descuento;
    private int total;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    // nullable = false: Hibernate guarda pedido_id en el mismo INSERT del item (y no en un UPDATE posterior)
    @JoinColumn(name = "pedido_id", nullable = false)
    private List<Reserva> items = new ArrayList<>();

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "nombre", column = @Column(name = "nombre_entrega", length = 120)),
            @AttributeOverride(name = "telefono", column = @Column(name = "telefono_entrega", length = 30)),
            @AttributeOverride(name = "direccion", column = @Column(name = "direccion_entrega", length = 200)),
            @AttributeOverride(name = "indicaciones", column = @Column(name = "indicaciones", length = 500))
    })
    private DatosEntrega entrega;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "nombre", column = @Column(name = "comuna_nombre", length = 60)),
            @AttributeOverride(name = "tarifaTransporte", column = @Column(name = "comuna_tarifa"))
    })
    private Comuna comuna;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "codigo", column = @Column(name = "desc_codigo", length = 40)),
            @AttributeOverride(name = "tipo", column = @Column(name = "desc_tipo", length = 12)),
            @AttributeOverride(name = "valor", column = @Column(name = "desc_valor")),
            @AttributeOverride(name = "vigente", column = @Column(name = "desc_vigente"))
    })
    private Descuento descuentoAplicado;

    protected Pedido() {
        // requerido por JPA
    }

    public Pedido(int usuarioId) {
        this.usuarioId = usuarioId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public int getUsuarioId() { return usuarioId; }
    public void setUsuarioId(int usuarioId) { this.usuarioId = usuarioId; }
    public EstadoPedido getEstado() { return estado; }
    public void setEstado(EstadoPedido estado) { this.estado = estado; }
    public int getSubtotal() { return subtotal; }
    public void setSubtotal(int subtotal) { this.subtotal = subtotal; }
    public int getTransporte() { return transporte; }
    public void setTransporte(int transporte) { this.transporte = transporte; }
    public int getDescuento() { return descuento; }
    public void setDescuento(int descuento) { this.descuento = descuento; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }

    /** Lista viva: JPA hace el seguimiento de ella, por eso nunca se reemplaza la referencia (solo su contenido). */
    public List<Reserva> getItems() { return items; }

    public DatosEntrega getEntrega() { return entrega; }
    public void setEntrega(DatosEntrega entrega) { this.entrega = entrega; }
    public Comuna getComuna() { return comuna; }
    public void setComuna(Comuna comuna) { this.comuna = comuna; }
    public Descuento getDescuentoAplicado() { return descuentoAplicado; }
    public void setDescuentoAplicado(Descuento descuentoAplicado) { this.descuentoAplicado = descuentoAplicado; }
}
