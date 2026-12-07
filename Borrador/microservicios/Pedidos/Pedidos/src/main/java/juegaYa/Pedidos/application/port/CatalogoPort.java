package juegaYa.Pedidos.application.port;

/** Puerto de salida: precio vigente de un juego. Lo responde el servicio Catálogo; el cliente nunca fija el precio. */
public interface CatalogoPort {
    /**
     * @return precio por hora vigente
     * @throws IllegalArgumentException si el juego no existe o está inactivo
     * @throws juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException si el Catálogo no responde
     */
    int precioHoraDe(String juegoId);
}
