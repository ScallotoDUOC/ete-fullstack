// @vitest-environment jsdom
import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import EstadoBadge from "../../components/admin/EstadoBadge";
import type { EstadoReserva } from "../../admin/tipos";

afterEach(cleanup);

describe("EstadoBadge", () => {
  const casos: [EstadoReserva, string][] = [
    ["pendiente", "Pendiente"], ["confirmada", "Confirmada"], ["completada", "Completada"], ["cancelada", "Cancelada"]
  ];
  it.each(casos)("el estado %s se muestra como '%s'", (estado, texto) => {
    render(<EstadoBadge estado={estado} />);
    expect(screen.getByText(texto)).toBeTruthy();
  });
  it("cada estado usa un estilo distinto", () => {
    const clases = casos.map(([estado]) => {
      const { container } = render(<EstadoBadge estado={estado} />);
      const c = container.firstElementChild!.className;
      cleanup();
      return c;
    });
    expect(new Set(clases).size).toBe(4);
  });
});
