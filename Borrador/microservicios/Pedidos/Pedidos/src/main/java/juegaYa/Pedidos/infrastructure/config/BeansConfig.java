package juegaYa.Pedidos.infrastructure.config;

import juegaYa.Pedidos.application.PoliticaAcceso;
import juegaYa.Pedidos.application.port.EmisorTokenCobro;
import juegaYa.Pedidos.domain.service.CalculadoraPedido;
import juegaYa.Pedidos.domain.service.CicloVidaPedido;
import juegaYa.Pedidos.domain.service.ValidadorItem;
import juegaYa.Pedidos.security.TokenCobro;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/**
 * Cableado de dependencias. Las clases del dominio no usan anotaciones de Spring (son Java puro); aquí se registran
 * como beans. Es el único lugar que conoce a la vez el dominio, la aplicación y la infraestructura.
 */
@Configuration
public class BeansConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public CalculadoraPedido calculadoraPedido() {
        return new CalculadoraPedido();
    }

    /** El código visible del pedido: "PED-" + 8 caracteres hexadecimales en mayúscula. */
    @Bean
    public CicloVidaPedido cicloVidaPedido(CalculadoraPedido calculadora) {
        return new CicloVidaPedido(calculadora, () -> "PED-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }

    @Bean
    public ValidadorItem validadorItem() {
        return new ValidadorItem();
    }

    @Bean
    public PoliticaAcceso politicaAcceso() {
        return new PoliticaAcceso();
    }

    /** cobro.secret debe ser el MISMO en Pedidos y Pagos, y distinto de jwt.secret. */
    @Bean
    public TokenCobro tokenCobro(@Value("${cobro.secret}") String secreto) {
        return new TokenCobro(secreto);
    }

    /** Adaptador del puerto EmisorTokenCobro: firma con TokenCobro. */
    @Bean
    public EmisorTokenCobro emisorTokenCobro(TokenCobro tokenCobro) {
        return tokenCobro::generar;
    }
}
