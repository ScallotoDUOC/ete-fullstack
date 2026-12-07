package juegaYa.Catalogo.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import juegaYa.Catalogo.api.dto.BloqueoResponse;
import juegaYa.Catalogo.api.dto.JuegoRequest;
import juegaYa.Catalogo.api.dto.JuegoResponse;
import juegaYa.Catalogo.api.dto.ResenaRequest;
import juegaYa.Catalogo.api.dto.ResenaResponse;
import juegaYa.Catalogo.application.CatalogoService;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.RangoPrecio;
import juegaYa.Catalogo.security.Sesion;
import juegaYa.Catalogo.security.SesionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Capa HTTP del catálogo: traduce request/response y delega en CatalogoService; los errores los convierte
 * ManejadorErrores. Quién puede llamar a cada ruta lo decide antes JwtFiltro (la lectura es pública; escribir es del
 * administrador; reseñas, de cualquier usuario con sesión; bloquear/liberar por un pedido, solo de su dueño).
 */
@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {

    private final CatalogoService catalogo;

    public CatalogoController(CatalogoService catalogo) {
        this.catalogo = catalogo;
    }

    /**
     * GET /api/catalogo?categoria=INFLABLE&texto=cast&precioMin=10000&precioMax=90000&incluirInactivos=true
     * {@code incluirInactivos} solo se respeta si quien llama es administrador (el filtro ya rechaza a los demás).
     */
    @GetMapping
    public List<JuegoResponse> listar(
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Integer precioMin,
            @RequestParam(required = false) Integer precioMax,
            @RequestParam(required = false, defaultValue = "false") boolean incluirInactivos,
            HttpServletRequest req) {
        RangoPrecio rango = (precioMin == null && precioMax == null) ? null : new RangoPrecio(precioMin, precioMax);
        boolean verInactivos = incluirInactivos && SesionRequest.opcional(req).map(Sesion::esAdmin).orElse(false);
        return catalogo.listar(categoria, texto, rango, verInactivos).stream().map(CatalogoMapper::aRespuesta).toList();
    }

    /** GET /api/catalogo/disponibles?fecha=2026-10-20 */
    @GetMapping("/disponibles")
    public List<JuegoResponse> disponibles(@RequestParam LocalDate fecha) {
        return catalogo.juegosDisponibles(fecha).stream().map(CatalogoMapper::aRespuesta).toList();
    }

    /** GET /api/catalogo/{id} */
    @GetMapping("/{id}")
    public JuegoResponse obtener(@PathVariable String id) {
        return CatalogoMapper.aRespuesta(catalogo.obtener(id));
    }

    /** POST /api/catalogo -> 201 */
    @PostMapping
    public ResponseEntity<JuegoResponse> crear(@Valid @RequestBody JuegoRequest dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CatalogoMapper.aRespuesta(catalogo.crear(CatalogoMapper.aComando(dto))));
    }

    /** PUT /api/catalogo/{id} */
    @PutMapping("/{id}")
    public JuegoResponse editar(@PathVariable String id, @Valid @RequestBody JuegoRequest dto) {
        return CatalogoMapper.aRespuesta(catalogo.editar(id, CatalogoMapper.aComando(dto)));
    }

    /** DELETE /api/catalogo/{id} -> 204, o 404 (sin cuerpo) si no existía. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        return catalogo.eliminar(id) ? ResponseEntity.noContent().build() : ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    /** POST /api/catalogo/{id}/resenas -> 201. El autor (usuarioId) es el dueño del token. */
    @PostMapping("/{id}/resenas")
    public ResponseEntity<ResenaResponse> agregarResena(@PathVariable String id, @Valid @RequestBody ResenaRequest dto,
                                                        HttpServletRequest req) {
        int usuarioId = SesionRequest.de(req).idNumerico();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CatalogoMapper.aRespuesta(catalogo.agregarResena(id, CatalogoMapper.aComando(dto, usuarioId))));
    }

    /** POST /api/catalogo/{id}/bloqueos?fecha=2026-10-20&reservaId=123 -> 201 (sin reservaId el bloqueo queda como MANUAL). */
    @PostMapping("/{id}/bloqueos")
    public ResponseEntity<BloqueoResponse> bloquear(@PathVariable String id, @RequestParam LocalDate fecha,
                                                    @RequestParam(required = false) Integer reservaId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CatalogoMapper.aRespuesta(catalogo.bloquear(id, fecha, reservaId)));
    }

    /** DELETE /api/catalogo/{id}/bloqueos?fecha=2026-10-20 -> quita el bloqueo manual de ese día. */
    @DeleteMapping("/{id}/bloqueos")
    public ResponseEntity<Void> desbloquear(@PathVariable String id, @RequestParam LocalDate fecha) {
        catalogo.desbloquearFecha(id, fecha);
        return ResponseEntity.noContent().build();
    }

    /** DELETE /api/catalogo/bloqueos/reserva/{reservaId} -> libera todos los bloqueos de ese pedido. */
    @DeleteMapping("/bloqueos/reserva/{reservaId}")
    public ResponseEntity<Void> liberar(@PathVariable Integer reservaId) {
        catalogo.liberar(reservaId);
        return ResponseEntity.noContent().build();
    }
}
