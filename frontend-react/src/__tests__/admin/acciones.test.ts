import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../../api/api", () => ({
  apiCatalogo: { listarTodos: vi.fn(), bloquear: vi.fn(), liberar: vi.fn() },
  apiPedidos: { cancelar: vi.fn(), pagado: vi.fn(), obtener: vi.fn() },
  apiPagos: { reembolsar: vi.fn(), confirmar: vi.fn(), registrarComprobante: vi.fn(), estadoDePedido: vi.fn() }
}));

import { apiCatalogo, apiPagos, apiPedidos } from "../../api/api";
import { cambiarEstadoManual, cancelarPedido, cargarPedidos, confirmarPago, crearReservaManual, eliminarManual, motivoOcupado, reembolsarPago } from "../../admin/acciones";
import { fila, juego, manual, pedido, pedidoConPago } from "../fixtures";

// vi.mocked para tipar los mocks
const cat = vi.mocked(apiCatalogo), ped = vi.mocked(apiPedidos), pag = vi.mocked(apiPagos);

beforeEach(() => { vi.clearAllMocks(); });

describe("motivoOcupado", () => {
  it("un juego libre devuelve null", () => {
    expect(motivoOcupado(juego(), "2026-03-15", [])).toBeNull();
  });
  it("un bloqueo en el catálogo lo marca ocupado", () => {
    const j = juego({ bloqueos: [{ juegoId: "j1", fecha: "2026-03-15", motivo: "", reservaId: null }] });
    expect(motivoOcupado(j, "2026-03-15", [])).toContain("ya está ocupado");
  });
  it("una reserva activa del mismo juego y fecha lo marca ocupado", () => {
    expect(motivoOcupado(juego(), "2026-03-15", [fila({ estado: "pendiente" })])).toContain("ya tiene una reserva");
  });
  it("una reserva cancelada o completada no bloquea", () => {
    expect(motivoOcupado(juego(), "2026-03-15", [fila({ estado: "cancelada" })])).toBeNull();
    expect(motivoOcupado(juego(), "2026-03-15", [fila({ estado: "completada" })])).toBeNull();
  });
  it("puede ignorar la fila que se está editando", () => {
    expect(motivoOcupado(juego(), "2026-03-15", [fila({ key: "mX" })], "mX")).toBeNull();
  });
  it("otro juego u otra fecha no chocan", () => {
    expect(motivoOcupado(juego(), "2026-03-16", [fila()])).toBeNull();
    expect(motivoOcupado(juego({ id: "j2" }), "2026-03-15", [fila()])).toBeNull();
  });
});

describe("crearReservaManual", () => {
  const datos = { cliente: "Pedro", telefono: "987654321", juegoId: "j1", fecha: "2026-03-20", horas: 3 };

  it("bloquea la fecha en el catálogo y calcula el total con el precio por hora", async () => {
    cat.listarTodos.mockResolvedValue([juego({ precioJornada: 90000 })]);
    cat.bloquear.mockResolvedValue({ juegoId: "j1", fecha: "2026-03-20", motivo: "", reservaId: 1 });
    const r = await crearReservaManual(datos, []);
    expect(cat.bloquear).toHaveBeenCalledWith("j1", "2026-03-20", r.bloqueoId);
    expect(r).toMatchObject({ estado: "pendiente", total: 45000, horas: 3, cliente: "Pedro" });
    expect(r.codigo).toMatch(/^JY-/);
  });
  it("rechaza un juego inexistente o inactivo", async () => {
    cat.listarTodos.mockResolvedValue([juego({ activo: false })]);
    await expect(crearReservaManual(datos, [])).rejects.toThrow("no está disponible");
    cat.listarTodos.mockResolvedValue([]);
    await expect(crearReservaManual(datos, [])).rejects.toThrow("no está disponible");
  });
  it("rechaza horas fuera de 1 a 6", async () => {
    cat.listarTodos.mockResolvedValue([juego()]);
    await expect(crearReservaManual({ ...datos, horas: 0 }, [])).rejects.toThrow("entre 1 y 6");
    await expect(crearReservaManual({ ...datos, horas: 7 }, [])).rejects.toThrow("entre 1 y 6");
    expect(cat.bloquear).not.toHaveBeenCalled();
  });
  it("no crea nada si la fecha ya está ocupada", async () => {
    cat.listarTodos.mockResolvedValue([juego()]);
    await expect(crearReservaManual(datos, [fila({ fecha: "2026-03-20", estado: "confirmada" })])).rejects.toThrow("ya tiene una reserva");
    expect(cat.bloquear).not.toHaveBeenCalled();
  });
});

describe("cambiarEstadoManual", () => {
  it("pasar de cancelada a pendiente vuelve a bloquear la fecha", async () => {
    const r = manual({ estado: "cancelada" });
    const nueva = await cambiarEstadoManual(r, "pendiente", [juego()], []);
    expect(cat.bloquear).toHaveBeenCalledWith("j1", r.fecha, r.bloqueoId);
    expect(nueva.estado).toBe("pendiente");
  });
  it("no reactiva si ya hay otra reserva ese día", async () => {
    const r = manual({ estado: "cancelada" });
    await expect(cambiarEstadoManual(r, "pendiente", [juego()], [fila({ fecha: r.fecha, estado: "confirmada" })])).rejects.toThrow("ya tiene una reserva");
    expect(cat.bloquear).not.toHaveBeenCalled();
  });
  it("cancelar una reserva activa libera la fecha", async () => {
    const r = manual({ estado: "pendiente" });
    const nueva = await cambiarEstadoManual(r, "cancelada", [juego()], []);
    expect(cat.liberar).toHaveBeenCalledWith(r.bloqueoId);
    expect(nueva.estado).toBe("cancelada");
  });
  it("pendiente a confirmada no toca el catálogo", async () => {
    await cambiarEstadoManual(manual({ estado: "pendiente" }), "confirmada", [juego()], []);
    expect(cat.bloquear).not.toHaveBeenCalled();
    expect(cat.liberar).not.toHaveBeenCalled();
  });
  it("falla si el juego de la reserva ya no existe", async () => {
    await expect(cambiarEstadoManual(manual({ estado: "cancelada" }), "pendiente", [], [])).rejects.toThrow("ya no existe");
  });
});

