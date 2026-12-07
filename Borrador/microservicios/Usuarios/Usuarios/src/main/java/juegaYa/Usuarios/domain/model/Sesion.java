package juegaYa.Usuarios.domain.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Sesión abierta por un usuario al iniciar sesión (tabla sesion). Su llave primaria es el {@code token}, que a la vez es el
 * claim {@code jti} del JWT emitido: así cerrar la sesión (adelantar {@code expiraEn}) revoca ese JWT.
 * Se enlaza con el usuario por id, igual que el resto de los microservicios enlazan por id y no por relación JPA.
 * Solo datos: abrir, cerrar y comprobar vigencia están en PoliticaSesion.
 */
@Entity
@Table(name = "sesion")
public class Sesion {

    @Id
    @NotBlank
    private String token;

    @NotNull
    private Integer usuarioId;

    private LocalDateTime creadaEn;

    private LocalDateTime expiraEn;

    protected Sesion() {
        // requerido por JPA
    }

    public Sesion(String token, Integer usuarioId, LocalDateTime creadaEn, LocalDateTime expiraEn) {
        this.token = token;
        this.usuarioId = usuarioId;
        this.creadaEn = creadaEn;
        this.expiraEn = expiraEn;
    }

    public String getToken() { return token; }
    public Integer getUsuarioId() { return usuarioId; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
    public LocalDateTime getExpiraEn() { return expiraEn; }
    public void setExpiraEn(LocalDateTime expiraEn) { this.expiraEn = expiraEn; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Sesion sesion)) return false;
        return Objects.equals(token, sesion.token);
    }

    @Override
    public int hashCode() {
        return Objects.hash(token);
    }

    @Override
    public String toString() {
        return "Sesion{usuarioId=" + usuarioId + ", creadaEn=" + creadaEn + ", expiraEn=" + expiraEn + "}";
    }
}
