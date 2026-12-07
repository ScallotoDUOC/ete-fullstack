// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { apiCatalogo, apiFetch, apiPagos, apiPedidos, apiUsuarios, EVENTO_SESION_EXPIRADA } from "../../api/api";
import { respuesta } from "../fixtures";

const fetchMock = vi.fn();
const cabeceras = (llamada = 0) => (fetchMock.mock.calls[llamada][1] as RequestInit).headers as Record<string, string>;
const opciones = (llamada = 0) => fetchMock.mock.calls[llamada][1] as RequestInit;
const urlDe = (llamada = 0) => String(fetchMock.mock.calls[llamada][0]);

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  localStorage.clear();
});
afterEach(() => vi.unstubAllGlobals());

describe("apiFetch: token JWT", () => {
  it("envía el token recibido como Authorization: Bearer", async () => {
    fetchMock.mockResolvedValue(respuesta(200, {}));
    await apiFetch("/x", {}, "TOKEN-A");
    expect(cabeceras().Authorization).toBe("Bearer TOKEN-A");
  });
  it("si no recibe token, usa el de la sesión guardada", async () => {
    localStorage.setItem("juegaya_sesion", JSON.stringify({ token: "TOKEN-GUARDADO" }));
    fetchMock.mockResolvedValue(respuesta(200, {}));
    await apiFetch("/x");
    expect(cabeceras().Authorization).toBe("Bearer TOKEN-GUARDADO");
  });
  it("sin token ni sesión no manda Authorization", async () => {
    fetchMock.mockResolvedValue(respuesta(200, {}));
    await apiFetch("/x");
    expect(cabeceras().Authorization).toBeUndefined();
  });
  it("una sesión guardada con JSON roto se ignora sin fallar", async () => {
    localStorage.setItem("juegaya_sesion", "{no es json");
    fetchMock.mockResolvedValue(respuesta(200, {}));
    await expect(apiFetch("/x")).resolves.toBeDefined();
    expect(cabeceras().Authorization).toBeUndefined();
  });
  it("pone Content-Type JSON solo cuando hay cuerpo", async () => {
    fetchMock.mockImplementation(async () => respuesta(200, {}));
    await apiFetch("/x", { method: "POST", body: "{}" });
    await apiFetch("/x");
    expect(cabeceras(0)["Content-Type"]).toBe("application/json");
    expect(cabeceras(1)["Content-Type"]).toBeUndefined();
  });
});

describe("apiFetch: respuestas y errores", () => {
  it("devuelve el JSON de una respuesta correcta", async () => {
    fetchMock.mockResolvedValue(respuesta(200, { id: 5 }));
    await expect(apiFetch("/x")).resolves.toEqual({ id: 5 });
  });
  it("una respuesta 204 devuelve undefined", async () => {
    fetchMock.mockResolvedValue(respuesta(204));
    await expect(apiFetch("/x")).resolves.toBeUndefined();
  });
  it("si no hay conexión lanza un mensaje comprensible", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    await expect(apiFetch("/x")).rejects.toThrow("No se pudo conectar con el servidor");
  });
  it("usa el campo 'mensaje' del servidor", async () => {
    fetchMock.mockResolvedValue(respuesta(409, { mensaje: "Ese juego ya está reservado" }));
    await expect(apiFetch("/x")).rejects.toThrow("Ese juego ya está reservado");
  });
  it("une los errores de validación por campo", async () => {
    fetchMock.mockResolvedValue(respuesta(400, { errores: { nombre: "Nombre inválido", email: "Correo inválido" } }));
    await expect(apiFetch("/x")).rejects.toThrow("Nombre inválido. Correo inválido");
  });
  it("si la respuesta de error no trae JSON, deja el código HTTP", async () => {
    fetchMock.mockResolvedValue(new Response("<html>", { status: 500 }));
    await expect(apiFetch("/x")).rejects.toThrow("Error 500");
  });
  it("un 403 se muestra como error sin cerrar la sesión", async () => {
    const aviso = vi.fn();
    window.addEventListener(EVENTO_SESION_EXPIRADA, aviso);
    fetchMock.mockResolvedValue(respuesta(403, { mensaje: "No puedes ver este pedido" }));
    await expect(apiFetch("/x", {}, "T")).rejects.toThrow("No puedes ver este pedido");
    expect(aviso).not.toHaveBeenCalled();
    window.removeEventListener(EVENTO_SESION_EXPIRADA, aviso);
  });

  describe("401 (token vencido o alterado)", () => {
    it("con token enviado avisa para cerrar la sesión local", async () => {
      const aviso = vi.fn();
      window.addEventListener(EVENTO_SESION_EXPIRADA, aviso);
      fetchMock.mockResolvedValue(respuesta(401, { mensaje: "Token expirado" }));
      await expect(apiFetch("/x", {}, "T-VENCIDO")).rejects.toThrow("Token expirado");
      expect(aviso).toHaveBeenCalledTimes(1);
      window.removeEventListener(EVENTO_SESION_EXPIRADA, aviso);
    });
    it("sin token (por ejemplo, un login fallido) no cierra ninguna sesión", async () => {
      const aviso = vi.fn();
      window.addEventListener(EVENTO_SESION_EXPIRADA, aviso);
      fetchMock.mockResolvedValue(respuesta(401, { mensaje: "Credenciales incorrectas" }));
      await expect(apiFetch("/x")).rejects.toThrow("Credenciales incorrectas");
      expect(aviso).not.toHaveBeenCalled();
      window.removeEventListener(EVENTO_SESION_EXPIRADA, aviso);
    });
  });
});