describe("eliminarManual", () => {
  it("libera la fecha solo si la reserva estaba activa", async () => {
    await eliminarManual(manual({ estado: "confirmada" }));
    expect(cat.liberar).toHaveBeenCalledTimes(1);
    await eliminarManual(manual({ estado: "cancelada" }));
    expect(cat.liberar).toHaveBeenCalledTimes(1);
  });
});

describe("cancelarPedido", () => {
  it("cancela el pedido, libera sus bloqueos y reembolsa un pago aprobado", async () => {
    await cancelarPedido(pedidoConPago());
    expect(ped.cancelar).toHaveBeenCalledWith(7);
    expect(cat.liberar).toHaveBeenCalledWith(7);
    expect(pag.reembolsar).toHaveBeenCalledWith(11);
  });
  it("no reembolsa si el pago no estaba aprobado o no existe", async () => {
    await cancelarPedido(pedidoConPago({ pagoEstado: "PENDIENTE" }));
    await cancelarPedido(pedidoConPago({ pagoId: null, pagoEstado: null }));
    expect(pag.reembolsar).not.toHaveBeenCalled();
  });
  it("sigue aunque el pedido no tuviera bloqueos que liberar", async () => {
    cat.liberar.mockRejectedValueOnce(new Error("sin bloqueos"));
    await expect(cancelarPedido(pedidoConPago({ pagoEstado: "PENDIENTE" }))).resolves.toBeUndefined();
  });
});

describe("confirmarPago y reembolsarPago", () => {
  it("confirmar aprueba el pago y luego pasa el pedido a confirmado, en ese orden", async () => {
    const orden: string[] = [];
    pag.confirmar.mockImplementation(async () => { orden.push("pago"); return {} as never; });
    ped.pagado.mockImplementation(async () => { orden.push("pedido"); return {} as never; });
    await confirmarPago(pedidoConPago({ pagoEstado: "PENDIENTE" }));
    expect(orden).toEqual(["pago", "pedido"]);
  });
  it("registra el comprobante primero si el admin lo corrigió", async () => {
    await confirmarPago(pedidoConPago(), { banco: "Banco Estado", numeroOperacion: "123" });
    expect(pag.registrarComprobante).toHaveBeenCalledWith(11, { banco: "Banco Estado", numeroOperacion: "123" });
  });
  it("sin pago registrado no confirma ni reembolsa", async () => {
    const sinPago = pedidoConPago({ pagoId: null, pagoEstado: null });
    await expect(confirmarPago(sinPago)).rejects.toThrow("no tiene un pago");
    await expect(reembolsarPago(sinPago)).rejects.toThrow("no tiene un pago");
    expect(ped.pagado).not.toHaveBeenCalled();
  });
  it("reembolsar llama al servicio de pagos con el id del pago", async () => {
    await reembolsarPago(pedidoConPago());
    expect(pag.reembolsar).toHaveBeenCalledWith(11);
  });
});

describe("cargarPedidos", () => {
  it("recorre los ids hasta encontrar 4 seguidos que no existen", async () => {
    ped.obtener.mockImplementation(async (id: number) => {
      if (id <= 2) return pedido({ id });
      throw new Error("Error 404");
    });
    pag.estadoDePedido.mockResolvedValue({ pedidoId: 1, estado: "APROBADO", pagoId: 5 });
    const res = await cargarPedidos();
    expect(res.map(r => r.pedido.id)).toEqual([1, 2]);
    expect(ped.obtener).toHaveBeenCalledTimes(6); // 1, 2 y 4 intentos fallidos
  });
  it("no pide el pago de un pedido en borrador", async () => {
    ped.obtener.mockImplementation(async (id: number) => {
      if (id === 1) return pedido({ id, estado: "BORRADOR" });
      throw new Error("Error 404");
    });
    const res = await cargarPedidos();
    expect(pag.estadoDePedido).not.toHaveBeenCalled();
    expect(res[0]).toMatchObject({ pagoId: null, pagoEstado: null });
  });
  it("un pedido sin pago se lista igual", async () => {
    ped.obtener.mockImplementation(async (id: number) => {
      if (id === 1) return pedido({ id });
      throw new Error("Error 404");
    });
    pag.estadoDePedido.mockRejectedValue(new Error("Error 404"));
    const res = await cargarPedidos();
    expect(res[0]).toMatchObject({ pagoId: null, pagoEstado: null });
  });
  it("si no hay conexión con el servidor, propaga el error en vez de dar una lista vacía", async () => {
    ped.obtener.mockRejectedValue(new Error("No se pudo conectar con el servidor."));
    await expect(cargarPedidos()).rejects.toThrow("No se pudo conectar");
  });
});
