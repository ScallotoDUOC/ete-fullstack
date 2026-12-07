package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.application.port.UsuarioRepositorio;
import juegaYa.Usuarios.domain.model.Usuario;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adaptador del puerto UsuarioRepositorio con Spring Data JPA. */
@Repository
class UsuarioRepositorioJpa implements UsuarioRepositorio {

    private final UsuarioJpa jpa;

    UsuarioRepositorioJpa(UsuarioJpa jpa) {
        this.jpa = jpa;
    }

    @Override public Usuario guardar(Usuario usuario) { return jpa.save(usuario); }
    @Override public Optional<Usuario> buscarPorId(int id) { return jpa.findById(id); }
    @Override public Optional<Usuario> buscarPorEmail(String email) { return jpa.findByEmail(email); }
    @Override public boolean existePorEmail(String email) { return jpa.existsByEmail(email); }
    @Override public boolean existePorRut(String rut) { return jpa.existsByRut(rut); }
    @Override public List<Usuario> listar() { return jpa.findAll(); }
}
