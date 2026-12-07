import { describe, expect, it } from "vitest";
import { errorDireccion, errorEmail, errorNombre, errorPassword, errorTelefono, errorTextoLibre, soloDigitos } from "../validaciones";

describe("soloDigitos", () => {
  it("deja solo números y corta al máximo", () => expect(soloDigitos("+56 9 1234-5678", 9)).toBe("569123456"));
});

describe("errorNombre", () => {
  it("acepta nombres con tildes, espacios y apóstrofo", () => {
    expect(errorNombre("María José")).toBeNull();
    expect(errorNombre("O'Higgins")).toBeNull();
  });
  it("rechaza muy corto, con números o muy largo", () => {
    expect(errorNombre("A")).not.toBeNull();
    expect(errorNombre("Ana123")).not.toBeNull();
    expect(errorNombre("a".repeat(51))).not.toBeNull();
  });
});

describe("errorEmail y errorPassword", () => {
  it("el correo es obligatorio", () => {
    expect(errorEmail("  ")).not.toBeNull();
    expect(errorEmail("ana@correo.cl")).toBeNull();
  });
  it("la contraseña pide al menos 6 caracteres", () => {
    expect(errorPassword("12345")).not.toBeNull();
    expect(errorPassword("123456")).toBeNull();
  });
});

describe("errorTelefono", () => {
  it("exige 9 dígitos", () => {
    expect(errorTelefono("912345678")).toBeNull();
    expect(errorTelefono("12345")).not.toBeNull();
  });
  it("vacío es válido solo si no es obligatorio", () => {
    expect(errorTelefono("")).toBeNull();
    expect(errorTelefono("", true)).not.toBeNull();
  });
});

describe("errorDireccion y errorTextoLibre", () => {
  it("la dirección acepta letras, números y # , .", () => expect(errorDireccion("Av. Los Aromos #123, Concepción")).toBeNull());
  it("la dirección obligatoria no puede ir vacía", () => expect(errorDireccion("", true)).not.toBeNull());
  it("rechaza < > y comillas invertidas en texto libre", () => {
    expect(errorTextoLibre("<script>", 250, "Las indicaciones")).not.toBeNull();
    expect(errorTextoLibre("tocar el timbre", 250, "Las indicaciones")).toBeNull();
  });
  it("respeta el largo máximo", () => expect(errorTextoLibre("a".repeat(251), 250, "Las indicaciones")).not.toBeNull());
});
