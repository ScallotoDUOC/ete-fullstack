// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../../api/api", async importOriginal => {
  const original = await importOriginal<typeof import("../../api/api")>();
  return {
    ...original,
    apiCatalogo: { listar: vi.fn(), bloquear: vi.fn(), liberar: vi.fn() },
    apiPedidos: { obtener: vi.fn(), confirmar: vi.fn(), tokenCobro: vi.fn() },
    apiPagos: { iniciar: vi.fn() }
  };
});

import { apiCatalogo, apiPagos, apiPedidos } from "../../api/api";
import type { ApiPedido } from "../../api/api";
import { AuthProvider } from "../../context/Auth";
import { ToastProvider } from "../../context/Toast";
import DetalleCompra from "../../pages/DetalleCompra";

const catalogo = vi.mocked(apiCatalogo);
const pedidos = vi.mocked(apiPedidos);
const pagos = vi.mocked(apiPagos);

const borrador: ApiPedido = {
  id: 7, codigo: null, usuarioId: 3, estado: "BORRADOR", subtotal: 30000, transporte: 0, descuento: 0, total: 30000, comuna: null,
  items: [{ juegoId: "j1", fechaEvento: "2030-03-15", horas: 2, precioHora: 15000, subtotal: 30000, estado: "ACTIVO" }]
};
const confirmado: ApiPedido = { ...borrador, estado: "PENDIENTE_PAGO", codigo: "PED-ABC12345" };

function montar() {
  localStorage.setItem("juegaya_sesion", JSON.stringify({ nombre: "Ana Pérez", email: "a@x.cl", token: "JWT", usuarioId: 3, rol: "CLIENTE", telefono: "912345678", direccion: "Calle 1 100" }));
  return render(
    <MemoryRouter initialEntries={["/detalle-compra?pedido=7&comuna=Maipu"]}>
      <AuthProvider><ToastProvider><DetalleCompra /></ToastProvider></AuthProvider>
    </MemoryRouter>);
}

beforeEach(() => {
  vi.clearAllMocks();
  localStorage.clear();
  pedidos.obtener.mockResolvedValue(borrador);
  catalogo.listar.mockResolvedValue([]);
  catalogo.bloquear.mockResolvedValue({ juegoId: "j1", fecha: "2030-03-15", motivo: "RESERVA", reservaId: 7 });
  pedidos.confirmar.mockResolvedValue(confirmado);
  pedidos.tokenCobro.mockResolvedValue("TOKEN-COBRO");
  pagos.iniciar.mockResolvedValue({ id: 11, pedidoId: 7, usuarioId: 3, montoTotal: 30000, metodo: "TRANSFERENCIA", estado: "PENDIENTE", referenciaExterna: null });
});
afterEach(cleanup);

const botonConfirmar = () => screen.findByRole("button", { name: "Confirmar reserva" });

describe("DetalleCompra: confirmar la reserva", () => {
  it("bloquea las fechas, confirma el pedido, pide el token de cobro y recién entonces inicia el pago", async () => {
    montar();
    fireEvent.click(await botonConfirmar());
    await waitFor(() => expect(pagos.iniciar).toHaveBeenCalled());

    expect(catalogo.bloquear).toHaveBeenCalledWith("j1", "2030-03-15", 7);
    expect(pedidos.confirmar).toHaveBeenCalledWith(7, expect.objectContaining({ nombre: "Ana Pérez", direccion: "Calle 1 100, Maipu" }));
    expect(pedidos.tokenCobro).toHaveBeenCalledWith(7);
    // el pago se inicia con el token firmado y el método, nunca con un monto escrito por el navegador
    expect(pagos.iniciar).toHaveBeenCalledWith(7, "TOKEN-COBRO", "TRANSFERENCIA");
    expect(pedidos.tokenCobro.mock.invocationCallOrder[0]).toBeGreaterThan(pedidos.confirmar.mock.invocationCallOrder[0]);
    expect(pagos.iniciar.mock.invocationCallOrder[0]).toBeGreaterThan(pedidos.tokenCobro.mock.invocationCallOrder[0]);
  });

  it("el método elegido (tarjeta) viaja en el pago", async () => {
    montar();
    fireEvent.click(await screen.findByLabelText("Tarjeta de crédito o débito"));
    fireEvent.click(await botonConfirmar());
    await waitFor(() => expect(pagos.iniciar).toHaveBeenCalledWith(7, "TOKEN-COBRO", "TARJETA"));
  });

  it("si la fecha ya estaba ocupada (409) no se confirma nada y se liberan los bloqueos ya hechos", async () => {
    catalogo.bloquear.mockRejectedValue(new Error("El juego ya está ocupado el 2030-03-15"));
    montar();
    fireEvent.click(await botonConfirmar());
    expect(await screen.findByText(/ya está ocupado.*Elige otra fecha/)).toBeTruthy();
    expect(pedidos.confirmar).not.toHaveBeenCalled();
    expect(pagos.iniciar).not.toHaveBeenCalled();
  });

  it("si falla el token de cobro o el pago, se liberan las fechas bloqueadas", async () => {
    pedidos.tokenCobro.mockRejectedValue(new Error("El pedido no está pendiente de pago"));
    catalogo.liberar.mockResolvedValue(undefined);
    montar();
    fireEvent.click(await botonConfirmar());
    expect(await screen.findByText(/no está pendiente de pago/)).toBeTruthy();
    expect(catalogo.liberar).toHaveBeenCalledWith(7);
    expect(pagos.iniciar).not.toHaveBeenCalled();
  });

  it("un pedido que ya no es borrador no se puede confirmar otra vez", async () => {
    pedidos.obtener.mockResolvedValue(confirmado);
    montar();
    const boton = await screen.findByRole("button", { name: /enviada \(PENDIENTE_PAGO\)/ });
    expect((boton as HTMLButtonElement).disabled).toBe(true);
  });
});
