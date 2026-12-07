package juegaYa.Catalogo.api;

import juegaYa.Catalogo.api.dto.JuegoRequest;
import juegaYa.Catalogo.api.dto.JuegoResponse;
import juegaYa.Catalogo.api.dto.ResenaRequest;
import juegaYa.Catalogo.application.JuegoDetalle;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.MotivoBloqueo;
import juegaYa.Catalogo.domain.model.Resena;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogoMapperTest {

    private static final LocalDate DIA = LocalDate.of(2030, 3, 10);

    @Test
    void juegoConResenasYBloqueos() {
        Juego j = new Juego("hockey", "Hockey", Categoria.INTERIOR, 70000, "d", "http://i", "2", true);
        Resena r = new Resena("hockey", 3, "Ana", 5, "bien", DIA);
        r.setId(10);
        BloqueoFecha b = new BloqueoFecha("hockey", DIA, MotivoBloqueo.RESERVA, 44);
        b.setId(20);
        JuegoResponse resp = CatalogoMapper.aRespuesta(new JuegoDetalle(j, List.of(r), List.of(b)));
        assertEquals("hockey", resp.id());
        assertEquals(Categoria.INTERIOR, resp.categoria());
        assertEquals(70000, resp.precioJornada());
        assertEquals("http://i", resp.imagenUrl());
        assertTrue(resp.activo());
        assertEquals(10, resp.resenas().get(0).id());
        assertEquals(3, resp.resenas().get(0).usuarioId());
        assertEquals(44, resp.bloqueos().get(0).reservaId());
        assertEquals(MotivoBloqueo.RESERVA, resp.bloqueos().get(0).motivo());
    }

    @Test
    void juegoSueltoNoTraeListas() {
        JuegoResponse resp = CatalogoMapper.aRespuesta(new Juego("x", "X", Categoria.EXTERIOR, 1, null, null, null, false));
        assertTrue(resp.resenas().isEmpty());
        assertTrue(resp.bloqueos().isEmpty());
        assertNull(resp.descripcion());
    }

    @Test
    void comandos() {
        var datos = CatalogoMapper.aComando(new JuegoRequest("N", Categoria.ACUATICO, 9, "d", "u", "c", true));
        assertEquals("N", datos.nombre());
        assertEquals(9, datos.precioJornada());
        assertTrue(datos.activo());
        var resena = CatalogoMapper.aComando(new ResenaRequest(999, "Ana", 4, "ok", DIA), 7);
        assertEquals(7, resena.usuarioId());
        assertEquals(DIA, resena.fecha());
    }
}
