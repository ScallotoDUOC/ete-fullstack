package juegaYa.Catalogo.domain.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Un juego bloqueado (no arrendable) en una fecha (tabla bloqueo_fecha). Lo crea el flujo de pedidos al confirmar una
 * reserva (motivo RESERVA, con reservaId) o el administrador a mano (MANUAL/MANTENCION). Solo datos.
 */
@Entity
@Table(name = "bloqueo_fecha")
public class BloqueoFecha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank
    private String juegoId;

    @NotNull
    private LocalDate fecha;

    @NotNull
    @Enumerated(EnumType.STRING)
    private MotivoBloqueo motivo;

    /** Id del pedido que originó el bloqueo; null en los bloqueos manuales. */
    private Integer reservaId;

    protected BloqueoFecha() {
        // requerido por JPA
    }

    public BloqueoFecha(String juegoId, LocalDate fecha, MotivoBloqueo motivo, Integer reservaId) {
        this.juegoId = juegoId;
        this.fecha = fecha;
        this.motivo = motivo;
        this.reservaId = reservaId;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getJuegoId() { return juegoId; }
    public void setJuegoId(String juegoId) { this.juegoId = juegoId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public MotivoBloqueo getMotivo() { return motivo; }
    public void setMotivo(MotivoBloqueo motivo) { this.motivo = motivo; }
    public Integer getReservaId() { return reservaId; }
    public void setReservaId(Integer reservaId) { this.reservaId = reservaId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BloqueoFecha that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "BloqueoFecha{id=" + id + ", juegoId='" + juegoId + "', fecha=" + fecha
                + ", motivo=" + motivo + ", reservaId=" + reservaId + "}";
    }
}
