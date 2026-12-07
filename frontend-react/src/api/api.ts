// Punto de entrada de la capa de API: reexporta cada módulo por servicio, para importar todo desde "api/api".
//   http.ts      -> fetch común (URL base, JWT, errores)      tipos.ts   -> contratos de los microservicios
//   usuarios.ts / catalogo.ts / pedidos.ts / pagos.ts -> un objeto por microservicio
export * from "./http";
export * from "./tipos";
export { apiUsuarios } from "./usuarios";
export { apiCatalogo } from "./catalogo";
export { apiPedidos } from "./pedidos";
export { apiPagos } from "./pagos";
