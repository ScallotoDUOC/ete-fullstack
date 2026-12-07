package juegaYa.Pagos.application.port;

/** Puerto de salida: valida el token de cobro firmado por Pedidos y entrega lo que lleva firmado. */
public interface VerificadorTokenCobro {

    /** Lo que Pedidos firmó: qué pedido, de qué usuario, cuánto cobrar y el id único del token. */
    record DatosCobro(int pedidoId, int usuarioId, int monto, String jti) { }

    /** @throws TokenInvalido si falta, está alterado, vencido o no es un token de cobro */
    DatosCobro verificar(String token);

    class TokenInvalido extends RuntimeException {
        public TokenInvalido(String mensaje) { super(mensaje); }
    }
}
