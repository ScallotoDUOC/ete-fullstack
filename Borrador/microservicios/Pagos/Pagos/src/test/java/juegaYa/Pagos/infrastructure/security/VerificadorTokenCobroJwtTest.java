package juegaYa.Pagos.infrastructure.security;

import juegaYa.Pagos.application.port.VerificadorTokenCobro;
import juegaYa.Pagos.security.TokenCobro;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VerificadorTokenCobroJwtTest {

    private static final String SECRETO = "juegaya-cobro-desarrollo-cambialo-en-produccion-2026";
    private final TokenCobro tokens = new TokenCobro(SECRETO);
    private final VerificadorTokenCobro verificador = new VerificadorTokenCobroJwt(tokens);

    @Test
    void entregaLoQueFirmoPedidos() {
        var d = verificador.verificar(tokens.generar(7, 5, 90000, "jti-1", System.currentTimeMillis() / 1000));
        assertEquals(new VerificadorTokenCobro.DatosCobro(7, 5, 90000, "jti-1"), d);
    }

    @Test
    void traduceLosErroresDeTokenAlPuerto() {
        assertThrows(VerificadorTokenCobro.TokenInvalido.class, () -> verificador.verificar("basura"));
        assertThrows(VerificadorTokenCobro.TokenInvalido.class, () -> verificador.verificar(null));
    }
}
