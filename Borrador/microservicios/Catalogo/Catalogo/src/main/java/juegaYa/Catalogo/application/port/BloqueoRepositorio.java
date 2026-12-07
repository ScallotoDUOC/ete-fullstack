package juegaYa.Catalogo.application.port;

import juegaYa.Catalogo.domain.model.BloqueoFecha;

import java.time.LocalDate;
import java.util.List;

/** Puerto de salida: los bloqueos de fecha de los juegos. */
public interface BloqueoRepositorio {
    BloqueoFecha guardar(BloqueoFecha bloqueo);
    List<BloqueoFecha> listarDeJuego(String juegoId);
    List<BloqueoFecha> listarDeJuegoYFecha(String juegoId, LocalDate fecha);
    List<BloqueoFecha> listarDeReserva(Integer reservaId);
    void eliminar(List<BloqueoFecha> bloqueos);
}
