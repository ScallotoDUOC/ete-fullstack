import { describe, expect, it } from "vitest";
import { desglosar, enRango, etiquetaPeriodo, periodoInicial, rangoDe } from "../../admin/periodo";
import type { Periodo } from "../../admin/periodo";
import { fila } from "../fixtures";

const base: Periodo = periodoInicial("2026-03-15");

describe("periodoInicial", () => {
  it("parte en 'todo' con la fecha de hoy", () => {
    expect(base).toMatchObject({ modo: "todo", anio: 2026, mes: 3, dia: "2026-03-15", desde: "", hasta: "" });
  });
});

describe("rangoDe", () => {
  it("'todo' no limita fechas", () => expect(rangoDe(base)).toBeNull());
  it("un año cubre de enero a diciembre", () => {
    expect(rangoDe({ ...base, modo: "anio", anio: 2025 })).toEqual({ desde: "2025-01-01", hasta: "2025-12-31" });
  });
  it("un mes termina en su último día, también en febrero bisiesto", () => {
    expect(rangoDe({ ...base, modo: "mes", anio: 2026, mes: 4 })).toEqual({ desde: "2026-04-01", hasta: "2026-04-30" });
    expect(rangoDe({ ...base, modo: "mes", anio: 2026, mes: 2 })).toEqual({ desde: "2026-02-01", hasta: "2026-02-28" });
    expect(rangoDe({ ...base, modo: "mes", anio: 2028, mes: 2 })).toEqual({ desde: "2028-02-01", hasta: "2028-02-29" });
  });
  it("una semana va de lunes a domingo", () => {
    // 2026-03-15 es domingo: su semana empieza el lunes 9
    expect(rangoDe({ ...base, modo: "semana", dia: "2026-03-15" })).toEqual({ desde: "2026-03-09", hasta: "2026-03-15" });
    // un miércoles
    expect(rangoDe({ ...base, modo: "semana", dia: "2026-03-11" })).toEqual({ desde: "2026-03-09", hasta: "2026-03-15" });
  });
  it("un día es solo ese día; sin día no limita", () => {
    expect(rangoDe({ ...base, modo: "dia", dia: "2026-03-15" })).toEqual({ desde: "2026-03-15", hasta: "2026-03-15" });
    expect(rangoDe({ ...base, modo: "dia", dia: "" })).toBeNull();
  });
  it("un rango deja abierto el extremo vacío", () => {
    expect(rangoDe({ ...base, modo: "rango", desde: "2026-01-01", hasta: "" })).toEqual({ desde: "2026-01-01", hasta: "9999-12-31" });
    expect(rangoDe({ ...base, modo: "rango", desde: "", hasta: "2026-01-31" })).toEqual({ desde: "0000-01-01", hasta: "2026-01-31" });
  });
  it("un rango con las fechas al revés las ordena", () => {
    expect(rangoDe({ ...base, modo: "rango", desde: "2026-05-01", hasta: "2026-02-01" })).toEqual({ desde: "2026-02-01", hasta: "2026-05-01" });
  });
});

describe("enRango", () => {
  it("sin rango todo cuenta", () => expect(enRango("2020-01-01", null)).toBe(true));
  it("incluye ambos extremos", () => {
    const r = { desde: "2026-03-01", hasta: "2026-03-31" };
    expect(enRango("2026-03-01", r)).toBe(true);
    expect(enRango("2026-03-31", r)).toBe(true);
    expect(enRango("2026-02-28", r)).toBe(false);
    expect(enRango("2026-04-01", r)).toBe(false);
  });
});

describe("etiquetaPeriodo", () => {
  it("describe cada modo en español", () => {
    expect(etiquetaPeriodo(base)).toBe("Todo el tiempo");
    expect(etiquetaPeriodo({ ...base, modo: "anio", anio: 2025 })).toBe("Año 2025");
    expect(etiquetaPeriodo({ ...base, modo: "mes", anio: 2026, mes: 3 })).toBe("Marzo de 2026");
  });
  it("un rango sin extremos se llama 'todo el tiempo'", () => {
    expect(etiquetaPeriodo({ ...base, modo: "rango", desde: "", hasta: "" })).toBe("Todo el tiempo");
  });
  it("la semana y el día mencionan el año", () => {
    expect(etiquetaPeriodo({ ...base, modo: "semana", dia: "2026-03-11" })).toContain("2026");
    expect(etiquetaPeriodo({ ...base, modo: "dia", dia: "2026-03-11" })).toContain("2026");
  });
});

describe("desglosar", () => {
  it("sin reservas válidas no hay tramos", () => {
    expect(desglosar([], null).tramos).toEqual([]);
    expect(desglosar([fila({ estado: "cancelada" })], null).tramos).toEqual([]);
  });
  it("un período corto se desglosa por día e incluye los días vacíos", () => {
    const r = { desde: "2026-03-01", hasta: "2026-03-07" };
    const { unidad, tramos } = desglosar([fila({ fecha: "2026-03-03", total: 1000 })], r);
    expect(unidad).toBe("día");
    expect(tramos).toHaveLength(7);
    expect(tramos.find(t => t.clave === "2026-03-03")).toMatchObject({ reservas: 1, ingresos: 1000 });
    expect(tramos.find(t => t.clave === "2026-03-04")).toMatchObject({ reservas: 0, ingresos: 0 });
  });
  it("un período largo se desglosa por mes y uno muy largo por año", () => {
    expect(desglosar([fila()], { desde: "2026-01-01", hasta: "2026-12-31" }).unidad).toBe("mes");
    expect(desglosar([fila()], { desde: "2020-01-01", hasta: "2026-12-31" }).unidad).toBe("año");
  });
  it("las reservas canceladas no cuentan y las pendientes cuentan pero no generan ingreso", () => {
    const r = { desde: "2026-03-15", hasta: "2026-03-15" };
    const filas = [
      fila({ key: "a", estado: "confirmada", total: 1000 }),
      fila({ key: "b", estado: "completada", total: 2000 }),
      fila({ key: "c", estado: "pendiente", total: 4000 }),
      fila({ key: "d", estado: "cancelada", total: 8000 })
    ];
    const t = desglosar(filas, r).tramos[0];
    expect(t.reservas).toBe(3);
    expect(t.ingresos).toBe(3000);
  });
  it("sin rango toma desde la primera hasta la última reserva", () => {
    const { tramos } = desglosar([fila({ fecha: "2026-03-01" }), fila({ key: "x", fecha: "2026-03-05" })], null);
    expect(tramos[0].clave).toBe("2026-03-01");
    expect(tramos[tramos.length - 1].clave).toBe("2026-03-05");
  });
});
