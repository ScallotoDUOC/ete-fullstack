package juegaYa.Usuarios.application.port;

import juegaYa.Usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

/** Puerto de salida: cómo la aplicación guarda y busca usuarios (JPA en infrastructure.persistence). */
public interface UsuarioRepositorio {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorId(int id);
    Optional<Usuario> buscarPorEmail(String email);
    boolean existePorEmail(String email);
    boolean existePorRut(String rut);
    List<Usuario> listar();
}
