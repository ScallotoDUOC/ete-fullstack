package juegaYa.Pagos.infrastructure.config;

import juegaYa.Pagos.application.PoliticaAcceso;
import juegaYa.Pagos.application.port.VerificadorTokenCobro;
import juegaYa.Pagos.domain.service.CicloVidaPago;
import juegaYa.Pagos.infrastructure.security.VerificadorTokenCobroJwt;
import juegaYa.Pagos.security.TokenCobro;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/**
 * Cableado de dependencias. El dominio no usa anotaciones de Spring (es Java puro); aquí se registra como beans.
 */
@Configuration
public class BeansConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    /** Referencia que se asigna a un pago aprobado sin número de operación: "REF-" + 8 hexadecimales en mayúscula. */
    @Bean
    public CicloVidaPago cicloVidaPago() {
        return new CicloVidaPago(() -> "REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    }

    @Bean
    public PoliticaAcceso politicaAcceso() {
        return new PoliticaAcceso();
    }

    /** cobro.secret debe ser el MISMO que usa Pedidos para firmar el token de cobro. */
    @Bean
    public TokenCobro tokenCobro(@Value("${cobro.secret}") String secreto) {
        return new TokenCobro(secreto);
    }

    @Bean
    public VerificadorTokenCobro verificadorTokenCobro(TokenCobro tokenCobro) {
        return new VerificadorTokenCobroJwt(tokenCobro);
    }
}
