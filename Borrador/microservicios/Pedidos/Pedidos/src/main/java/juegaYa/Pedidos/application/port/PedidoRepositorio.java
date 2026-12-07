package juegaYa.Pedidos.application.port;

import juegaYa.Pedidos.domain.model.Pedido;

import java.util.List;
import java.util.Optional;

/** Puerto de salida: cómo la aplicación guarda y busca pedidos. La implementación (JPA) vive en infrastructure.persistence. */
public interface PedidoRepositorio {
    Pedido guardar(Pedido pedido);
    Optional<Pedido> buscarPorId(int id);
    List<Pedido> listarPorUsuario(int usuarioId);
    /** El borrador más reciente del usuario, para no crear otro si ya tiene uno (anti-duplicados). */
    Optional<Pedido> buscarBorradorDe(int usuarioId);
}
