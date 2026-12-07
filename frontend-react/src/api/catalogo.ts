import { API_URLS, apiFetch } from "./http";
import type { ApiBloqueo, ApiJuego, ApiJuegoDatos, ApiResena } from "./tipos";

const base = () => `${API_URLS.catalogo}/api/catalogo`;

/** Servicio Catálogo: juegos, reseñas y bloqueos de fecha. */
export const apiCatalogo = {
  listar: () => apiFetch<ApiJuego[]>(base()),
  /** Solo administrador: incluye los juegos ocultos (para poder volver a mostrarlos). */
  listarTodos: () => apiFetch<ApiJuego[]>(`${base()}?incluirInactivos=true`),
  obtener: (id: string) => apiFetch<ApiJuego>(`${base()}/${encodeURIComponent(id)}`),
  disponibles: (fechaISO: string) => apiFetch<ApiJuego[]>(`${base()}/disponibles?fecha=${encodeURIComponent(fechaISO)}`),
  crear: (d: ApiJuegoDatos) => apiFetch<ApiJuego>(base(), { method: "POST", body: JSON.stringify(d) }),
  editar: (id: string, d: ApiJuegoDatos) => apiFetch<ApiJuego>(`${base()}/${encodeURIComponent(id)}`, { method: "PUT", body: JSON.stringify(d) }),
  eliminar: (id: string) => apiFetch<void>(`${base()}/${encodeURIComponent(id)}`, { method: "DELETE" }),
  // sin reservaId el bloqueo queda como MANUAL (lo hace el administrador); con reservaId queda ligado a esa reserva
  bloquear: (id: string, fechaISO: string, reservaId?: number) =>
    apiFetch<ApiBloqueo>(`${base()}/${encodeURIComponent(id)}/bloqueos?fecha=${encodeURIComponent(fechaISO)}${reservaId !== undefined ? `&reservaId=${reservaId}` : ""}`, { method: "POST" }),
  // quita los bloqueos manuales (no los de reserva) de un juego en una fecha
  desbloquear: (id: string, fechaISO: string) =>
    apiFetch<void>(`${base()}/${encodeURIComponent(id)}/bloqueos?fecha=${encodeURIComponent(fechaISO)}`, { method: "DELETE" }),
  // el servidor firma la reseña con el usuario del token: usuarioId se envía solo por compatibilidad
  resenar: (juegoId: string, r: { usuarioId: number; autor: string; estrellas: number; comentario: string }) =>
    apiFetch<ApiResena>(`${base()}/${encodeURIComponent(juegoId)}/resenas`, { method: "POST", body: JSON.stringify(r) }),
  liberar: (reservaId: number) => apiFetch<void>(`${base()}/bloqueos/reserva/${reservaId}`, { method: "DELETE" })
};
