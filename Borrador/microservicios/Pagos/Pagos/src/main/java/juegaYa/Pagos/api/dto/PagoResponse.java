package juegaYa.Pagos.api.dto;

import java.time.LocalDateTime;

/** Representación pública de un pago (contrato con el frontend; los nombres de campo no deben cambiar). */
public record PagoResponse(int id, int pedidoId, int usuarioId, int montoTotal, String metodo, String estado,
                           String referenciaExterna, LocalDateTime fecha, ComprobanteResponse comprobante) { }
