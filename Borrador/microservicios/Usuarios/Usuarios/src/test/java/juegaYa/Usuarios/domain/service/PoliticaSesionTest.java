package juegaYa.Usuarios.domain.service;

import juegaYa.Usuarios.domain.model.Sesion;
import org.junit.jupiter.api.Test;

import static juegaYa.Usuarios.support.Fakes.AHORA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoliticaSesionTest {

    private final PoliticaSesion politica = new PoliticaSesion(() -> "tok-1");

    @Test
    void abreSesionDeOchoHoras() {
        Sesion s = politica.abrir(7, AHORA);
        assertEquals("tok-1", s.getToken());
        assertEquals(7, s.getUsuarioId());
        assertEquals(AHORA, s.getCreadaEn());
        assertEquals(AHORA.plusHours(8), s.getExpiraEn());
    }

    @Test
    void vigenciaTerminaExactamenteAlExpirar() {
        Sesion s = politica.abrir(1, AHORA);
        assertTrue(politica.estaVigente(s, AHORA.plusHours(8).minusSeconds(1)));
        assertFalse(politica.estaVigente(s, AHORA.plusHours(8)));
        assertFalse(politica.estaVigente(s, AHORA.plusDays(1)));
    }
}
