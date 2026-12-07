package juegaYa.Catalogo.domain.service;

import juegaYa.Catalogo.domain.exception.ConflictoException;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static juegaYa.Catalogo.support.Fakes.juego;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReglasBloqueoTest {

    private static final LocalDate DIA = LocalDate.of(2030, 3, 10);
    private final ReglasBloqueo reglas = new ReglasBloqueo();
    private final Juego activo = juego("j", "J", Categoria.INFLABLE, 1000, true);

    private static BloqueoFecha bloqueo(LocalDate f, MotivoBloqueo m, Integer reserva) {
        return new BloqueoFecha("j", f, m, reserva);
    }

    @Test
    void disponibilidad() {
        assertTrue(reglas.estaDisponible(activo, List.of(), DIA));
        assertTrue(reglas.estaDisponible(activo, List.of(bloqueo(DIA.plusDays(1), MotivoBloqueo.MANUAL, null)), DIA));
        assertFalse(reglas.estaDisponible(activo, List.of(bloqueo(DIA, MotivoBloqueo.MANTENCION, null)), DIA));
        assertFalse(reglas.estaDisponible(juego("j", "J", Categoria.INFLABLE, 1000, false), List.of(), DIA));
        assertFalse(reglas.estaDisponible(activo, List.of(), null));
    }

    @Test
    void exigirLibre() {
        reglas.exigirLibre(List.of(), DIA);
        assertThrows(ConflictoException.class, () -> reglas.exigirLibre(List.of(bloqueo(DIA, MotivoBloqueo.RESERVA, 3)), DIA));
    }

    @Test
    void motivo() {
        assertEquals(MotivoBloqueo.RESERVA, reglas.motivoPara(7));
        assertEquals(MotivoBloqueo.MANUAL, reglas.motivoPara(null));
    }

    @Test
    void quitablesAMano() {
        BloqueoFecha manual = bloqueo(DIA, MotivoBloqueo.MANUAL, null);
        BloqueoFecha mant = bloqueo(DIA, MotivoBloqueo.MANTENCION, null);
        BloqueoFecha reserva = bloqueo(DIA, MotivoBloqueo.RESERVA, 2);
        assertEquals(List.of(manual, mant), reglas.quitablesAMano(List.of(manual, reserva, mant), "j", DIA));
        assertThrows(RecursoNoEncontradoException.class, () -> reglas.quitablesAMano(List.of(reserva), "j", DIA));
        assertThrows(RecursoNoEncontradoException.class, () -> reglas.quitablesAMano(List.of(), "j", DIA));
    }
}
