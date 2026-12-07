package juegaYa.Pedidos.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Candado de una reserva: "este juego, este día, es del pedido X".
 * La restricción UNIQUE(juego_id, fecha) la hace respetar la propia base de datos, así que dos clientes que reservan
 * lo mismo al mismo tiempo no pueden ganar los dos (el segundo recibe 409).
 * Mientras el pedido es borrador el candado vence (expira); al confirmar el pedido pasa a ser permanente (expira = null)
 * y se libera solo si el pedido se cancela.
 */
@Entity
@Table(name = "reserva_slot", uniqueConstraints = @UniqueConstraint(name = "uk_slot_juego_fecha", columnNames = {"juego_id", "fecha"}))
public class SlotReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "juego_id", nullable = false, length = 60)
    private String juegoId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "pedido_id", nullable = false)
    private int pedidoId;

    /** null = candado permanente (pedido confirmado). */
    private LocalDateTime expira;

    protected SlotReserva() {
        // requerido por JPA
    }

    public SlotReserva(String juegoId, LocalDate fecha, int pedidoId, LocalDateTime expira) {
        this.juegoId = juegoId;
        this.fecha = fecha;
        this.pedidoId = pedidoId;
        this.expira = expira;
    }

    public Long getId() { return id; }
    public String getJuegoId() { return juegoId; }
    public LocalDate getFecha() { return fecha; }
    public int getPedidoId() { return pedidoId; }
    public LocalDateTime getExpira() { return expira; }
    public void setExpira(LocalDateTime expira) { this.expira = expira; }
}
