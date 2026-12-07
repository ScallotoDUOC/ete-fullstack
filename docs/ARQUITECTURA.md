# Arquitectura de JuegaYa

## 1. Capas de cada microservicio

Todos los servicios tienen el mismo esqueleto de paquetes bajo `juegaYa.<Servicio>`:

```
api/              HTTP: controladores, DTO (records), mappers, ManejadorErrores
application/      Casos de uso (servicios) y puertos (interfaces hacia afuera)
domain/
  model/          Entidades JPA "anémicas": solo datos, sin reglas
  service/        Reglas de negocio en Java puro (sin anotaciones de Spring)
  exception/      Errores de negocio
infrastructure/   Adaptadores: JPA (persistence), HTTP a otros servicios, configuración (BeansConfig)
security/         JWT, filtro de autenticación, sesión
```

Dependencias permitidas (siempre hacia adentro):

```
api ──► application ──► domain ◄── infrastructure
              │                        │
              └── puertos (interfaces) ◄┘   (infrastructure los implementa)
security es transversal: lo usan api e infrastructure, no el dominio.
```

- **El modelo no tiene lógica.** Las entidades solo guardan datos; las reglas (calcular totales, validar un RUT, pasar un pedido de estado, decidir si una sesión sigue vigente) viven en `domain/service`, son clases de Java puro y se prueban sin Spring.
- **Los controladores no tienen lógica.** Solo traducen HTTP ⇄ casos de uso. Ningún controlador devuelve una entidad JPA: siempre un DTO (el hash de la contraseña nunca puede salir en un JSON).
- **Los casos de uso orquestan.** `application/*Service` une reglas del dominio y puertos; define las transacciones.
- **Puertos y adaptadores.** La aplicación depende de interfaces (`PedidoRepositorio`, `CatalogoPort`, `VerificadorTokenCobro`…); JPA y HTTP son detalles intercambiables en `infrastructure`.
- **Un solo lugar para errores HTTP:** `ManejadorErrores` (`@RestControllerAdvice`) mapea cada excepción a su código.
- **El reloj se inyecta** (`Clock`), así las pruebas de fechas y vencimientos son deterministas.
- El cableado de las reglas del dominio está en `infrastructure/config/BeansConfig`, el único lugar que conoce las tres capas.

## 2. Tokens y credenciales

| Token | Para qué | Quién lo emite → quién lo verifica | Detalles |
|---|---|---|---|
| **JWT de acceso** (HS256) | Probar quién eres | Usuarios → Gateway y los 4 servicios | claims `sub`, `rol`, `jti`, `iat`, `exp` y `typ="acceso"`. El `typ` impide que otro token firmado con el mismo secreto (el de cobro) valga como sesión. |
| **Sesión revocable** | Cerrar sesión de verdad | Usuarios | El `jti` del JWT es la llave de la tabla `sesion`; al cerrar sesión se adelanta su vencimiento con un `UPDATE` atómico y ese JWT deja de servir en Usuarios. |
| **Token de cobro** (HS256, secreto aparte) | Que el monto y el dueño de un pago no los decida el navegador | Pedidos (`POST /pedidos/{id}/token-cobro`) → Pagos | claims `typ="cobro"`, `ped`, `usr`, `monto`, `jti`, `iat`, `exp` (10 min). Pagos lo verifica y **consume el `jti` una sola vez** (columna única `cobro_jti`): no se puede reutilizar. |

- Se implementan solo con el JDK (HMAC-SHA256 y comparación en tiempo constante); no hay librerías de JWT.
- `jwt.secret` (variable `JWT_SECRET`) es el mismo en los cinco backends; `cobro.secret` (`COBRO_SECRET`) solo en Pedidos y Pagos y distinto del anterior.
- Las copias de `JwtUtil` y `TokenCobro` son idénticas entre servicios (a propósito: los servicios son independientes). `JwtUtilTest` y `TokenCobroTest` fijan un token de referencia en cada copia para detectar si alguna se desvía.
- Las contraseñas se guardan con PBKDF2-HMAC-SHA256 (120.000 iteraciones, sal aleatoria de 16 bytes; las iteraciones viajan en el hash, así se pueden subir sin invalidar cuentas).
- Ningún secreto está en el código: todos vienen de variables de entorno con un valor de desarrollo.
- Autorización en dos capas: el Gateway rechaza lo evidente (`PoliticaAcceso`) y cada servicio vuelve a verificar el JWT (defensa en profundidad). En Catálogo, bloquear o liberar fechas por un pedido exige que ese pedido sea del que llama (se le pregunta a Pedidos con el mismo token).

## 3. Reglas de negocio relevantes

