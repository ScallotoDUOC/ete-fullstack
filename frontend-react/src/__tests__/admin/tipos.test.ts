import { describe, expect, it } from "vitest";
import { filaDeManual, filaDePedido, ocupa } from "../../admin/tipos";
import { manual, pedido, pedidoConPago } from "../fixtures";

describe("ocupa", () => {
  it("una reserva pendiente o confirmada ocupa el juego", () => {
    expect(ocupa("pendiente")).toBe(true);
    expect(ocupa("confirmada")).toBe(true);
  });
  it("una completada o cancelada no lo ocupa", () => {
    expect(ocupa("completada")).toBe(false);
    expect(ocupa("cancelada")).toBe(false);
  });
});

describe("filaDePedido", () => {
  const hoy = "2026-03-01";

  it("un pedido en borrador no aparece en el listado", () => {
    expect(filaDePedido(pedidoConPago({ pedido: pedido({ estado: "BORRADOR" }) }), hoy)).toBeNull();
  });
  it("un pedido sin ítems tampoco aparece", () => {
    expect(filaDePedido(pedidoConPago({ pedido: pedido({ items: [] }) }), hoy)).toBeNull();
  });
  it("PENDIENTE queda pendiente y CANCELADO queda cancelada", () => {
    expect(filaDePedido(pedidoConPago({ pedido: pedido({ estado: "PENDIENTE" }) }), hoy)?.estado).toBe("pendiente");
    expect(filaDePedido(pedidoConPago({ pedido: pedido({ estado: "CANCELADO" }) }), hoy)?.estado).toBe("cancelada");
  });
  it("CONFIRMADO con fecha futura queda confirmada", () => {
    expect(filaDePedido(pedidoConPago(), hoy)?.estado).toBe("confirmada");
  });
  it("CONFIRMADO cuya última fecha ya pasó queda completada", () => {
    expect(filaDePedido(pedidoConPago(), "2026-04-01")?.estado).toBe("completada");
  });
  it("usa la fecha más temprana del pedido y todos sus juegos", () => {
    const p = pedido({
      items: [
        { juegoId: "j2", fechaEvento: "2026-05-10", horas: 2, precioHora: 100, subtotal: 200, estado: "ACTIVO" },
        { juegoId: "j1", fechaEvento: "2026-04-02", horas: 2, precioHora: 100, subtotal: 200, estado: "ACTIVO" }
      ]
    });
    const f = filaDePedido(pedidoConPago({ pedido: p }), hoy)!;
    expect(f.fecha).toBe("2026-04-02");
    expect(f.juegoIds).toEqual(["j2", "j1"]);
  });
  it("muestra el nombre del usuario si se conoce y, si no, su número", () => {
    expect(filaDePedido(pedidoConPago(), hoy, { nombre: "Ana", rut: "1-9", telefono: "911111111" })?.cliente).toBe("Ana");
    expect(filaDePedido(pedidoConPago(), hoy)?.cliente).toBe("Cliente #3");
  });
  it("usa el código del pedido o #id si no tiene código", () => {
    expect(filaDePedido(pedidoConPago(), hoy)?.codigo).toBe("JY-P0007");
    expect(filaDePedido(pedidoConPago({ pedido: pedido({ codigo: null }) }), hoy)?.codigo).toBe("#7");
  });
  it("la clave de fila es única por pedido", () => {
    expect(filaDePedido(pedidoConPago(), hoy)?.key).toBe("p7");
  });
});

describe("filaDeManual", () => {
  it("convierte una reserva manual en fila con origen manual", () => {
    const f = filaDeManual(manual());
    expect(f).toMatchObject({ key: "mm-1", origen: "manual", cliente: "Pedro Soto", juegoIds: ["j1"], total: 45000, estado: "pendiente", rut: "" });
  });
  it("conserva el RUT cuando existe", () => {
    expect(filaDeManual(manual({ rut: "12345678-5" })).rut).toBe("12345678-5");
  });
});
