import { API_URLS, apiFetch } from "./http";
import type { ApiComprobante, ApiEstadoPago, ApiPago, MetodoPago } from "./tipos";

const base = () => `${API_URLS.pagos}/pagos`;

/** Servicio Pagos: pago de un pedido, comprobante de transferencia y confirmación/reembolso del administrador. */
export const apiPagos = {
  /** El monto y el dueño salen del tokenCobro que firmó Pedidos (ver apiPedidos.tokenCobro), no del navegador. */
  iniciar: (pedidoId: number, tokenCobro: string, metodo: MetodoPago) =>
    apiFetch<ApiPago>(base(), { method: "POST", body: JSON.stringify({ pedidoId, tokenCobro, metodo }) }),
  detalleDePedido: (pedidoId: number) => apiFetch<ApiPago>(`${base()}/pedido/${pedidoId}`),
  registrarComprobante: (pagoId: number, c: { banco: string; numeroOperacion: string; archivoUrl?: string }) =>
    apiFetch<ApiComprobante>(`${base()}/${pagoId}/comprobante`, { method: "POST", body: JSON.stringify(c) }),
  confirmar: (pagoId: number) => apiFetch<ApiPago>(`${base()}/${pagoId}/confirmar`, { method: "PUT" }),
  reembolsar: (pagoId: number) => apiFetch<ApiPago>(`${base()}/${pagoId}/reembolsar`, { method: "PUT" }),
  estadoDePedido: (pedidoId: number) => apiFetch<ApiEstadoPago>(`${base()}/pedido/${pedidoId}/estado`)
};
