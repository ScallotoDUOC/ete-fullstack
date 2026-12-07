package juegaYa.Pedidos;

import org.junit.jupiter.api.Test;

/**
 * Antes arrancaba el contexto completo contra MySQL, por lo que fallaba si XAMPP estaba apagado.
 * Ahora esa comprobación vive en PedidoIntegracionTest (mismo contexto, pero sobre H2 en memoria).
 * Esta clase solo asegura que la clase principal existe y es la raíz del escaneo de paquetes.
 */
class PedidosApplicationTests {

    @Test
    void laClasePrincipalEstaEnElPaqueteRaiz() {
        // Spring escanea desde el paquete de la clase principal: debe ser el padre de api, application, domain, etc.
        org.junit.jupiter.api.Assertions.assertEquals("juegaYa.Pedidos", PedidosApplication.class.getPackageName());
    }
}
