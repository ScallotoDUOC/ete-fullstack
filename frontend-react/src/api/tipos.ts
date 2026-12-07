// Tipos de los datos tal cual los devuelven los microservicios a través del gateway. Un tipo por contrato de la API.

export type ApiCategoria = "INFLABLE" | "ACUATICO" | "INTERIOR" | "EXTERIOR";

// ---- Catálogo ----
export interface ApiResena { id?: number; juegoId: string; usuarioId: number; autor: string; estrellas: number; comentario: string; fecha: string; }
export interface ApiBloqueo { id?: number; juegoId: string; fecha: string; motivo: string; reservaId: number | null; }
export interface ApiJuego {
  id: string; nombre: string; categoria: ApiCategoria; precioJornada: number;
  descripcion: string | null; imagenUrl: string | null; capacidad: string | null; activo: boolean;
  resenas: ApiResena[]; bloqueos: ApiBloqueo[];
}
export interface ApiJuegoDatos {
  nombre: string; categoria: ApiCategoria; precioJornada: number;
  descripcion?: string; imagenUrl?: string; capacidad?: string; activo: boolean;
}

// ---- Usuarios ----
export interface ApiUsuario { id: number; nombre: string; email: string; rut: string | null; telefono: string | null; direccion: string | null; rol: "CLIENTE" | "ADMINISTRADOR"; fechaRegistro: string; }
export interface ApiPerfilDatos { nombre: string; telefono: string; direccion: string; rut?: string; }
export interface ApiLogin { token: string; expiraEn: string; usuario: ApiUsuario; }

// ---- Pedidos ----
export interface ApiItemPedido { juegoId: string; fechaEvento: string; horas: number; precioHora: number; subtotal: number; estado: string; }
export interface ApiPedido {
  id: number; codigo: string | null; usuarioId: number; estado: string;
  subtotal: number; transporte: number; descuento: number; total: number;
  comuna: string | null; items: ApiItemPedido[];
}
export interface ApiEntrega { nombre: string; telefono: string; direccion: string; indicaciones: string; }

// ---- Pagos ----
export type MetodoPago = "TRANSFERENCIA" | "TARJETA";
export interface ApiEstadoPago { pedidoId: number; estado: string; pagoId: number; }
export interface ApiComprobante { pagoId: number; banco: string | null; numeroOperacion: string | null; archivoUrl: string | null; verificado: boolean; }
export interface ApiPago { id: number; pedidoId: number; usuarioId: number; montoTotal: number; metodo: string; estado: string; referenciaExterna: string | null; comprobante?: ApiComprobante | null; }
