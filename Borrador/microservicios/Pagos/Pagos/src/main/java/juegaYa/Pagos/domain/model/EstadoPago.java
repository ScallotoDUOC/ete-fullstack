package juegaYa.Pagos.domain.model;

/** PENDIENTE -> APROBADO -> REEMBOLSADO, o PENDIENTE -> RECHAZADO (ver CicloVidaPago). */
public enum EstadoPago {
    PENDIENTE,
    APROBADO,
    RECHAZADO,
    REEMBOLSADO
}
