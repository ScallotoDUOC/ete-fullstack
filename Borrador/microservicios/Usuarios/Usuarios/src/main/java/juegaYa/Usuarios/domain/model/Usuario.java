package juegaYa.Usuarios.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Cuenta de una persona en JuegaYa (cliente o administrador).
 *
 * <p>Modelo "anémico": solo guarda datos. El hash y la verificación de la contraseña están en
 * {@code HasherPassword}; la validación de RUT/email, en {@code NormalizadorRut} y {@code ReglasUsuario}.
 * {@code password} contiene el hash PBKDF2 ("iteraciones:sal:hash" en Base64), nunca la contraseña en texto plano.
 * Las anotaciones de validación son una última barrera de integridad al persistir.
 */
@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank
    private String nombre;

    @NotBlank
    @Email
    @Column(unique = true, nullable = false)
    private String email;

    /** RUT normalizado ("12345678-5", sin puntos): identificador único del cliente. Null solo en cuentas antiguas. */
    @Column(unique = true, length = 12)
    private String rut;

    private String telefono;

    private String direccion;

    /** Hash de la contraseña (nunca el texto plano). */
    @NotBlank
    private String password;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Rol rol = Rol.CLIENTE;

    private LocalDateTime fechaRegistro;

    private boolean activo = true;

    protected Usuario() {
        // requerido por JPA
    }

    /** @param passwordHash ya hasheada con HasherPassword, no la contraseña cruda */
    public Usuario(String nombre, String email, String passwordHash, Rol rol, LocalDateTime fechaRegistro) {
        this.nombre = nombre;
        this.email = email;
        this.password = passwordHash;
        this.rol = rol;
        this.fechaRegistro = fechaRegistro;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getPassword() { return password; }
    public void setPassword(String passwordHash) { this.password = passwordHash; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Usuario usuario)) return false;
        return id != null && Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        // a propósito sin password, para que no termine en un log por accidente
        return "Usuario{id=" + id + ", nombre='" + nombre + "', email='" + email + "', rol=" + rol + ", activo=" + activo + "}";
    }
}
