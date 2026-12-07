package juegaYa.Pedidos.infrastructure.catalogo;

import juegaYa.Pedidos.domain.exception.ServicioNoDisponibleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Conversión de precios y lectura de la respuesta del Catálogo (sin red). */
class CatalogoHttpClientTest {

    @Test
    void jornadaDe90milSonSeisHoras() {
        assertEquals(15000, CatalogoHttpClient.precioHora(90000));
    }

    @Test
    void seRedondeaALaCentena() {
        assertEquals(16700, CatalogoHttpClient.precioHora(100011));
    }

    @Test
    void elMinimoEs100() {
        assertEquals(100, CatalogoHttpClient.precioHora(0));
        assertEquals(100, CatalogoHttpClient.precioHora(300));
    }

    @Test
    @DisplayName("una respuesta 200 con el juego activo entrega el precio por hora")
    void respuestaValida() {
        assertEquals(15000, CatalogoHttpClient.interpretar("castillo", 200, "{\"id\":\"castillo\",\"precioJornada\":90000,\"activo\":true}"));
    }

    @Test
    @DisplayName("404 = el juego no existe (400 para el cliente)")
    void noExiste() {
        assertThrows(IllegalArgumentException.class, () -> CatalogoHttpClient.interpretar("x", 404, ""));
    }

    @Test
    @DisplayName("un juego inactivo no se puede reservar")
    void inactivo() {
        assertThrows(IllegalArgumentException.class,
                () -> CatalogoHttpClient.interpretar("x", 200, "{\"precioJornada\":90000,\"activo\":false}"));
    }

    @Test
    @DisplayName("un error del catálogo o una respuesta rara es 503, no un dato inválido")
    void catalogoRoto() {
        assertThrows(ServicioNoDisponibleException.class, () -> CatalogoHttpClient.interpretar("x", 500, ""));
        assertThrows(ServicioNoDisponibleException.class, () -> CatalogoHttpClient.interpretar("x", 200, "{}"));
    }
}
