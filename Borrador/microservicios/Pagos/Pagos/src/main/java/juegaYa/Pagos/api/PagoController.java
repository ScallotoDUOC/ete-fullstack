package juegaYa.Pagos.api;

import jakarta.servlet.http.HttpServletRequest;
import juegaYa.Pagos.api.dto.ComprobanteRequest;
import juegaYa.Pagos.api.dto.ComprobanteResponse;
import juegaYa.Pagos.api.dto.EstadoPagoResponse;
import juegaYa.Pagos.api.dto.IniciarPagoRequest;
import juegaYa.Pagos.api.dto.PagoResponse;
import juegaYa.Pagos.application.PagoService;
import juegaYa.Pagos.security.SesionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Capa HTTP de Pagos. Solo traduce (sesión del token -> comando -> caso de uso -> DTO); los permisos y reglas están en
 * PagoService y los códigos de error en ManejadorErrores. Todas las rutas exigen JWT válido (JwtFiltro).
 */
@RestController
@RequestMapping("/pagos")
public class PagoController {

    private final PagoService service;

    public PagoController(PagoService service) {
        this.service = service;
    }

    /** Inicia el pago con el token de cobro de Pedidos: el monto y el dueño salen del token, no del cuerpo. */
    @PostMapping
    public ResponseEntity<PagoResponse> iniciarPago(@RequestBody IniciarPagoRequest request, HttpServletRequest req) {
        var pago = service.iniciarPago(SesionRequest.de(req), PagoMapper.aComando(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(PagoMapper.aRespuesta(pago));
    }

    @PostMapping("/{id}/comprobante")
    public ResponseEntity<ComprobanteResponse> registrarComprobante(
            @PathVariable int id, @RequestBody ComprobanteRequest request, HttpServletRequest req) {
        var comprobante = service.registrarComprobante(SesionRequest.de(req), id, PagoMapper.aModelo(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(PagoMapper.aRespuesta(comprobante));
    }

    /** Solo administrador. */
    @PutMapping("/{id}/confirmar")
    public PagoResponse confirmarPago(@PathVariable int id, HttpServletRequest req) {
        return PagoMapper.aRespuesta(service.confirmarPago(SesionRequest.de(req), id));
    }

    /** Solo administrador. */
    @PutMapping("/{id}/reembolsar")
    public PagoResponse reembolsar(@PathVariable int id, HttpServletRequest req) {
        return PagoMapper.aRespuesta(service.reembolsar(SesionRequest.de(req), id));
    }

    /** Detalle completo del pago de un pedido (método, monto y comprobante): solo administrador. */
    @GetMapping("/pedido/{pedidoId}")
    public PagoResponse detalleDe(@PathVariable int pedidoId, HttpServletRequest req) {
        return PagoMapper.aRespuesta(service.detalleDePedido(SesionRequest.de(req), pedidoId));
    }

    @GetMapping("/pedido/{pedidoId}/estado")
    public EstadoPagoResponse estadoDe(@PathVariable int pedidoId, HttpServletRequest req) {
        return PagoMapper.aEstado(service.estadoDePedido(SesionRequest.de(req), pedidoId));
    }
}
