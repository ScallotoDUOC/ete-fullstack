import { describe, expect, it } from "vitest";
import { coincideBusqueda, filtrarYOrdenarJuegos, FILTRO_JUEGOS_INICIAL } from "../../admin/filtros";
import { fila, juego } from "../fixtures";

const nombreJuego = (id: string) => ({ j1: "Castillo Inflable", j2: "Piscina Gigante" }[id] ?? id);

describe("coincideBusqueda", () => {
  it("un texto vacío deja pasar todo", () => {
    expect(coincideBusqueda(fila(), "nombre", "   ", nombreJuego)).toBe(true);
  });
  it("busca por nombre sin importar tildes ni mayúsculas", () => {
    expect(coincideBusqueda(fila(), "nombre", "maria", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "nombre", "PÉREZ", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "nombre", "gonzalez", nombreJuego)).toBe(false);
  });
  it("busca el RUT con o sin puntos y guion", () => {
    expect(coincideBusqueda(fila(), "rut", "12.345.678-5", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "rut", "123456", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "rut", "99999999", nombreJuego)).toBe(false);
  });
  it("una fila sin RUT no coincide en el campo RUT", () => {
    expect(coincideBusqueda(fila({ rut: "" }), "rut", "1", nombreJuego)).toBe(false);
  });
  it("busca por el nombre del juego", () => {
    expect(coincideBusqueda(fila({ juegoIds: ["j1", "j2"] }), "juego", "piscina", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "juego", "piscina", nombreJuego)).toBe(false);
  });
  it("busca por fecha en varios formatos", () => {
    expect(coincideBusqueda(fila(), "fecha", "2026-03-15", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "fecha", "15-03-2026", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "fecha", "15/03/2026", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "fecha", "20/03/2026", nombreJuego)).toBe(false);
  });
  it("busca por estado", () => {
    expect(coincideBusqueda(fila(), "estado", "confirm", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "estado", "cancel", nombreJuego)).toBe(false);
  });

  describe("precio", () => {
    it("acepta el número con o sin puntos y con $", () => {
      expect(coincideBusqueda(fila({ total: 90000 }), "precio", "90000", nombreJuego)).toBe(true);
      expect(coincideBusqueda(fila({ total: 90000 }), "precio", "$90.000", nombreJuego)).toBe(true);
      expect(coincideBusqueda(fila({ total: 90000 }), "precio", "50000", nombreJuego)).toBe(false);
    });
    it("acepta comparaciones > >= < <=", () => {
      const f = fila({ total: 90000 });
      expect(coincideBusqueda(f, "precio", ">50000", nombreJuego)).toBe(true);
      expect(coincideBusqueda(f, "precio", ">=90000", nombreJuego)).toBe(true);
      expect(coincideBusqueda(f, "precio", "<90000", nombreJuego)).toBe(false);
      expect(coincideBusqueda(f, "precio", "<=90000", nombreJuego)).toBe(true);
    });
    it("un texto que no es número no coincide", () => {
      expect(coincideBusqueda(fila(), "precio", "caro", nombreJuego)).toBe(false);
    });
  });

  it("en 'todos los campos' basta que coincida uno", () => {
    expect(coincideBusqueda(fila(), "todo", "pérez", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "todo", "castillo", nombreJuego)).toBe(true);
    expect(coincideBusqueda(fila(), "todo", "zzzz", nombreJuego)).toBe(false);
  });
});

describe("filtrarYOrdenarJuegos", () => {
  const juegos = [
    juego({ id: "a", nombre: "Zeta", precioJornada: 50000, categoria: "ACUATICO", activo: true }),
    juego({ id: "b", nombre: "Álamo", precioJornada: 90000, categoria: "INFLABLE", activo: false }),
    juego({ id: "c", nombre: "Beta", precioJornada: 70000, categoria: "INFLABLE", activo: true })
  ];

  it("por defecto ordena por nombre ascendente, respetando tildes del español", () => {
    expect(filtrarYOrdenarJuegos(juegos, FILTRO_JUEGOS_INICIAL).map(j => j.id)).toEqual(["b", "c", "a"]);
  });
  it("ordena por nombre descendente", () => {
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, asc: false }).map(j => j.id)).toEqual(["a", "c", "b"]);
  });
  it("ordena por precio", () => {
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, orden: "precio" }).map(j => j.id)).toEqual(["a", "c", "b"]);
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, orden: "precio", asc: false }).map(j => j.id)).toEqual(["b", "c", "a"]);
  });
  it("filtra por categoría", () => {
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, categoria: "Inflable" }).map(j => j.id)).toEqual(["b", "c"]);
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, categoria: "Acuático" }).map(j => j.id)).toEqual(["a"]);
  });
  it("filtra por visible u oculto", () => {
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, estado: "visible" }).map(j => j.id)).toEqual(["c", "a"]);
    expect(filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, estado: "oculto" }).map(j => j.id)).toEqual(["b"]);
  });
  it("no modifica la lista original", () => {
    const copia = juegos.map(j => j.id);
    filtrarYOrdenarJuegos(juegos, { ...FILTRO_JUEGOS_INICIAL, asc: false });
    expect(juegos.map(j => j.id)).toEqual(copia);
  });
});
