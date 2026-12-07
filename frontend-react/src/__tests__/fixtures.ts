import type { ApiJuego, ApiPedido } from "../api/api";
import type { FilaReserva, PedidoConPago, ReservaManual } from "../admin/tipos";

export const juego = (o: Partial<ApiJuego> = {}): ApiJuego => ({
  id: "j1", nombre: "Castillo Inflable", categoria: "INFLABLE", precioJornada: 90000,
  descripcion: null, imagenUrl: null, capacidad: null, activo: true, resenas: [], bloqueos: [], ...o
});

export const fila = (o: Partial<FilaReserva> = {}): FilaReserva => ({
  key: "p1", origen: "cliente", codigo: "JY-AAAAA", cliente: "María Pérez", rut: "12345678-5", telefono: "912345678",
  juegoIds: ["j1"], fecha: "2026-03-15", total: 90000, estado: "confirmada", ...o
});

export const manual = (o: Partial<ReservaManual> = {}): ReservaManual => ({
  id: "m-1", codigo: "JY-MANUA", cliente: "Pedro Soto", telefono: "987654321", juegoId: "j1",
  fecha: "2026-03-20", horas: 3, total: 45000, estado: "pendiente", bloqueoId: 1_000_000_001, ...o
});

export const pedido = (o: Partial<ApiPedido> = {}): ApiPedido => ({
  id: 7, codigo: "JY-P0007", usuarioId: 3, estado: "CONFIRMADO", subtotal: 90000, transporte: 5000, descuento: 0, total: 95000,
  comuna: "Concepcion",
  items: [{ juegoId: "j1", fechaEvento: "2026-03-15", horas: 6, precioHora: 15000, subtotal: 90000, estado: "ACTIVO" }], ...o
});

export const pedidoConPago = (o: Partial<PedidoConPago> = {}): PedidoConPago => ({
  pedido: pedido(), pagoId: 11, pagoEstado: "APROBADO", ...o
});

/** Respuesta falsa de fetch con cuerpo JSON. */
export const respuesta = (status: number, cuerpo?: unknown): Response =>
  new Response(status === 204 || cuerpo === undefined ? null : JSON.stringify(cuerpo), { status, headers: { "Content-Type": "application/json" } });
