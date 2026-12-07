import { useEffect, useState } from "react";
import { apiPagos } from "../../api/api";
import type { ApiPago } from "../../api/api";
import { confirmarPago, confirmarPedido, reembolsarPago } from "../../admin/acciones";
import { ESTADO_PAGO } from "../../admin/tipos";
import type { PedidoConPago } from "../../admin/tipos";
import { useAviso } from "../../context/Toast";
import { clp } from "../../utils";
import Modal from "../Modal";
import { Badge } from "../ui/badge";
import type { VarianteBadge } from "../ui/badge";
import { Button } from "../ui/button";
import { Card } from "../ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "../ui/table";

const VARIANTE_PAGO: Record<string, VarianteBadge> = { warning: "warning", success: "success", danger: "danger", info: "info", secondary: "neutral" };

interface Props { pedidos: PedidoConPago[]; recargar: () => Promise<void>; }

// Estado de pago de cada pedido, verificación del comprobante y reembolso
export default function PagosTab({ pedidos, recargar }: Props) {
  const aviso = useAviso();
  const [verificando, setVerificando] = useState<PedidoConPago | null>(null);
  const [comprobanteOk, setComprobanteOk] = useState(false);
  const [detalle, setDetalle] = useState<ApiPago | null>(null);       // el pago tal como está en la base (método, monto, comprobante)
  const [errorDetalle, setErrorDetalle] = useState("");
  const [banco, setBanco] = useState("");
  const [operacion, setOperacion] = useState("");
  const [trabajando, setTrabajando] = useState(false);
  const lista = pedidos.filter(p => p.pedido.estado !== "BORRADOR").sort((a, b) => b.pedido.id - a.pedido.id);

  // al abrir "Verificar y confirmar" se lee el pago: así se ve el método, el monto y lo que informó el cliente
  useEffect(() => {
    setDetalle(null); setErrorDetalle(""); setBanco(""); setOperacion("");
    if (!verificando) return;
    let vivo = true;
    apiPagos.detalleDePedido(verificando.pedido.id).then(d => {
      if (!vivo) return;
      setDetalle(d); setBanco(d.comprobante?.banco || ""); setOperacion(d.comprobante?.numeroOperacion || "");
    }).catch(e => { if (vivo) setErrorDetalle((e as Error).message); });
    return () => { vivo = false; };
  }, [verificando]);
  const esTransferencia = detalle?.metodo === "TRANSFERENCIA";
  const datosOk = !esTransferencia || (banco.trim().length > 0 && operacion.trim().length > 0);

  const ejecutar = async (accion: () => Promise<void>, ok: string) => {
    setTrabajando(true);
    try { await accion(); aviso(ok); setVerificando(null); await recargar(); }
    catch (e) { aviso((e as Error).message); } finally { setTrabajando(false); }
  };

  const reembolsar = (p: PedidoConPago) => {
    if (confirm(`¿Reembolsar el pago de la reserva ${p.pedido.codigo || "#" + p.pedido.id} por ${clp(p.pedido.total)}?`)) ejecutar(() => reembolsarPago(p), "Pago reembolsado");
  };

  return (
    <>
      {!lista.length ? <p className="text-secondary">Todavía no hay pedidos con pago.</p> : (
        <Card><Table>
          <TableHeader><TableRow><TableHead>Pedido</TableHead><TableHead>Cliente</TableHead><TableHead>Total</TableHead><TableHead>Estado del pedido</TableHead><TableHead>Estado del pago</TableHead><TableHead></TableHead></TableRow></TableHeader>
          <TableBody>{lista.map(p => {
            const ep = p.pagoEstado ? ESTADO_PAGO[p.pagoEstado] || [p.pagoEstado, "secondary"] : null;
            return (
              <TableRow key={p.pedido.id}>
                <TableCell label="Pedido"><strong>{p.pedido.codigo || `#${p.pedido.id}`}</strong></TableCell>
                <TableCell label="Cliente">Cliente #{p.pedido.usuarioId}</TableCell><TableCell label="Total">{clp(p.pedido.total)}</TableCell>
                <TableCell label="Estado del pedido">{p.pedido.estado}</TableCell>
                <TableCell label="Estado del pago">{ep ? <Badge variant={VARIANTE_PAGO[ep[1]] || "neutral"}>{ep[0]}</Badge> : <Badge variant="neutral">Sin pago</Badge>}</TableCell>
                <TableCell className="tw:text-right">
                  <span className="tw:inline-flex tw:gap-1.5">
                    {p.pagoEstado === "PENDIENTE" && p.pedido.estado !== "CANCELADO" && <Button size="sm" onClick={() => { setVerificando(p); setComprobanteOk(false); }}>Verificar y confirmar</Button>}
                    {p.pagoEstado === "APROBADO" && p.pedido.estado === "PENDIENTE" && <Button size="sm" onClick={() => ejecutar(() => confirmarPedido(p), "Pedido confirmado")}>Confirmar pedido</Button>}
                    {p.pagoEstado === "APROBADO" && <Button size="sm" variant="destructive" onClick={() => reembolsar(p)}>Reembolsar</Button>}
                  </span>
                </TableCell>
              </TableRow>);
          })}</TableBody>
        </Table></Card>)}
      {verificando && (
        <Modal titulo={`Confirmar pago ${verificando.pedido.codigo || "#" + verificando.pedido.id}`} onCerrar={() => setVerificando(null)}
          pie={<button className="btn btn-success" disabled={!detalle || !comprobanteOk || !datosOk || trabajando}
            onClick={() => ejecutar(() => confirmarPago(verificando, esTransferencia && (banco.trim() !== (detalle?.comprobante?.banco || "") || operacion.trim() !== (detalle?.comprobante?.numeroOperacion || "")) ? { banco: banco.trim(), numeroOperacion: operacion.trim() } : undefined), "Pago confirmado y pedido pasado a CONFIRMADO")}>
            {trabajando ? "Confirmando..." : "Confirmar pago"}</button>}>
          {errorDetalle && <p className="text-danger">{errorDetalle}</p>}
          {!detalle && !errorDetalle && <p className="text-secondary">Cargando el pago...</p>}
          {detalle && (<>
            <p className="mb-1">Método: <strong>{detalle.metodo === "TRANSFERENCIA" ? "Transferencia" : "Tarjeta"}</strong></p>
            <p>Monto a recibir: <strong>{clp(detalle.montoTotal)}</strong>{detalle.montoTotal !== verificando.pedido.total && <span className="text-danger small"> (el pedido dice {clp(verificando.pedido.total)}: revísalo)</span>}</p>
            {esTransferencia && (<>
              <p className="text-secondary small">Revisa en tu banco que llegó la transferencia con ese monto y anota los datos de la operación (si el cliente ya los informó, aparecen aquí).</p>
              <div className="row g-2 mb-3">
                <div className="col-sm-6"><label className="form-label" htmlFor="compBanco">Banco</label><input id="compBanco" className="form-control" maxLength={80} value={banco} onChange={e => setBanco(e.target.value)} /></div>
                <div className="col-sm-6"><label className="form-label" htmlFor="compOperacion">N° de operación</label><input id="compOperacion" className="form-control" maxLength={80} value={operacion} onChange={e => setOperacion(e.target.value)} /></div>
              </div>
            </>)}
            <div className="form-check"><input id="compOk" type="checkbox" className="form-check-input" checked={comprobanteOk} onChange={e => setComprobanteOk(e.target.checked)} /><label htmlFor="compOk" className="form-check-label">{esTransferencia ? "Verifiqué que la transferencia llegó y el monto es correcto" : "Verifiqué el cobro y el monto es correcto"}</label></div>
          </>)}
        </Modal>)}
    </>
  );
}
