import { describe, expect, it } from "vitest";
import { armarCopia, validarCopia } from "../../admin/datosLocales";
import { fila, juego, manual } from "../fixtures";

const descuento = { codigo: "JUEGA10", tipo: "porcentaje" as const, valor: 10, activo: true };

describe("armarCopia", () => {
  const juegos = [juego({ bloqueos: [
    { juegoId: "j1", fecha: "2026-03-10", motivo: "Mantención", reservaId: null },
    { juegoId: "j1", fecha: "2026-03-15", motivo: "Reserva", reservaId: 7 }
  ] })];
  const opciones = { rango: null, incluirJuegosYDescuentos: true, filas: [fila(), fila({ key: "m1", origen: "manual" })] };

  it("una copia general incluye juegos, descuentos, reservas y marca el alcance", () => {
    const c = armarCopia(juegos, [manual()], [descuento], opciones);
    expect(c).toMatchObject({ app: "juegaya", version: 1 });
    expect(c.alcance).toEqual({ tipo: "general", desde: null, hasta: null, incluyeJuegosYDescuentos: true });
    expect(c.juegos).toHaveLength(1);
    expect(c.descuentos).toEqual([descuento]);
    expect(c.reservasManuales).toHaveLength(1);
  });
  it("solo guarda bloqueos manuales (sin reservaId), no los de una reserva", () => {
    const c = armarCopia(juegos, [], [], opciones);
    expect(c.bloqueosManuales).toEqual([{ juegoId: "j1", fecha: "2026-03-10" }]);
  });
  it("de las filas, guarda solo las de clientes y con el nombre del juego", () => {
    const c = armarCopia(juegos, [], [], opciones);
    expect(c.reservasClientes).toHaveLength(1);
    expect(c.reservasClientes?.[0]).toMatchObject({ cliente: "María Pérez", juegos: ["Castillo Inflable"], total: 90000 });
  });
  it("con un período solo entra lo que tiene fecha dentro de él", () => {
    const rango = { desde: "2026-03-18", hasta: "2026-03-31" };
    const c = armarCopia(juegos, [manual({ fecha: "2026-03-20" }), manual({ id: "m-2", fecha: "2026-01-02" })], [], { ...opciones, rango });
    expect(c.alcance).toMatchObject({ tipo: "periodo", desde: "2026-03-18", hasta: "2026-03-31" });
    expect(c.reservasManuales.map(r => r.id)).toEqual(["m-1"]);
    expect(c.bloqueosManuales).toEqual([]);
    expect(c.reservasClientes).toEqual([]);
  });
  it("sin incluir juegos y descuentos, esas listas van vacías", () => {
    const c = armarCopia(juegos, [], [descuento], { ...opciones, incluirJuegosYDescuentos: false });
    expect(c.juegos).toEqual([]);
    expect(c.descuentos).toEqual([]);
  });
});

describe("validarCopia", () => {
  const valida = () => JSON.parse(JSON.stringify(armarCopia([juego()], [manual()], [descuento], { rango: null, incluirJuegosYDescuentos: true, filas: [] })));
  const texto = (o: unknown) => JSON.stringify(o);

  it("acepta una copia generada por la propia aplicación", () => {
    expect(validarCopia(texto(valida())).app).toBe("juegaya");
  });
  it("rechaza texto que no es JSON", () => {
    expect(() => validarCopia("esto no es json")).toThrow("JSON válido");
  });
  it("rechaza un archivo de otra aplicación o versión", () => {
    expect(() => validarCopia(texto({ ...valida(), app: "otra" }))).toThrow("no es una copia de JuegaYa");
    expect(() => validarCopia(texto({ ...valida(), version: 2 }))).toThrow("no es una copia de JuegaYa");
  });
  it("rechaza una copia a la que le faltan listas", () => {
    const c = valida(); delete c.descuentos;
    expect(() => validarCopia(texto(c))).toThrow("incompleta");
  });
  it("rechaza reservas, juegos, bloqueos o descuentos con datos inválidos", () => {
    expect(() => validarCopia(texto({ ...valida(), reservasManuales: [{ id: 1 }] }))).toThrow("reservas");
    expect(() => validarCopia(texto({ ...valida(), reservasManuales: [{ ...manual(), estado: "inventado" }] }))).toThrow("reservas");
    expect(() => validarCopia(texto({ ...valida(), reservasManuales: [{ ...manual(), fecha: "15/03/2026" }] }))).toThrow("reservas");
    expect(() => validarCopia(texto({ ...valida(), juegos: [{ nombre: 5 }] }))).toThrow("juegos");
    expect(() => validarCopia(texto({ ...valida(), bloqueosManuales: [{ juegoId: "j1", fecha: "mañana" }] }))).toThrow("bloqueos");
    expect(() => validarCopia(texto({ ...valida(), descuentos: [{ codigo: 1 }] }))).toThrow("descuentos");
  });
});
