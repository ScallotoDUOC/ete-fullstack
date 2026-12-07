package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.domain.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

/** Interfaz de Spring Data para la tabla sesion (llave = token). */
interface SesionJpa extends JpaRepository<Sesion, String> {

    /** UPDATE atómico: solo adelanta las sesiones que aún no vencían. Devuelve las filas cambiadas. */
    @Modifying
    @Query("update Sesion s set s.expiraEn = :ahora where s.token = :token and s.expiraEn > :ahora")
    int cerrar(@Param("token") String token, @Param("ahora") LocalDateTime ahora);
}
