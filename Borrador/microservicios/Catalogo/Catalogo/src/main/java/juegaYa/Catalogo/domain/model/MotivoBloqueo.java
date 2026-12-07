package juegaYa.Catalogo.domain.model;

/**
 * Motivo por el que una fecha queda bloqueada para un juego.
 * RESERVA: la tomó un pedido (el bloqueo guarda su reservaId). MANUAL: el administrador la bloqueó a mano.
 * MANTENCION: el juego está en mantención esos días.
 */
public enum MotivoBloqueo {
    RESERVA,
    MANUAL,
    MANTENCION
}
