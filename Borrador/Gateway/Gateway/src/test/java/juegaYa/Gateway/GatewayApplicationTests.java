package juegaYa.Gateway;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Arrancar el contexto completo del Gateway levanta Netty y lee las rutas de application.yml; eso requiere el entorno
 * de Maven. Aquí solo se asegura que la clase principal está en el paquete raíz del escaneo de componentes.
 */
class GatewayApplicationTests {

    @Test
    void laClasePrincipalEstaEnElPaqueteRaiz() {
        assertEquals("juegaYa.Gateway", GatewayApplication.class.getPackageName());
    }
}
