package juegaYa.Pagos.domain.service;

import juegaYa.Pagos.domain.exception.EstadoPagoInvalidoException;
import juegaYa.Pagos.domain.model.ComprobanteTransferencia;
import juegaYa.Pagos.domain.model.EstadoPago;
import juegaYa.Pagos.domain.model.MetodoPago;
import juegaYa.Pagos.domain.model.Pago;

import java.util.function.Supplier;

/**
 * Reglas del pago: qué transiciones de estado existen y qué datos exige cada una.
 *
 * <pre>
 * PENDIENTE --aprobar--> APROBADO --reembolsar--> REEMBOLSADO
 * PENDIENTE --rechazar--> RECHAZADO
 * </pre>
 *
 * Es Java puro (sin Spring ni base de datos). El generador de la referencia se inyecta para que las pruebas sean deterministas.
 */
public final class CicloVidaPago {

    private final Supplier<String> generadorReferencia;

    public CicloVidaPago(Supplier<String> generadorReferencia) {
        this.generadorReferencia = generadorReferencia;
    }

    /** Datos mínimos para abrir un pago. Lanza IllegalArgumentException (400) si faltan. */
    public void validarInicio(int montoTotal, MetodoPago metodo) {
        if (montoTotal <= 0) throw new IllegalArgumentException("El monto debe ser mayor a 0");
        if (metodo == null) throw new IllegalArgumentException("Debe indicar el metodo de pago");
    }

    /**
     * ¿Se puede abrir un pago nuevo para un pedido cuyo último pago está en {@code ultimo}? No si ya hay uno
     * pendiente o aprobado (evita cobrar dos veces); sí si no hay pagos o el último fue rechazado/reembolsado.
     */
    public void exigirSinPagoVigente(int pedidoId, EstadoPago ultimo) {
        if (ultimo == EstadoPago.PENDIENTE || ultimo == EstadoPago.APROBADO) {
            throw new EstadoPagoInvalidoException("El pedido " + pedidoId + " ya tiene un pago " + ultimo);
        }
    }

    /** Adjunta el comprobante a un pago PENDIENTE por TRANSFERENCIA y toma el número de operación como referencia. */
    public void registrarComprobante(Pago pago, ComprobanteTransferencia datos) {
        if (pago.getMetodo() != MetodoPago.TRANSFERENCIA) {
            throw new EstadoPagoInvalidoException("Solo los pagos por transferencia llevan comprobante");
        }
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new EstadoPagoInvalidoException("No se puede registrar comprobante en un pago " + pago.getEstado());
        }
        if (datos == null || esVacio(datos.getBanco()) || esVacio(datos.getNumeroOperacion())) {
            throw new IllegalArgumentException("El banco y el numero de operacion son obligatorios");
        }
        datos.setPagoId(pago.getId());
        pago.setComprobante(datos);
        pago.setReferenciaExterna(datos.getNumeroOperacion());
    }

    /** PENDIENTE -> APROBADO. Una transferencia debe tener comprobante; se marca verificado y se asegura una referencia. */
    public void aprobar(Pago pago) {
        ComprobanteTransferencia comprobante = pago.getComprobante();
        if (pago.getMetodo() == MetodoPago.TRANSFERENCIA && comprobante == null) {
            throw new EstadoPagoInvalidoException("La transferencia no tiene comprobante registrado");
        }
        exigirPendiente(pago, "aprobar");
        pago.setEstado(EstadoPago.APROBADO);
        if (comprobante != null) comprobante.setVerificado(true);
        if (pago.getReferenciaExterna() == null) pago.setReferenciaExterna(generadorReferencia.get());
    }

    /** PENDIENTE -> RECHAZADO; el motivo es obligatorio. */
    public void rechazar(Pago pago, String motivo) {
        if (esVacio(motivo)) throw new IllegalArgumentException("Debe indicar el motivo del rechazo");
        exigirPendiente(pago, "rechazar");
        pago.setEstado(EstadoPago.RECHAZADO);
    }

    /** APROBADO -> REEMBOLSADO. */
    public void reembolsar(Pago pago) {
        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new EstadoPagoInvalidoException("Solo se puede reembolsar un pago aprobado");
        }
        pago.setEstado(EstadoPago.REEMBOLSADO);
    }

    private static void exigirPendiente(Pago pago, String accion) {
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new EstadoPagoInvalidoException("No se puede " + accion + " un pago en estado " + pago.getEstado());
        }
    }

    private static boolean esVacio(String s) {
        return s == null || s.isBlank();
    }
}
