package juegaYa.Pagos.api.dto;

/** Cuerpo de POST /pagos/{id}/comprobante. */
public record ComprobanteRequest(String banco, String numeroOperacion, String archivoUrl) { }
