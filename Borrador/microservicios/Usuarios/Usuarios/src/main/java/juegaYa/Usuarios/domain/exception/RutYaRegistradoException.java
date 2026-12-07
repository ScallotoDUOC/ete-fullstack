package juegaYa.Usuarios.domain.exception;

/** Se intentó registrar un RUT que ya pertenece a otra cuenta (HTTP 409). */
public class RutYaRegistradoException extends RuntimeException {
    public RutYaRegistradoException(String rut) { super("Ya existe una cuenta con el RUT " + rut); }
}
