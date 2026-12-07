package juegaYa.Catalogo.infrastructure.config;

import juegaYa.Catalogo.domain.service.FiltroJuegos;
import juegaYa.Catalogo.domain.service.GeneradorIdJuego;
import juegaYa.Catalogo.domain.service.ReglasBloqueo;
import juegaYa.Catalogo.domain.service.ReglasResena;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Cableado de dependencias. Las clases del dominio son Java puro (sin anotaciones de Spring) y se registran aquí.
 */
@Configuration
public class BeansConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public FiltroJuegos filtroJuegos() {
        return new FiltroJuegos();
    }

    @Bean
    public GeneradorIdJuego generadorIdJuego() {
        return new GeneradorIdJuego();
    }

    @Bean
    public ReglasResena reglasResena() {
        return new ReglasResena();
    }

    @Bean
    public ReglasBloqueo reglasBloqueo() {
        return new ReglasBloqueo();
    }
}
