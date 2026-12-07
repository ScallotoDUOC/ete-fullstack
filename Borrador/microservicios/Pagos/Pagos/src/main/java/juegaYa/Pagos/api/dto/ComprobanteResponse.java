package juegaYa.Pagos.api.dto;

public record ComprobanteResponse(int pagoId, String banco, String numeroOperacion, String archivoUrl, boolean verificado) { }
