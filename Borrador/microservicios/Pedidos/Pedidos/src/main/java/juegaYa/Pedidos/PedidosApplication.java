package juegaYa.Pedidos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio Pedidos (puerto 8081). Capas (la dependencia va siempre hacia adentro):
 * <pre>
 * api  ->  application  ->  domain  &lt;-  infrastructure
 *                ^ puertos (interfaces) implementados por infrastructure
 * security: JWT de sesión, token de cobro y Sesion; la usan api, application e infrastructure.
 * </pre>
 * Debe estar en el paquete raíz para que Spring escanee todos los subpaquetes.
 */
@SpringBootApplication
public class PedidosApplication {

    public static void main(String[] args) {
        SpringApplication.run(PedidosApplication.class, args);
    }
}
