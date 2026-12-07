import { describe, expect, it } from "vitest";
import { calcularDescuento, formatearRut, normalizarRut, precioHora, type Descuento } from "../utils";

describe("precioHora", () => {
  it("una jornada de $90.000 son $15.000 por hora", () => expect(precioHora(90000)).toBe(15000));
  it("redondea a la centena", () => expect(precioHora(100011)).toBe(16700));
  it("nunca baja de $100", () => {
    expect(precioHora(0)).toBe(100);
    expect(precioHora(300)).toBe(100);
  });
});

describe("calcularDescuento", () => {
  const porcentaje: Descuento = { codigo: "JUEGA10", tipo: "porcentaje", valor: 10, activo: true };
  const fijo: Descuento = { codigo: "VERANO5000", tipo: "fijo", valor: 5000, activo: true };

  it("sin descuento o sin subtotal no descuenta nada", () => {
    expect(calcularDescuento(null, 90000)).toBe(0);
    expect(calcularDescuento(porcentaje, 0)).toBe(0);
  });
  it("el 10% de $90.000 son $9.000", () => expect(calcularDescuento(porcentaje, 90000)).toBe(9000));
  it("un descuento fijo resta su valor", () => expect(calcularDescuento(fijo, 90000)).toBe(5000));
});

describe("RUT chileno", () => {
  it("acepta un RUT válido con o sin puntos y lo normaliza", () => {
    expect(normalizarRut("12345678-5")).toBe("12345678-5");
    expect(normalizarRut("12.345.678-5")).toBe("12345678-5");
  });
  it("acepta dígito verificador K en minúscula", () => expect(normalizarRut("11111112-k")).toBe("11111112-K"));
  it("rechaza dígito verificador equivocado, letras y vacío", () => {
    expect(normalizarRut("12345678-9")).toBeNull();
    expect(normalizarRut("abc")).toBeNull();
    expect(normalizarRut("")).toBeNull();
  });
  it("lo formatea con puntos para mostrarlo", () => expect(formatearRut("12345678-5")).toBe("12.345.678-5"));
});
