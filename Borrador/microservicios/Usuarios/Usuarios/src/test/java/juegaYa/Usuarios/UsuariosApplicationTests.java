package juegaYa.Usuarios;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Antes arrancaba el contexto completo contra MySQL, por lo que fallaba si XAMPP estaba apagado.
 * Esa comprobación vive ahora en UsuarioIntegracionTest (mismo contexto sobre H2 en memoria).
 */
class UsuariosApplicationTests {

    @Test
    void laClasePrincipalEstaEnElPaqueteRaiz() {
        // Spring escanea desde el paquete de la clase principal: debe ser el padre de api, application, domain, etc.
        assertEquals("juegaYa.Usuarios", UsuariosApplication.class.getPackageName());
    }
}
