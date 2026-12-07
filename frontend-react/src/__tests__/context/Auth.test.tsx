// @vitest-environment jsdom
import { act, cleanup, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../../api/api", async importOriginal => {
  const original = await importOriginal<typeof import("../../api/api")>();
  return { ...original, apiUsuarios: { login: vi.fn(), logout: vi.fn(), yo: vi.fn(), actualizarPerfil: vi.fn() } };
});

import { apiUsuarios, EVENTO_SESION_EXPIRADA } from "../../api/api";
import type { ApiUsuario } from "../../api/api";
import { AuthProvider, useAuth } from "../../context/Auth";

const usuarios = vi.mocked(apiUsuarios);
const usuario: ApiUsuario = { id: 3, nombre: "Ana", email: "ana@correo.cl", rut: "12345678-5", telefono: null, direccion: null, rol: "CLIENTE", fechaRegistro: "2026-01-01" };

let auth!: ReturnType<typeof useAuth>;
function Espia() { auth = useAuth(); return <p>{auth.sesion ? `con sesión: ${auth.sesion.nombre}` : "sin sesión"}</p>; }
const montar = () => render(<AuthProvider><Espia /></AuthProvider>);

beforeEach(() => { vi.clearAllMocks(); localStorage.clear(); });
afterEach(cleanup);

describe("AuthProvider", () => {
  it("sin sesión guardada parte sin sesión", () => {
    montar();
    expect(screen.getByText("sin sesión")).toBeTruthy();
  });
  it("recupera la sesión guardada al recargar la página", () => {
    localStorage.setItem("juegaya_sesion", JSON.stringify({ nombre: "Luis", email: "l@x.cl", token: "T", usuarioId: 9, rol: "CLIENTE" }));
    montar();
    expect(screen.getByText("con sesión: Luis")).toBeTruthy();
  });
  it("una sesión guardada con JSON roto se ignora", () => {
    localStorage.setItem("juegaya_sesion", "{roto");
    montar();
    expect(screen.getByText("sin sesión")).toBeTruthy();
  });

  it("login guarda el token, el id y el rol en la sesión y en el navegador", async () => {
    usuarios.login.mockResolvedValue({ token: "JWT-123", expiraEn: "2026-12-31T00:00:00", usuario });
    montar();
    await act(async () => { await auth.login("ana@correo.cl", "secreta"); });
    expect(screen.getByText("con sesión: Ana")).toBeTruthy();
    expect(auth.sesion).toMatchObject({ token: "JWT-123", usuarioId: 3, rol: "CLIENTE", rut: "12345678-5" });
    expect(JSON.parse(localStorage.getItem("juegaya_sesion")!).token).toBe("JWT-123");
  });
  it("si el login falla no se guarda nada y el error llega a quien llamó", async () => {
    usuarios.login.mockRejectedValue(new Error("Credenciales incorrectas"));
    montar();
    await act(async () => { await expect(auth.login("a@b.cl", "mala")).rejects.toThrow("Credenciales incorrectas"); });
    expect(screen.getByText("sin sesión")).toBeTruthy();
    expect(localStorage.getItem("juegaya_sesion")).toBeNull();
  });

  it("logout cierra la sesión local al instante y avisa al servidor con el token", async () => {
    usuarios.login.mockResolvedValue({ token: "JWT-123", expiraEn: "", usuario });
    usuarios.logout.mockResolvedValue(undefined);
    montar();
    await act(async () => { await auth.login("a@b.cl", "x"); });
    await act(async () => { await auth.logout(); });
    expect(screen.getByText("sin sesión")).toBeTruthy();
    expect(localStorage.getItem("juegaya_sesion")).toBeNull();
    expect(usuarios.logout).toHaveBeenCalledWith("JWT-123");
  });
  it("logout cierra la sesión aunque el servidor esté caído", async () => {
    usuarios.login.mockResolvedValue({ token: "T", expiraEn: "", usuario });
    usuarios.logout.mockRejectedValue(new Error("caído"));
    montar();
    await act(async () => { await auth.login("a@b.cl", "x"); });
    await act(async () => { await auth.logout(); });
    expect(screen.getByText("sin sesión")).toBeTruthy();
  });

  it("cuando un 401 avisa que el token venció, se limpia la sesión", async () => {
    localStorage.setItem("juegaya_sesion", JSON.stringify({ nombre: "Luis", email: "l@x.cl", token: "T", usuarioId: 9, rol: "CLIENTE" }));
    montar();
    act(() => { window.dispatchEvent(new Event(EVENTO_SESION_EXPIRADA)); });
    await waitFor(() => expect(screen.getByText("sin sesión")).toBeTruthy());
    expect(localStorage.getItem("juegaya_sesion")).toBeNull();
  });

  it("actualizarPerfil exige haber iniciado sesión", async () => {
    montar();
    await act(async () => { await expect(auth.actualizarPerfil({ nombre: "X", telefono: "", direccion: "" })).rejects.toThrow("iniciar sesión"); });
  });
  it("actualizarPerfil conserva el token de la sesión", async () => {
    usuarios.login.mockResolvedValue({ token: "JWT-123", expiraEn: "", usuario });
    usuarios.actualizarPerfil.mockResolvedValue({ ...usuario, nombre: "Ana María" });
    montar();
    await act(async () => { await auth.login("a@b.cl", "x"); });
    await act(async () => { await auth.actualizarPerfil({ nombre: "Ana María", telefono: "", direccion: "" }); });
    expect(usuarios.actualizarPerfil).toHaveBeenCalledWith("JWT-123", expect.objectContaining({ nombre: "Ana María" }));
    expect(auth.sesion).toMatchObject({ nombre: "Ana María", token: "JWT-123" });
  });
  it("refrescarPerfil deja lo guardado si el servidor falla", async () => {
    usuarios.login.mockResolvedValue({ token: "T", expiraEn: "", usuario });
    usuarios.yo.mockRejectedValue(new Error("sin conexión"));
    montar();
    await act(async () => { await auth.login("a@b.cl", "x"); });
    await act(async () => { await auth.refrescarPerfil(); });
    expect(auth.sesion?.nombre).toBe("Ana");
  });
});
