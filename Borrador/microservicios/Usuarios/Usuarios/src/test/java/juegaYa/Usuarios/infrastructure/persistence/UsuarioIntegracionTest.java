package juegaYa.Usuarios.infrastructure.persistence;

import juegaYa.Usuarios.application.AuthService;
import juegaYa.Usuarios.application.SesionIniciada;
import juegaYa.Usuarios.application.comando.Registro;
import juegaYa.Usuarios.application.port.SesionRepositorio;
import juegaYa.Usuarios.domain.exception.AutenticacionException;
import juegaYa.Usuarios.domain.model.Rol;
import juegaYa.Usuarios.domain.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de integración: contexto completo de Spring + JPA/Hibernate reales sobre H2 en memoria (no necesita MySQL).
 * Comprueba lo que los dobles no pueden: el mapeo de tablas, las restricciones UNIQUE, el UPDATE atómico que cierra la
 * sesión, el borrado de favoritos y que el administrador inicial se crea con la clave hasheada.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuarios_it;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "juegaya.hash.iteraciones=1000",
        "juegaya.admin.email=admin-it@juegaya.cl",
        "juegaya.admin.password=clave-admin-de-prueba"
})
class UsuarioIntegracionTest {

    @Autowired AuthService auth;
    @Autowired UsuarioJpa usuariosJpa;
    @Autowired FavoritoJpa favoritosJpa;
    @Autowired SesionJpa sesionesJpa;
    @Autowired SesionRepositorio sesiones;

    @BeforeEach
    void limpiar() {
        favoritosJpa.deleteAll();
        usuariosJpa.findAll().stream().filter(u -> u.getRol() == Rol.CLIENTE).forEach(usuariosJpa::delete);
    }

    @Test
    @DisplayName("el administrador inicial existe, con rol ADMINISTRADOR y la clave hasheada")
    void administradorInicial() {
        Usuario admin = usuariosJpa.findByEmail("admin-it@juegaya.cl").orElseThrow();
        assertEquals(Rol.ADMINISTRADOR, admin.getRol());
        assertNotEquals("clave-admin-de-prueba", admin.getPassword());
        SesionIniciada s = auth.iniciarSesion("admin-it@juegaya.cl", "clave-admin-de-prueba");
        assertEquals(Rol.ADMINISTRADOR, s.usuario().getRol());
        assertTrue(auth.listarUsuarios(s.jwt()).size() >= 1);
    }

    @Test
    @DisplayName("flujo completo: registro, login, perfil, logout que revoca el JWT")
    void flujoCompleto() {
        auth.registrar(new Registro("Ana", "ana@it.cl", "secreta1", "12.345.678-5"));
        SesionIniciada s = auth.iniciarSesion("ana@it.cl", "secreta1");
        assertEquals("12345678-5", auth.validarToken(s.jwt()).getRut());

        auth.cerrarSesion(s.jwt());
        assertThrows(AutenticacionException.class, () -> auth.validarToken(s.jwt()));
        // cerrar otra vez es inofensivo y el UPDATE atómico ya no encuentra nada vigente que cambiar
        auth.cerrarSesion(s.jwt());
        var delUsuario = sesionesJpa.findAll().stream().filter(x -> x.getUsuarioId().equals(s.usuario().getId())).toList();
        assertEquals(1, delUsuario.size());
        assertEquals(0, sesiones.cerrar(delUsuario.get(0).getToken(), LocalDateTime.now().plusSeconds(5)));
    }

    @Test
    @DisplayName("la base impide dos cuentas con el mismo email o RUT")
    void unicidad() {
        usuariosJpa.saveAndFlush(conRut("a@it.cl", "1-9"));
        assertThrows(DataIntegrityViolationException.class, () -> usuariosJpa.saveAndFlush(conRut("a@it.cl", "2-7")));
        assertThrows(DataIntegrityViolationException.class, () -> usuariosJpa.saveAndFlush(conRut("b@it.cl", "1-9")));
    }

    private static Usuario conRut(String email, String rut) {
        Usuario u = new Usuario("X", email, "hash", Rol.CLIENTE, LocalDateTime.now());
        u.setRut(rut);
        return u;
    }

    @Test
    @DisplayName("favoritos: se guardan por usuario, sin duplicar, y se borran")
    void favoritos() {
        auth.registrar(new Registro("Ana", "ana@it.cl", "secreta1", "12.345.678-5"));
        String jwt = auth.iniciarSesion("ana@it.cl", "secreta1").jwt();
        auth.agregarFavorito(jwt, "j1");
        auth.agregarFavorito(jwt, "j1");
        auth.agregarFavorito(jwt, "j2");
        assertEquals(List.of("j1", "j2"), auth.listarFavoritos(jwt));
        auth.quitarFavorito(jwt, "j1");
        assertEquals(List.of("j2"), auth.listarFavoritos(jwt));
    }
}
