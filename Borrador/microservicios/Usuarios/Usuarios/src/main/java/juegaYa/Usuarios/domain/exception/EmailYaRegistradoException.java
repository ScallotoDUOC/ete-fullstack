package juegaYa.Usuarios.domain.exception;

/** Se intentó registrar un email que ya tiene cuenta (HTTP 409). */
public class EmailYaRegistradoException extends RuntimeException {
    public EmailYaRegistradoException(String email) { super("Ya existe una cuenta con el email " + email); }
}
