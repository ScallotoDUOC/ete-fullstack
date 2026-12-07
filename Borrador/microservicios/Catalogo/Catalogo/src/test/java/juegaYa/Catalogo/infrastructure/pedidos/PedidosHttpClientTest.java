package juegaYa.Catalogo.infrastructure.pedidos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class PedidosHttpClientTest {

    @Test
    @DisplayName("si Pedidos no responde, NO se deja pasar (ante la duda, se niega)")
    void sinServidorNiega() {
        // puerto 9 (discard): nadie escucha, la conexión falla
        assertFalse(new PedidosHttpClient("http://localhost:9").esDeQuienLlama("1", "Bearer x"));
    }

    @Test
    void urlInvalidaNiega() {
        assertFalse(new PedidosHttpClient("esto no es una url").esDeQuienLlama("1", "Bearer x"));
    }
}
