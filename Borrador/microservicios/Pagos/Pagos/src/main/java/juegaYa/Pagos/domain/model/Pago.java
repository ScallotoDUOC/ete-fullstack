package juegaYa.Pagos.domain.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Pago guardado en MySQL (tabla pago; el comprobante va en comprobante_transferencia).
 * Modelo "anémico": solo datos. Las transiciones de estado están en CicloVidaPago.
 *
 * <p>{@code cobroJti} guarda el identificador del token de cobro con el que se inició el pago. Es UNIQUE: un token de
 * cobro solo puede iniciar UN pago (anti-repetición). Es null en los pagos creados antes de existir esta columna.
 */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "pedido_id", nullable = false)
    private int pedidoId;

    @Column(name = "usuario_id", nullable = false)
    private int usuarioId;

    @Column(name = "monto_total", nullable = false)
    private int montoTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private MetodoPago metodo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoPago estado = EstadoPago.PENDIENTE;

    @Column(name = "referencia_externa", length = 80)
    private String referenciaExterna;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "cobro_jti", length = 64, unique = true)
    private String cobroJti;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "comprobante_id")
    private ComprobanteTransferencia comprobante;

    protected Pago() {
        // requerido por JPA
    }

    public Pago(int pedidoId, int usuarioId, int montoTotal, MetodoPago metodo, LocalDateTime fecha) {
        this.pedidoId = pedidoId;
        this.usuarioId = usuarioId;
        this.montoTotal = montoTotal;
        this.metodo = metodo;
        this.fecha = fecha;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getPedidoId() { return pedidoId; }
    public void setPedidoId(int pedidoId) { this.pedidoId = pedidoId; }
    public int getUsuarioId() { return usuarioId; }
    public void setUsuarioId(int usuarioId) { this.usuarioId = usuarioId; }
    public int getMontoTotal() { return montoTotal; }
    public void setMontoTotal(int montoTotal) { this.montoTotal = montoTotal; }
    public MetodoPago getMetodo() { return metodo; }
    public void setMetodo(MetodoPago metodo) { this.metodo = metodo; }
    public EstadoPago getEstado() { return estado; }
    public void setEstado(EstadoPago estado) { this.estado = estado; }
    public String getReferenciaExterna() { return referenciaExterna; }
    public void setReferenciaExterna(String referenciaExterna) { this.referenciaExterna = referenciaExterna; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getCobroJti() { return cobroJti; }
    public void setCobroJti(String cobroJti) { this.cobroJti = cobroJti; }
    public ComprobanteTransferencia getComprobante() { return comprobante; }
    public void setComprobante(ComprobanteTransferencia comprobante) { this.comprobante = comprobante; }
}
