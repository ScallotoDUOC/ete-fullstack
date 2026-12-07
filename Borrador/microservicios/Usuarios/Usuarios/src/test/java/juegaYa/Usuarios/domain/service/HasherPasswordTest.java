package juegaYa.Usuarios.domain.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HasherPasswordTest {

    private final HasherPassword hasher = new HasherPassword(1_000);

    @Test
    void verificaLaClaveCorrecta() {
        String hash = hasher.hashear("secreta1");
        assertTrue(hasher.verificar("secreta1", hash));
        assertFalse(hasher.verificar("secreta2", hash));
    }

    @Test
    @DisplayName("el hash no contiene la clave y usa sal distinta cada vez")
    void salAleatoria() {
        String a = hasher.hashear("secreta1");
        String b = hasher.hashear("secreta1");
        assertNotEquals(a, b);
        assertFalse(a.contains("secreta1"));
        assertEquals(3, a.split(":").length);
        assertTrue(hasher.verificar("secreta1", b));
    }

    @Test
    @DisplayName("un hash guardado con otras iteraciones sigue verificando (las iteraciones viajan en el hash)")
    void iteracionesEnElHash() {
        String hash = new HasherPassword(2_000).hashear("clave-larga");
        assertTrue(hasher.verificar("clave-larga", hash));
    }

    @Test
    void hashCorruptoOVacioNoVerifica() {
        assertFalse(hasher.verificar("x", "no-es-un-hash"));
        assertFalse(hasher.verificar("x", null));
        assertFalse(hasher.verificar(null, hasher.hashear("x")));
    }
}
