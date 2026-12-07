// Capa HTTP común: la URL base, el JWT de la sesión y el manejo de errores. Los módulos por servicio solo arman rutas.

export interface ApiUrls { usuarios: string; catalogo: string; pedidos: string; pagos: string; }

// Todo pasa por el API Gateway (puerto 8080), que reparte cada ruta al microservicio que corresponde:
//   /api/auth -> Usuarios, /api/catalogo -> Catalogo, /pedidos -> Pedidos, /pagos -> Pagos
// Si el gateway corre en otro host, se define VITE_API_URL al compilar.
const GATEWAY: string = import.meta.env.VITE_API_URL || "http://localhost:8080";
export const API_URLS: ApiUrls = { usuarios: GATEWAY, catalogo: GATEWAY, pedidos: GATEWAY, pagos: GATEWAY };

/** Evento que se dispara cuando el servidor rechaza el JWT (401): AuthProvider lo escucha para cerrar la sesión local. */
export const EVENTO_SESION_EXPIRADA = "juegaya-sesion-expirada";

function tokenGuardado(): string | undefined {
  try { return JSON.parse(localStorage.getItem("juegaya_sesion") || "null")?.token || undefined; } catch { return undefined; }
}

/**
 * fetch con manejo de errores: lanza un Error con un mensaje que se puede mostrar al usuario.
 * Si la llamada no trae token se usa el de la sesión guardada, porque el gateway exige el JWT en casi todo.
 */
export async function apiFetch<T>(url: string, opciones: RequestInit = {}, token?: string): Promise<T> {
  const headers: Record<string, string> = { ...(opciones.headers as Record<string, string> || {}) };
  if (opciones.body) headers["Content-Type"] = "application/json";
  const tokenFinal = token || tokenGuardado();
  if (tokenFinal) headers["Authorization"] = `Bearer ${tokenFinal}`;

  let respuesta: Response;
  try {
    respuesta = await fetch(url, { ...opciones, headers });
  } catch {
    // fetch solo falla así cuando no hay conexión con el servicio (apagado, puerto equivocado o CORS)
    throw new Error("No se pudo conectar con el servidor. ¿Están encendidos los microservicios?");
  }
  if (!respuesta.ok) {
    // 401 con token enviado = JWT vencido, alterado o sesión cerrada
    if (respuesta.status === 401 && tokenFinal) window.dispatchEvent(new Event(EVENTO_SESION_EXPIRADA));
    let mensaje = `Error ${respuesta.status}`;
    try {
      const cuerpo = await respuesta.json();
      if (cuerpo && cuerpo.errores) mensaje = Object.values(cuerpo.errores as Record<string, string>).join(". ");
      else if (cuerpo && cuerpo.mensaje) mensaje = cuerpo.mensaje;
    } catch { /* la respuesta no traía JSON: queda el mensaje por defecto */ }
    throw new Error(mensaje);
  }
  if (respuesta.status === 204) return undefined as T;
  return respuesta.json() as Promise<T>;
}
