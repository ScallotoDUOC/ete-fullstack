package juegaYa.Usuarios.infrastructure.config;

import juegaYa.Usuarios.domain.service.HasherPassword;
import juegaYa.Usuarios.domain.service.NormalizadorRut;
import juegaYa.Usuarios.domain.service.PoliticaSesion;
import juegaYa.Usuarios.domain.service.ReglasUsuario;
import juegaYa.Usuarios.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/**
 * Cableado de dependencias. Las clases del dominio son Java puro (sin anotaciones de Spring) y se registran aquí.
 * Es el único lugar que conoce a la vez dominio, aplicación y configuración.
 */
@Configuration
public class BeansConfig {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }

    /** jwt.secret debe ser EL MISMO en Usuarios, Pedidos, Pagos, Catalogo y Gateway (todos verifican el mismo token). */
    @Bean
    public JwtUtil jwtUtil(@Value("${jwt.secret}") String secreto, Clock reloj) {
        return new JwtUtil(secreto, reloj);
    }

    /** Iteraciones de PBKDF2 configurables: las pruebas de integración usan pocas para no tardar. */
    @Bean
    public HasherPassword hasherPassword(@Value("${juegaya.hash.iteraciones:" + HasherPassword.ITERACIONES_POR_DEFECTO + "}") int iteraciones) {
        return new HasherPassword(iteraciones);
    }

    @Bean
    public ReglasUsuario reglasUsuario() {
        return new ReglasUsuario();
    }

    @Bean
    public NormalizadorRut normalizadorRut() {
        return new NormalizadorRut();
    }

    /** El token de sesión es un UUID aleatorio; es también el jti del JWT. */
    @Bean
    public PoliticaSesion politicaSesion() {
        return new PoliticaSesion(() -> UUID.randomUUID().toString());
    }
}
