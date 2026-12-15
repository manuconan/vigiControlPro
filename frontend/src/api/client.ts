// Cliente HTTP mínimo sobre fetch: añade el token, serializa parámetros
// (incluidos los repetidos: status=A&status=B) y normaliza los errores.

// '/api' con Vite y nginx (que reenvían al backend). En la versión de escritorio
// la propia API sirve la web, así que va sin prefijo (ver .env.desktop).
const BASE_URL: string = import.meta.env.VITE_API_BASE ?? '/api';
const TOKEN_KEY = 'vigicontrol.token';

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

export type QueryValue = string | number | boolean | null | undefined | Array<string | number>;
export type QueryParams = Record<string, QueryValue>;

let unauthorizedHandler: (() => void) | null = null;

/** Lo registra AuthContext para cerrar sesión cuando el token deja de valer. */
export function onUnauthorized(handler: () => void) {
  unauthorizedHandler = handler;
}

export const tokenStorage = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

function buildUrl(path: string, params?: QueryParams): string {
  const search = new URLSearchParams();
  Object.entries(params ?? {}).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return;
    if (Array.isArray(value)) {
      value.forEach((v) => search.append(key, String(v)));
    } else {
      search.append(key, String(value));
    }
  });
  const qs = search.toString();
  return `${BASE_URL}${path}${qs ? `?${qs}` : ''}`;
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  params?: QueryParams;
}

export async function api<T>(path: string, { method = 'GET', body, params }: RequestOptions = {}): Promise<T> {
  const response = await send(path, { method, body, params });
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

/**
 * Descarga un fichero protegido (p. ej. una foto) como Blob.
 * Un <img src="/api/..."> no puede enviar el token; por eso se descarga con fetch
 * y se muestra con URL.createObjectURL(blob).
 */
export async function apiBlob(path: string): Promise<Blob> {
  // Accept */*: si pidiera JSON, el servidor respondería 406 al devolver una imagen
  return (await send(path, {}, '*/*')).blob();
}

async function send(path: string, { method = 'GET', body, params }: RequestOptions, accept = 'application/json'): Promise<Response> {
  const token = tokenStorage.get();
  const headers: Record<string, string> = { Accept: accept };
  // Con FormData (subida de ficheros) el navegador pone él mismo el Content-Type con el "boundary"
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  let response: Response;
  try {
    response = await fetch(buildUrl(path, params), {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'No se puede conectar con el servidor');
  }

  if (response.status === 401 && token) {
    unauthorizedHandler?.();
  }

  if (!response.ok) {
    let message = `Error ${response.status}`;
    try {
      const data = await response.json();
      if (data?.message) message = data.message;
    } catch {
      // respuesta sin cuerpo JSON
    }
    throw new ApiError(response.status, message);
  }
  return response;
}
