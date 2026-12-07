package juegaYa.Usuarios.api.dto;

import java.time.LocalDateTime;

/** Respuesta de un login exitoso: el JWT para "Authorization: Bearer ...", su vencimiento y el usuario. */
public record LoginResponse(String token, LocalDateTime expiraEn, UsuarioResponse usuario) { }