- **Reservas:** tabla `reserva_slot` con `UNIQUE(juego_id, fecha)`. Un borrador la retiene 15 minutos; al confirmar queda permanente. Un usuario tiene como máximo un pedido en BORRADOR.
- **Precio:** lo fija el servidor con el Catálogo (`max(100, round(jornada/6/100)*100)` por hora). Aunque el cliente envíe `precioHora`, se ignora.
- **Acceso a pedidos:** un pedido ajeno responde 404 (no se revela que existe); el administrador ve todos.
- **Pagos:** solo se inicia con un token de cobro válido, vigente y no usado; un pedido tiene a lo más un pago vigente.

## 4. Pruebas

| Servicio | Pruebas | Qué cubren |
|---|---|---|
| Pedidos | 110 | Reglas de dominio, casos de uso, permisos, mappers, errores HTTP, cliente del Catálogo, JWT/token de cobro, integración H2 |
| Pagos | 77 | Ciclo de vida del pago, token de cobro de un solo uso, permisos, errores, integración H2 |
| Usuarios | 51 | RUT, hash de contraseña, sesión, login/logout/revocación, perfil, favoritos, errores, integración H2 |
| Catálogo | 69 | Filtros, ids, bloqueos, reseñas, reglas de acceso por ruta, filtro JWT, errores, integración H2 |
| Gateway | 22 | Política de acceso por ruta y rol, JWT |
| Frontend | 166 | Capa de API, contextos de sesión y carrito, flujo de compra, validaciones, utilidades, panel admin |

Estrategia: dobles escritos a mano (sin Mockito) para los puertos y los tokens reales; reglas del dominio sin Spring; una prueba de integración por servicio contra H2 (mapeo de tablas, restricciones UNIQUE, flujo completo).

## 5. Qué cambió respecto de la versión anterior

**Estructura:** paquetes `Controller/Service/Repository/Model/Dto/Seguridad…` → capas `api/application/domain/infrastructure/security` en todos los servicios; DTO como `record`; puertos y adaptadores.

**Seguridad y robustez (cambios de comportamiento, con su motivo):**
- JWT con `typ`, y token de cobro de un solo uso: el monto de un pago ya no lo manda el navegador.
- Catálogo: la reseña se firma con el usuario del token (antes bastaba con escribir otro `usuarioId` en el cuerpo).
- Catálogo: `incluirInactivos=true` ahora funciona para el administrador (el panel lo pedía y el servicio lo ignoraba, así que un juego oculto desaparecía del panel y no se podía volver a mostrar).
- Catálogo ya no devuelve entidades JPA; las respuestas son DTO con el mismo JSON de siempre. Se agregaron límites de largo (`@Size(max=255)`) que coinciden con las columnas: un texto largo da 400 en vez de 500.
- Usuarios: el administrador inicial se crea con `ADMIN_EMAIL`/`ADMIN_PASSWORD` y se deja una advertencia si se usa la clave de desarrollo; se eliminaron los `println` del controlador.
- Gateway: se eliminaron las reglas de `/api/tienda/*` (no existe ese microservicio ni ruta).

**Código muerto eliminado** (sin ninguna ruta ni uso): entidad `HorarioDeAtencion` y métodos sin usar de `Juego` (`precioPorHora`, `alternarVisibilidad`), `apiTienda` y `api/cliente.ts` del frontend.

**Comportamientos conservados a propósito** (ya eran así y se mantienen): un acceso de no administrador a la lista de usuarios responde 401; cerrar sesión solo revoca el JWT en Usuarios (los otros servicios validan firma y vencimiento); cancelar un pedido se permite desde cualquier estado.

**Frontend:** `api.ts` se partió en un módulo por servicio (`http`, `tipos`, `usuarios`, `catalogo`, `pedidos`, `pagos`) con `api.ts` como punto de entrada; el flujo de compra usa el token de cobro; `npm test` quedó configurado (Vitest).

## 6. Base de datos existente
Con `ddl-auto=update` las tablas se ajustan solas: se crean `reserva_slot` (Pedidos) y la columna `cobro_jti` (Pagos, nula en pagos antiguos). La tabla `horario_de_atencion` del Catálogo queda huérfana (nadie la usaba) y se puede borrar.

## 7. Limitaciones conocidas
- En el entorno donde se hizo esta reestructuración no hay acceso a Maven Central, por lo que `mvnw test` no se pudo ejecutar allí. Las pruebas de dominio, aplicación, API y seguridad se compilaron y ejecutaron con un arnés propio (JDK + stubs mínimos de Spring/JUnit); las pruebas de integración H2 y los filtros reactivos del Gateway solo se compilaron/revisaron, no se ejecutaron. **Corre `mvnw test` en cada servicio** antes de dar por cerrado el trabajo.
- `bloqueo_fecha` no tiene restricción UNIQUE en la base: el doble bloqueo se evita en el servicio y, para las reservas de clientes, con la tabla `reserva_slot` de Pedidos.
- El cierre de sesión no revoca el JWT en Pedidos/Pagos/Catálogo (solo en Usuarios); su vida es de 8 horas.
