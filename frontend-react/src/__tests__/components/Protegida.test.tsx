// @vitest-environment jsdom
import { cleanup, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it } from "vitest";
import Protegida from "../../components/Protegida";
import { AuthProvider } from "../../context/Auth";

const sesion = (rol: string) => localStorage.setItem("juegaya_sesion", JSON.stringify({ nombre: "X", email: "x@x.cl", token: "T", usuarioId: 1, rol }));

function montar(admin?: boolean) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={["/privada"]}>
        <Routes>
          <Route path="/privada" element={<Protegida admin={admin}><p>contenido privado</p></Protegida>} />
          <Route path="/iniciar-sesion" element={<p>pantalla de login</p>} />
          <Route path="/" element={<p>inicio</p>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
}

beforeEach(() => localStorage.clear());
afterEach(cleanup);

describe("Protegida", () => {
  it("sin sesión manda a iniciar sesión", () => {
    montar();
    expect(screen.getByText("pantalla de login")).toBeTruthy();
    expect(screen.queryByText("contenido privado")).toBeNull();
  });
  it("con sesión muestra el contenido", () => {
    sesion("CLIENTE");
    montar();
    expect(screen.getByText("contenido privado")).toBeTruthy();
  });
  it("una ruta de administrador no la ve un cliente", () => {
    sesion("CLIENTE");
    montar(true);
    expect(screen.getByText("inicio")).toBeTruthy();
    expect(screen.queryByText("contenido privado")).toBeNull();
  });
  it("una ruta de administrador sí la ve un administrador", () => {
    sesion("ADMINISTRADOR");
    montar(true);
    expect(screen.getByText("contenido privado")).toBeTruthy();
  });
  it("una ruta de administrador sin sesión pide iniciar sesión", () => {
    montar(true);
    expect(screen.getByText("pantalla de login")).toBeTruthy();
  });
});
