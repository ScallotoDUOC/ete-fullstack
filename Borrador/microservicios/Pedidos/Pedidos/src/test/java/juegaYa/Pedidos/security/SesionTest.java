package juegaYa.Pedidos.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SesionTest {

    @Test
    void clienteSoloVeLoSuyo() {
        Sesion s = new Sesion("5", "CLIENTE");
        assertTrue(s.puedeVer(5));
        assertFalse(s.puedeVer(6));
        assertFalse(s.esAdmin());
    }

    @Test
    void adminVeTodo() {
        Sesion s = new Sesion("1", "ADMINISTRADOR");
        assertTrue(s.esAdmin());
        assertTrue(s.puedeVer(999));
    }
}
