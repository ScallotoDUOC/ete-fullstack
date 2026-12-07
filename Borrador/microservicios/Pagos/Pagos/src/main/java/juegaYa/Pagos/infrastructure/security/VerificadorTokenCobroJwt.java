package juegaYa.Pagos.infrastructure.security;

import juegaYa.Pagos.application.port.VerificadorTokenCobro;
import juegaYa.Pagos.security.TokenCobro;

/** Adaptador del puerto VerificadorTokenCobro: delega en TokenCobro (firma HS256 con cobro.secret). */
public class VerificadorTokenCobroJwt implements VerificadorTokenCobro {

    private final TokenCobro tokenCobro;

    public VerificadorTokenCobroJwt(TokenCobro tokenCobro) {
        this.tokenCobro = tokenCobro;
    }

    @Override
    public DatosCobro verificar(String token) {
        try {
            TokenCobro.Datos d = tokenCobro.verificar(token);
            return new DatosCobro(d.pedidoId(), d.usuarioId(), d.monto(), d.jti());
        } catch (TokenCobro.TokenInvalidoException e) {
            throw new TokenInvalido(e.getMessage());
        }
    }
}
