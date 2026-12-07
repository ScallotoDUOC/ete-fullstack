package juegaYa.Catalogo.application;

import juegaYa.Catalogo.application.comando.DatosJuego;
import juegaYa.Catalogo.application.comando.NuevaResena;
import juegaYa.Catalogo.application.port.BloqueoRepositorio;
import juegaYa.Catalogo.application.port.JuegoRepositorio;
import juegaYa.Catalogo.application.port.ResenaRepositorio;
import juegaYa.Catalogo.domain.exception.RecursoNoEncontradoException;
import juegaYa.Catalogo.domain.model.BloqueoFecha;
import juegaYa.Catalogo.domain.model.Categoria;
import juegaYa.Catalogo.domain.model.Juego;
import juegaYa.Catalogo.domain.model.RangoPrecio;
import juegaYa.Catalogo.domain.model.Resena;
import juegaYa.Catalogo.domain.service.FiltroJuegos;
import juegaYa.Catalogo.domain.service.GeneradorIdJuego;
import juegaYa.Catalogo.domain.service.ReglasBloqueo;
import juegaYa.Catalogo.domain.service.ReglasResena;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Casos de uso del catálogo: consultar, administrar juegos, reseñas y bloqueos de fecha.
 * Orquesta los puertos de persistencia y las reglas de domain.service; no contiene reglas propias.
 * Quién puede llamar a cada operación lo decide la capa security (JwtFiltro / AutorizadorRutas), antes de llegar aquí.
 */
@Service
public class CatalogoService {

    private final JuegoRepositorio juegos;
    private final ResenaRepositorio resenas;
    private final BloqueoRepositorio bloqueos;
    private final FiltroJuegos filtro;
    private final GeneradorIdJuego generadorId;
    private final ReglasResena reglasResena;
    private final ReglasBloqueo reglasBloqueo;
    private final Clock reloj;

    public CatalogoService(JuegoRepositorio juegos, ResenaRepositorio resenas, BloqueoRepositorio bloqueos,
                           FiltroJuegos filtro, GeneradorIdJuego generadorId, ReglasResena reglasResena,
                           ReglasBloqueo reglasBloqueo, Clock reloj) {
        this.juegos = juegos;
        this.resenas = resenas;
        this.bloqueos = bloqueos;
        this.filtro = filtro;
        this.generadorId = generadorId;
        this.reglasResena = reglasResena;
        this.reglasBloqueo = reglasBloqueo;
        this.reloj = reloj;
    }

    // ---------- consultas ----------

    /** Catálogo con filtros opcionales y las reseñas de cada juego. Solo activos, salvo {@code incluirInactivos} (administrador). */
    @Transactional(readOnly = true)
    public List<JuegoDetalle> listar(Categoria categoria, String texto, RangoPrecio rango, boolean incluirInactivos) {
        return filtro.filtrar(juegos.listar(), incluirInactivos, categoria, texto, rango).stream()
                .map(j -> JuegoDetalle.conResenas(j, resenas.listarDeJuego(j.getId())))
                .toList();
    }

    /** Un juego con sus reseñas y bloqueos. @throws RecursoNoEncontradoException si el id no existe */
    @Transactional(readOnly = true)
    public JuegoDetalle obtener(String id) {
        Juego juego = buscar(id);
        return new JuegoDetalle(juego, resenas.listarDeJuego(id), bloqueos.listarDeJuego(id));
    }

    /** Juegos activos sin ningún bloqueo en esa fecha. */
    @Transactional(readOnly = true)
    public List<JuegoDetalle> juegosDisponibles(LocalDate fecha) {
        return juegos.listar().stream()
                .filter(Juego::isActivo)
                .map(j -> JuegoDetalle.conBloqueos(j, bloqueos.listarDeJuego(j.getId())))
                .filter(d -> reglasBloqueo.estaDisponible(d.juego(), d.bloqueos(), fecha))
                .toList();
    }

    // ---------- administración de juegos ----------

    /** Crea un juego; su id se genera a partir del nombre. */
    @Transactional
    public Juego crear(DatosJuego datos) {
        String id = generadorId.generar(datos.nombre(), juegos::existe);
        return juegos.guardar(new Juego(id, datos.nombre(), datos.categoria(), datos.precioJornada(),
                datos.descripcion(), datos.imagenUrl(), datos.capacidad(), datos.activo()));
    }

    /** Reemplaza los datos de un juego. @throws RecursoNoEncontradoException si el id no existe */
    @Transactional
    public Juego editar(String id, DatosJuego datos) {
        Juego juego = buscar(id);
        juego.setNombre(datos.nombre());
        juego.setCategoria(datos.categoria());
        juego.setPrecioJornada(datos.precioJornada());
        juego.setDescripcion(datos.descripcion());
        juego.setImagenUrl(datos.imagenUrl());
        juego.setCapacidad(datos.capacidad());
        juego.setActivo(datos.activo());
        return juegos.guardar(juego);
    }

    /** Elimina un juego. Devuelve false (no lanza) si no existía, para que la API responda 404. */
    @Transactional
    public boolean eliminar(String id) {
        if (!juegos.existe(id)) return false;
        juegos.eliminar(id);
        return true;
    }

    // ---------- reseñas ----------

    /** Agrega una reseña (si no trae fecha, la de hoy). @throws RecursoNoEncontradoException si el juego no existe */
    @Transactional
    public Resena agregarResena(String juegoId, NuevaResena datos) {
        buscar(juegoId);
        LocalDate fecha = (datos.fecha() != null) ? datos.fecha() : LocalDate.now(reloj);
        Resena resena = new Resena(juegoId, datos.usuarioId(), datos.autor(), datos.estrellas(), datos.comentario(), fecha);
        reglasResena.validar(resena);
        return resenas.guardar(resena);
    }

    // ---------- bloqueos de fecha ----------

    /**
     * Bloquea una fecha de un juego. Con reservaId el motivo es RESERVA (lo crea el flujo de pedidos); sin él, MANUAL.
     * @throws ConflictoException (409) si ese día ya estaba ocupado
     */
    @Transactional
    public BloqueoFecha bloquear(String juegoId, LocalDate fecha, Integer reservaId) {
        buscar(juegoId);
        reglasBloqueo.exigirLibre(bloqueos.listarDeJuegoYFecha(juegoId, fecha), fecha);
        return bloqueos.guardar(new BloqueoFecha(juegoId, fecha, reglasBloqueo.motivoPara(reservaId), reservaId));
    }

    /** Quita todos los bloqueos de un pedido (p. ej. al cancelarlo). Si no había, no pasa nada. */
    @Transactional
    public void liberar(Integer reservaId) {
        bloqueos.eliminar(bloqueos.listarDeReserva(reservaId));
    }

    /** Quita el bloqueo manual de un juego en una fecha. @throws RecursoNoEncontradoException si no había uno */
    @Transactional
    public void desbloquearFecha(String juegoId, LocalDate fecha) {
        bloqueos.eliminar(reglasBloqueo.quitablesAMano(bloqueos.listarDeJuegoYFecha(juegoId, fecha), juegoId, fecha));
    }

    private Juego buscar(String id) {
        return juegos.buscarPorId(id).orElseThrow(() -> new RecursoNoEncontradoException("No existe un juego con id " + id));
    }
}
