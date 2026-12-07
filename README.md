# JuegaYa

Arriendo de juegos para eventos. Cuatro microservicios Spring Boot detrás de un API Gateway, más un frontend React.

| Pieza | Puerto | Carpeta | Qué hace |
|---|---|---|---|
| Gateway | 8080 | `Borrador/Gateway/Gateway` | Puerta única; valida el JWT y enruta |
| Pedidos | 8081 | `Borrador/microservicios/Pedidos/Pedidos` | Carrito, reserva, confirmación y ciclo de vida del pedido |
| Pagos | 8082 | `Borrador/microservicios/Pagos/Pagos` | Pago, comprobante, confirmación y reembolso |
| Catálogo | 8083 | `Borrador/microservicios/Catalogo/Catalogo` | Juegos, reseñas, bloqueos de fecha |
| Usuarios | 8084 | `Borrador/microservicios/Usuarios/Usuarios` | Cuentas, sesión (JWT), favoritos |
| Frontend | 5500 | `frontend-react` | Aplicación web (React 19 + TypeScript + Vite) |

`Borrador/frontend` es la versión anterior del frontend (páginas HTML); ya no se usa.

## Cómo levantarlo
1. XAMPP: iniciar MySQL (las bases se crean solas).
2. Cada servicio, en su carpeta: `.\mvnw.cmd spring-boot:run` (o `./mvnw spring-boot:run`).
3. Frontend: `cd frontend-react && npm install && npm run dev`.

## Cómo correr las pruebas
- Cada servicio (Pedidos, Pagos, Usuarios, Catalogo, Gateway): `.\mvnw.cmd test` dentro de su carpeta. No necesitan MySQL: las pruebas de integración usan H2 en memoria.
- Frontend: `cd frontend-react && npm test`.

## Variables de entorno (producción)
`JWT_SECRET` (igual en los 5 backends), `COBRO_SECRET` (igual en Pedidos y Pagos, distinto del anterior),
`ADMIN_EMAIL` / `ADMIN_PASSWORD` (cuenta de administrador inicial), `DB_USER` / `DB_PASSWORD`.
Sin ellas se usan valores de desarrollo, que **no** deben usarse en producción.

La arquitectura, los tokens y las decisiones de diseño están en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md).
