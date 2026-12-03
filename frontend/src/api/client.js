import axios from 'axios';

/*
 * The access token lives in memory and in sessionStorage (cleared when the tab closes).
 * It is only ever placed in the Authorization header and is never logged or rendered:
 * error helpers below deliberately read only the response body, never the request config.
 */
const TOKEN_KEY = 'secureapi.session';

let accessToken = sessionStorage.getItem(TOKEN_KEY);
let unauthorizedHandler = () => {};

export const api = axios.create({ baseURL: '/api', timeout: 60000 });

api.interceptors.request.use((config) => {
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && accessToken) {
      unauthorizedHandler();
    }
    return Promise.reject(sanitize(error));
  },
);

export function setAccessToken(token) {
  accessToken = token;
  if (token) {
    sessionStorage.setItem(TOKEN_KEY, token);
  } else {
    sessionStorage.removeItem(TOKEN_KEY);
  }
}

export function hasAccessToken() {
  return Boolean(accessToken);
}

export function onUnauthorized(handler) {
  unauthorizedHandler = handler;
}

/** Strips the request configuration (which carries the bearer token) from rejected errors. */
function sanitize(error) {
  const clean = new Error(error.message);
  clean.status = error.response?.status;
  clean.body = error.response?.data;
  return clean;
}

/** Human-readable message for an API error, including field validation errors. */
export function errorMessage(error) {
  if (!error) return '';
  // Vite/Nginx proxy failures often surface as 5xx with an HTML/empty body when the scanner is down.
  if (!error.status || error.status === 502 || error.status === 503 || error.status === 504
      || (error.status >= 500 && (error.body == null || typeof error.body === 'string'))) {
    return 'The scanner API is unreachable. Start secureapi-scanner on port 8080, then retry.';
  }
  const body = error.body;
  if (body && typeof body === 'object') {
    const fields = body.fieldErrors
      ? Object.entries(body.fieldErrors).map(([field, msg]) => `${field}: ${msg}`)
      : [];
    const main = body.message || body.error || `Request failed (${error.status})`;
    return fields.length ? `${main} — ${fields.join('; ')}` : main;
  }
  return `Request failed (${error.status})`;
}

/** Downloads an authenticated file (reports) through a temporary object URL. */
export async function download(path, filename) {
  const response = await api.get(path, { responseType: 'blob' });
  const url = URL.createObjectURL(response.data);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export async function fetchText(path) {
  const response = await api.get(path, { responseType: 'text', transformResponse: (d) => d });
  return response.data;
}
