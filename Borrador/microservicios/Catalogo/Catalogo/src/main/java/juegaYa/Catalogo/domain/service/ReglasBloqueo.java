package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.exception.ConflictoException;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;

import java.time.LocalDate;
import java.util.List;

/** Reglas de disponibilidad: cuándo un juego está libre y qué bloqueos se pueden crear o quitar. */
public final class ReglasBloqueo {

    /** Un juego se puede arrendar un día si está activo y no tiene ningún bloqueo (reserva, mantención o manual) ese día. */
    public boolean estaDisponible(Juego juego, List<BloqueoFecha> bloqueos, LocalDate fecha) {
        if (!juego.isActivo() || fecha == null) return false;
        return bloqueos.stream().noneMatch(b -> fecha.equals(b.getFecha()));
    }

    /** Un juego no se puede bloquear ni reservar dos veces el mismo día. @throws ConflictoException (HTTP 409) */
    public void exigirLibre(List<BloqueoFecha> bloqueosDelDia, LocalDate fecha) {
        if (!bloqueosDelDia.isEmpty()) {
            throw new ConflictoException("El juego ya está ocupado el " + fecha);
        }
    }

    /** Con reservaId el bloqueo lo originó un pedido (RESERVA); sin él lo hizo el administrador a mano (MANUAL). */
    public MotivoBloqueo motivoPara(Integer reservaId) {
        return (reservaId != null) ? MotivoBloqueo.RESERVA : MotivoBloqueo.MANUAL;
    }

    /**
     * De los bloqueos de un día, los que el administrador puede quitar a mano (todos menos los de reserva, que se
     * liberan por el pedido). @throws RecursoNoEncontradoException (HTTP 404) si no hay ninguno
     */
    public List<BloqueoFecha> quitablesAMano(List<BloqueoFecha> bloqueosDelDia, String juegoId, LocalDate fecha) {
        List<BloqueoFecha> manuales = bloqueosDelDia.stream().filter(b -> b.getMotivo() != MotivoBloqueo.RESERVA).toList();
        if (manuales.isEmpty()) {
            throw new RecursoNoEncontradoException("No hay un bloqueo manual de " + juegoId + " el " + fecha);
        }
        return manuales;
    }
}
