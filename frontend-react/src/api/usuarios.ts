import { API_URLS, apiFetch } from "./http";
import type { ApiLogin, ApiPerfilDatos, ApiUsuario } from "./tipos";

/** Servicio Usuarios: cuentas, sesión (JWT) y juegos favoritos. */
export const apiUsuarios = {
  registrar: (nombre: string, email: string, password: string, rut: string) =>
    apiFetch<ApiUsuario>(`${API_URLS.usuarios}/api/auth/registro`, { method: "POST", body: JSON.stringify({ nombre, email, password, rut }) }),
  favoritos: (token: string) => apiFetch<string[]>(`${API_URLS.usuarios}/api/auth/favoritos`, {}, token),
  agregarFavorito: (token: string, juegoId: string) =>
    apiFetch<void>(`${API_URLS.usuarios}/api/auth/favoritos/${encodeURIComponent(juegoId)}`, { method: "PUT" }, token),
  quitarFavorito: (token: string, juegoId: string) =>
    apiFetch<void>(`${API_URLS.usuarios}/api/auth/favoritos/${encodeURIComponent(juegoId)}`, { method: "DELETE" }, token),
  listar: (token: string) => apiFetch<ApiUsuario[]>(`${API_URLS.usuarios}/api/auth/usuarios`, {}, token),
  yo: (token: string) => apiFetch<ApiUsuario>(`${API_URLS.usuarios}/api/auth/me`, {}, token),
  actualizarPerfil: (token: string, datos: ApiPerfilDatos) =>
    apiFetch<ApiUsuario>(`${API_URLS.usuarios}/api/auth/me`, { method: "PUT", body: JSON.stringify(datos) }, token),
  login: (email: string, password: string) =>
    apiFetch<ApiLogin>(`${API_URLS.usuarios}/api/auth/login`, { method: "POST", body: JSON.stringify({ email, password }) }),
  logout: (token: string) =>
    apiFetch<void>(`${API_URLS.usuarios}/api/auth/logout`, { method: "POST" }, token)
};
