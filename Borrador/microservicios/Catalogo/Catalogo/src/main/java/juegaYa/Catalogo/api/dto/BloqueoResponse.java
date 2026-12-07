package juegaYa.Catalogo.api.dto;

import juegaYa.Catalogo.domain.model.MotivoBloqueo;

import java.time.LocalDate;

/** Un bloqueo de fecha tal como lo ve el cliente. */
public record BloqueoResponse(Integer id, String juegoId, LocalDate fecha, MotivoBloqueo motivo, Integer reservaId) { }
