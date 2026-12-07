import { API_URLS, apiFetch } from "./http";
import type { ApiEntrega, ApiPedido } from "./tipos";

const base = () => `${API_URLS.pedidos}/pedidos`;

/** Servicio Pedidos: carrito (BORRADOR), confirmación y ciclo de vida de la reserva. */
export const apiPedidos = {
  crear: (usuarioId: number) => apiFetch<ApiPedido>(`${base()}?usuarioId=${usuarioId}`, { method: "POST" }),
  obtener: (id: number) => apiFetch<ApiPedido>(`${base()}/${id}`),
  // el precio por hora lo fija el servidor con el Catálogo: el cliente solo dice qué juego, qué día y cuántas horas
  agregarItem: (id: number, item: { juegoId: string; fechaEvento: string; horas: number }) =>
    apiFetch<ApiPedido>(`${base()}/${id}/items`, { method: "POST", body: JSON.stringify(item) }),
  confirmar: (id: number, entrega: ApiEntrega) =>
    apiFetch<ApiPedido>(`${base()}/${id}/confirmar`, { method: "PUT", body: JSON.stringify(entrega) }),
  /**
   * Pide el "token de cobro": un permiso firmado por Pedidos, de un solo uso y de vida corta, que dice cuánto cuesta
   * este pedido y de quién es. Pagos lo exige para iniciar el pago (así el monto no lo decide el navegador).
   */
  tokenCobro: (id: number) =>
    apiFetch<{ tokenCobro: string }>(`${base()}/${id}/token-cobro`, { method: "POST" }).then(r => r.tokenCobro),
  pagado: (id: number) => apiFetch<ApiPedido>(`${base()}/${id}/pagado`, { method: "PUT" }),
  cancelar: (id: number) => apiFetch<ApiPedido>(`${base()}/${id}/cancelar`, { method: "PUT" }),
  listarPorUsuario: (usuarioId: number) => apiFetch<ApiPedido[]>(`${base()}?usuarioId=${usuarioId}`)
};
