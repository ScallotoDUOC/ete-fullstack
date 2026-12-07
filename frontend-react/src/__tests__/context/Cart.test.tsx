// @vitest-environment jsdom
import { act, cleanup, render } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it } from "vitest";
import { CartProvider, useCart } from "../../context/Cart";
import type { ItemCarrito } from "../../context/Cart";

// Estas pruebas usan el carrito de invitado (sin sesión), que vive solo en el navegador y no llama a ningún servicio.
let cart!: ReturnType<typeof useCart>;
function Espia() { cart = useCart(); return null; }
const montar = () => render(<CartProvider><Espia /></CartProvider>);

const castillo: ItemCarrito = { id: "j1", nombre: "Castillo", horas: 2, precioHora: 15000 };
const piscina: ItemCarrito = { id: "j2", nombre: "Piscina", horas: 3, precioHora: 10000 };

beforeEach(() => localStorage.clear());
afterEach(cleanup);

describe("CartProvider (invitado)", () => {
  it("parte vacío y con el total en 0", () => {
    montar();
    expect(cart.items).toEqual([]);
    expect(cart.total).toBe(0);
    expect(cart.abierto).toBe(false);
  });
  it("agregar suma el juego y el total es horas por precio por hora", () => {
    montar();
    act(() => { cart.agregar(castillo); cart.agregar(piscina); });
    expect(cart.items).toHaveLength(2);
    expect(cart.total).toBe(2 * 15000 + 3 * 10000);
  });
  it("agregar un juego que ya está lo reemplaza, no lo duplica", () => {
    montar();
    act(() => { cart.agregar(castillo); });
    act(() => { cart.agregar({ ...castillo, horas: 5 }); });
    expect(cart.items).toHaveLength(1);
    expect(cart.items[0].horas).toBe(5);
  });
  it("quitar elimina solo ese juego", () => {
    montar();
    act(() => { cart.agregar(castillo); cart.agregar(piscina); });
    act(() => { cart.quitar("j1"); });
    expect(cart.items.map(i => i.id)).toEqual(["j2"]);
  });
  it("cambiarHoras actualiza las horas y el total", () => {
    montar();
    act(() => { cart.agregar(castillo); });
    act(() => { cart.cambiarHoras("j1", 6); });
    expect(cart.items[0].horas).toBe(6);
    expect(cart.total).toBe(90000);
  });
  it("vaciar deja sin juegos pero conserva fecha y comuna", () => {
    montar();
    act(() => { cart.setFecha("2026-03-15"); cart.setComuna("Concepcion"); cart.agregar(castillo); });
    act(() => { cart.vaciar(); });
    expect(cart.items).toEqual([]);
    expect(cart.fecha).toBe("2026-03-15");
    expect(cart.comuna).toBe("Concepcion");
  });
  it("se puede aplicar y quitar un descuento", () => {
    montar();
    act(() => { cart.setDescuento({ codigo: "JUEGA10", tipo: "porcentaje", valor: 10, activo: true }); });
    expect(cart.descuento?.codigo).toBe("JUEGA10");
    act(() => { cart.setDescuento(null); });
    expect(cart.descuento).toBeNull();
  });

  it("guarda el carrito de invitado en el navegador", () => {
    montar();
    act(() => { cart.agregar(castillo); cart.setFecha("2026-03-15"); });
    const guardado = JSON.parse(localStorage.getItem("juegaya_carrito_invitado")!);
    expect(guardado.items).toHaveLength(1);
    expect(guardado.fecha).toBe("2026-03-15");
  });
  it("al recargar recupera el carrito guardado", () => {
    localStorage.setItem("juegaya_carrito_invitado", JSON.stringify({ items: [castillo], fecha: "2026-04-01", comuna: "Penco" }));
    montar();
    expect(cart.items).toHaveLength(1);
    expect(cart.fecha).toBe("2026-04-01");
    expect(cart.comuna).toBe("Penco");
  });
  it("un carrito guardado con datos dañados se ignora", () => {
    localStorage.setItem("juegaya_carrito_invitado", "{roto");
    montar();
    expect(cart.items).toEqual([]);
    localStorage.setItem("juegaya_carrito_invitado", JSON.stringify({ items: "no es lista" }));
    cleanup(); montar();
    expect(cart.items).toEqual([]);
  });
  it("borra el carrito global de versiones anteriores", () => {
    localStorage.setItem("juegaya_carrito_items", "[]");
    localStorage.setItem("juegaya_carrito_fecha", "x");
    montar();
    expect(localStorage.getItem("juegaya_carrito_items")).toBeNull();
    expect(localStorage.getItem("juegaya_carrito_fecha")).toBeNull();
  });
});
