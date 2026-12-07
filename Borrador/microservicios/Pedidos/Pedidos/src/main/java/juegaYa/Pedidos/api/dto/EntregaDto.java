package juegaYa.Pedidos.api.dto;

/** Datos de entrega: se usa tanto en la petición de confirmar como dentro de la respuesta del pedido. */
public record EntregaDto(String nombre, String telefono, String direccion, String indicaciones) { }
