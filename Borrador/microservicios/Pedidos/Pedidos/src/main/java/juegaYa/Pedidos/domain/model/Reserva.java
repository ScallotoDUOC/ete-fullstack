package juegaYa.Pedidos.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Un juego reservado dentro de un pedido (tabla item_pedido).
 * Modelo "anémico" a propósito: solo guarda datos. Las reglas (subtotal, transiciones de estado)
 * viven en {@code domain.service} para poder probarlas sin base de datos y reutilizarlas sin tocar la persistencia.
 */
@Entity
@Table(name = "item_pedido")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "juego_id", nullable = false, length = 60)
    private String juegoId;

    @Column(name = "fecha_evento")
    private LocalDate fechaEvento;

    @Column(nullable = false)
    private int horas;

    @Column(name = "precio_hora", nullable = false)
    private int precioHora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoReserva estado = EstadoReserva.PENDIENTE;

    protected Reserva() {
        // requerido por JPA
    }

    public Reserva(String juegoId, LocalDate fechaEvento, int horas, int precioHora) {
        this.juegoId = juegoId;
        this.fechaEvento = fechaEvento;
        this.horas = horas;
        this.precioHora = precioHora;
    }

    public Long getId() { return id; }
    public String getJuegoId() { return juegoId; }
    public void setJuegoId(String juegoId) { this.juegoId = juegoId; }
    public LocalDate getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDate fechaEvento) { this.fechaEvento = fechaEvento; }
    public int getHoras() { return horas; }
    public void setHoras(int horas) { this.horas = horas; }
    public int getPrecioHora() { return precioHora; }
    public void setPrecioHora(int precioHora) { this.precioHora = precioHora; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
}
