package juegaYa.Usuarios.api.dto;

import juegaYa.Usuarios.domain.model.Rol;

import java.time.LocalDateTime;

/** Lo que se le muestra al cliente de un usuario. A propósito NO trae password (el hash): nunca debe salir en un JSON. */
public record UsuarioResponse(Integer id, String nombre, String email, String rut, String telefono, String direccion,
                              Rol rol, LocalDateTime fechaRegistro) { }
