package juegaYa.Pagos;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Antes arrancaba el contexto completo contra MySQL, por lo que fallaba si XAMPP estaba apagado.
 * Ahora esa comprobación vive en PagoIntegracionTest (mismo contexto, pero sobre H2 en memoria).
 */
class PagosApplicationTests {

    @Test
    void laClasePrincipalEstaEnElPaqueteRaiz() {
        // Spring escanea desde el paquete de la clase principal: debe ser el padre de api, application, domain, etc.
        assertEquals("juegaYa.Pagos", PagosApplication.class.getPackageName());
    }
}
