package juegaYa.Catalogo.infrastructure.persistence;

import juegaYa.Catalogo.application.port.BloqueoRepositorio;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/** Adaptador del puerto BloqueoRepositorio con Spring Data JPA. */
@Repository
class BloqueoRepositorioJpa implements BloqueoRepositorio {

    private final BloqueoFechaJpa jpa;

    BloqueoRepositorioJpa(BloqueoFechaJpa jpa) {
        this.jpa = jpa;
    }

    @Override public BloqueoFecha guardar(BloqueoFecha bloqueo) { return jpa.save(bloqueo); }
    @Override public List<BloqueoFecha> listarDeJuego(String juegoId) { return jpa.findByJuegoId(juegoId); }
    @Override public List<BloqueoFecha> listarDeJuegoYFecha(String juegoId, LocalDate fecha) { return jpa.findByJuegoIdAndFecha(juegoId, fecha); }
    @Override public List<BloqueoFecha> listarDeReserva(Integer reservaId) { return jpa.findByReservaId(reservaId); }
    @Override public void eliminar(List<BloqueoFecha> bloqueos) { jpa.deleteAll(bloqueos); }
}