describe("rutas de los microservicios", () => {
  beforeEach(() => fetchMock.mockImplementation(async () => respuesta(200, {})));

  it("login envía email y contraseña por POST", async () => {
    await apiUsuarios.login("ana@correo.cl", "secreta");
    expect(urlDe()).toMatch(/\/api\/auth\/login$/);
    expect(opciones().method).toBe("POST");
    expect(JSON.parse(opciones().body as string)).toEqual({ email: "ana@correo.cl", password: "secreta" });
  });
  it("las rutas con un id codifican los caracteres especiales", async () => {
    await apiCatalogo.obtener("castillo inflable/1");
    expect(urlDe()).toMatch(/\/api\/catalogo\/castillo%20inflable%2F1$/);
  });
  it("bloquear sin reservaId es un bloqueo manual y con reservaId queda ligado a la reserva", async () => {
    await apiCatalogo.bloquear("j1", "2026-03-15");
    await apiCatalogo.bloquear("j1", "2026-03-15", 42);
    expect(urlDe(0)).toMatch(/\/bloqueos\?fecha=2026-03-15$/);
    expect(urlDe(1)).toMatch(/\/bloqueos\?fecha=2026-03-15&reservaId=42$/);
  });
  it("listarTodos pide también los juegos inactivos", async () => {
    await apiCatalogo.listarTodos();
    expect(urlDe()).toContain("incluirInactivos=true");
  });
  it("los pedidos se listan por usuario", async () => {
    await apiPedidos.listarPorUsuario(3);
    expect(urlDe()).toMatch(/\/pedidos\?usuarioId=3$/);
  });
});

describe("token de cobro", () => {
  it("apiPedidos.tokenCobro pide el token a Pedidos y devuelve solo el texto del token", async () => {
    fetchMock.mockResolvedValue(respuesta(200, { tokenCobro: "eyJ.cobro.firma" }));
    await expect(apiPedidos.tokenCobro(7)).resolves.toBe("eyJ.cobro.firma");
    expect(urlDe()).toMatch(/\/pedidos\/7\/token-cobro$/);
    expect(opciones().method).toBe("POST");
  });
  it("si el pedido no se puede pagar, el error del servidor llega al usuario", async () => {
    fetchMock.mockResolvedValue(respuesta(409, { mensaje: "El pedido no está pendiente de pago" }));
    await expect(apiPedidos.tokenCobro(7)).rejects.toThrow("no está pendiente");
  });
  it("apiPagos.iniciar manda pedido, token y método, y NO el monto ni el usuario", async () => {
    await apiPagos.iniciar(7, "TOKEN-COBRO", "TRANSFERENCIA").catch(() => {});
    const cuerpo = JSON.parse(opciones().body as string);
    expect(cuerpo).toEqual({ pedidoId: 7, tokenCobro: "TOKEN-COBRO", metodo: "TRANSFERENCIA" });
    expect(cuerpo).not.toHaveProperty("montoTotal");
    expect(cuerpo).not.toHaveProperty("usuarioId");
  });
});

describe("pedidos: el precio no lo decide el navegador", () => {
  it("agregarItem envía juego, fecha y horas, sin precioHora", async () => {
    fetchMock.mockResolvedValue(respuesta(200, {}));
    await apiPedidos.agregarItem(7, { juegoId: "j1", fechaEvento: "2030-03-15", horas: 2 });
    expect(urlDe()).toMatch(/\/pedidos\/7\/items$/);
    expect(JSON.parse(opciones().body as string)).toEqual({ juegoId: "j1", fechaEvento: "2030-03-15", horas: 2 });
  });
});
