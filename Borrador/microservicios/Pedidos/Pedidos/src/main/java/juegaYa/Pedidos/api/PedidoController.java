package juegaYa.Pedidos.api;

import jakarta.servlet.http.HttpServletRequest;
import juegaYa.Pedidos.api.dto.AgregarItemRequest;
import juegaYa.Pedidos.api.dto.EntregaDto;
import juegaYa.Pedidos.api.dto.PedidoResponse;
import juegaYa.Pedidos.api.dto.TokenCobroResponse;
import juegaYa.Pedidos.application.PedidoService;
import juegaYa.Pedidos.security.SesionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Capa HTTP de Pedidos. Solo traduce: extrae la sesión verificada por JwtFiltro, convierte DTO a comandos, llama al caso
 * de uso y convierte el resultado a DTO. Los permisos y las reglas están en PedidoService; los errores, en ManejadorErrores.
 * Quién eres sale del token (Sesion), nunca de un header o parámetro que pueda inventar el cliente.
 */
@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<PedidoResponse> crearBorrador(@RequestParam int usuarioId, HttpServletRequest req) {
        var pedido = service.crearBorrador(SesionRequest.de(req), usuarioId);
        return ResponseEntity.status(HttpStatus.CREATED).body(PedidoMapper.aRespuesta(pedido));
    }

    @GetMapping
    public List<PedidoResponse> listarPorUsuario(@RequestParam int usuarioId, HttpServletRequest req) {
        return service.listarPorUsuario(SesionRequest.de(req), usuarioId).stream().map(PedidoMapper::aRespuesta).toList();
    }

    @GetMapping("/{id}")
    public PedidoResponse obtener(@PathVariable int id, HttpServletRequest req) {
        return PedidoMapper.aRespuesta(service.obtener(SesionRequest.de(req), id));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<PedidoResponse> agregarItem(@PathVariable int id, @RequestBody AgregarItemRequest item, HttpServletRequest req) {
        var pedido = service.agregarItem(SesionRequest.de(req), id, PedidoMapper.aComando(item));
        return ResponseEntity.status(HttpStatus.CREATED).body(PedidoMapper.aRespuesta(pedido));
    }

    @PutMapping("/{id}/confirmar")
    public PedidoResponse confirmar(@PathVariable int id, @RequestBody EntregaDto entrega, HttpServletRequest req) {
        return PedidoMapper.aRespuesta(service.confirmar(SesionRequest.de(req), id, PedidoMapper.aModelo(entrega)));
    }

    /** Token de cobro: lo pide el cliente después de confirmar y se lo entrega a Pagos para iniciar el pago. */
    @PostMapping("/{id}/token-cobro")
    public TokenCobroResponse tokenCobro(@PathVariable int id, HttpServletRequest req) {
        return new TokenCobroResponse(service.emitirTokenCobro(SesionRequest.de(req), id));
    }

    /** Solo administrador: marcar pagado (confirma la transferencia). El permiso se valida en el caso de uso. */
    @PutMapping("/{id}/pagado")
    public PedidoResponse pagado(@PathVariable int id, HttpServletRequest req) {
        return PedidoMapper.aRespuesta(service.marcarPagado(SesionRequest.de(req), id));
    }

    @PutMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@PathVariable int id, HttpServletRequest req) {
        return PedidoMapper.aRespuesta(service.cancelar(SesionRequest.de(req), id));
    }
}
