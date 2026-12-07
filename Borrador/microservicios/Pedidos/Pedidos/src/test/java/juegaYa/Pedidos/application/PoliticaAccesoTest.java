package juegaYa.Pedidos.application;

import juegaYa.Pedidos.domain.exception.AccesoDenegadoException;
import juegaYa.Pedidos.domain.exception.PedidoNoEncontradoException;
import juegaYa.Pedidos.domain.model.Pedido;
import juegaYa.Pedidos.security.Sesion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PoliticaAccesoTest {

    private final PoliticaAcceso politica = new PoliticaAcceso();
    private final Sesion cliente = new Sesion("5", "CLIENTE");
    private final Sesion admin = new Sesion("1", "ADMINISTRADOR");

    @Test
    @DisplayName("actuar por un usuario: él mismo o un administrador")
    void actuarPor() {
        assertDoesNotThrow(() -> politica.exigirPuedeActuarPor(cliente, 5, "no"));
        assertDoesNotThrow(() -> politica.exigirPuedeActuarPor(admin, 5, "no"));
        assertEquals("prohibido",
                assertThrows(AccesoDenegadoException.class, () -> politica.exigirPuedeActuarPor(cliente, 6, "prohibido")).getMessage());
    }

    @Test
    @DisplayName("solo el administrador pasa exigirAdmin")
    void soloAdmin() {
        assertDoesNotThrow(() -> politica.exigirAdmin(admin));
        assertThrows(AccesoDenegadoException.class, () -> politica.exigirAdmin(cliente));
    }

    @Test
    @DisplayName("un pedido ajeno se ve como inexistente (404), no como prohibido (403)")
    void pedidoAjeno() {
        Pedido deOtro = new Pedido(6);
        deOtro.setId(20);
        assertThrows(PedidoNoEncontradoException.class, () -> politica.exigirVisible(cliente, deOtro));
        assertDoesNotThrow(() -> politica.exigirVisible(admin, deOtro));
        assertDoesNotThrow(() -> politica.exigirVisible(new Sesion("6", "CLIENTE"), deOtro));
    }
}
