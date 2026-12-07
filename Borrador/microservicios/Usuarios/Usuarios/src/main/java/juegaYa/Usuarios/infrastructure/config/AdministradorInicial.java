package juegaYa.Usuarios.infrastructure.config;

import juegaYa.Usuarios.application.port.UsuarioRepositorio;
import juegaYa.Usuarios.domain.model.Rol;
import juegaYa.Usuarios.domain.model.Usuario;
import juegaYa.Usuarios.domain.service.HasherPassword;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Crea la cuenta de administrador la primera vez que arranca el servicio (el registro público solo crea clientes).
 * Credenciales por configuración: juegaya.admin.email / juegaya.admin.password (variables ADMIN_EMAIL / ADMIN_PASSWORD).
 * Si se usa la clave por defecto de desarrollo se deja una advertencia en el log, para no olvidarla en producción.
 */
@Configuration
public class AdministradorInicial {

    static final String PASSWORD_DESARROLLO = "admin123";
    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    @Bean
    ApplicationRunner crearAdministrador(UsuarioRepositorio usuarios, HasherPassword hasher, Clock reloj,
                                         @Value("${juegaya.admin.email:admin@juegaya.cl}") String email,
                                         @Value("${juegaya.admin.password:" + PASSWORD_DESARROLLO + "}") String password) {
        return args -> {
            if (usuarios.existePorEmail(email)) return;
            if (PASSWORD_DESARROLLO.equals(password)) {
                log.warn("El administrador se creó con la clave de desarrollo: define ADMIN_PASSWORD antes de publicar");
            }
            usuarios.guardar(new Usuario("Administrador", email, hasher.hashear(password), Rol.ADMINISTRADOR, LocalDateTime.now(reloj)));
        };
    }
}
