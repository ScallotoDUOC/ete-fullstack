package juegaYa.Usuarios.application;

import juegaYa.Usuarios.domain.model.Usuario;

import java.time.LocalDateTime;

/** Resultado de un login correcto: el JWT que el cliente enviará en "Authorization: Bearer ...", su vencimiento y el usuario. */
public record SesionIniciada(String jwt, LocalDateTime expiraEn, Usuario usuario) { }
