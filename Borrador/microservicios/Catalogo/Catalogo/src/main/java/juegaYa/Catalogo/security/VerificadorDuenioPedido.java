package juegaYa.Catalogo.security;

/**
 * Pregunta al servicio Pedidos si un pedido es de quien llama. Es una interfaz para que las reglas de acceso se prueben
 * sin red; la implementación HTTP está en infrastructure.pedidos.
 */
@FunctionalInterface
public interface VerificadorDuenioPedido {

    /**
     * @param authorization el mismo header Authorization de la petición (Pedidos responde 200 solo a su dueño o a un administrador)
     * @return true solo si Pedidos confirmó que el pedido es de quien llama; ante cualquier duda (error, caída) false
     */
    boolean esDeQuienLlama(String pedidoId, String authorization);
}
