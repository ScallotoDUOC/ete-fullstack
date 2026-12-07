package juegaYa.Pagos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio Pagos (puerto 8082). Capas: api -> application -> domain <- infrastructure
 * (las interfaces de application.port las implementa infrastructure); security es transversal.
 * Debe estar en el paquete raíz para que Spring escanee todos los subpaquetes.
 */
@SpringBootApplication
public class PagosApplication {

    public static void main(String[] args) {
        SpringApplication.run(PagosApplication.class, args);
    }
}
