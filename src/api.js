const API_BASE = (import.meta.env?.VITE_API_URL || '/api').replace(/\/+$/, '');

let refreshInFlight;
let currentAccessToken;

export function setCurrentAccessToken(token) {
  currentAccessToken = token;
}

export class ApiError extends Error {
  constructor(message, status, details) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.details = details;
  }
}

export async function apiRequest(path, { token, body, ...options } = {}) {
  const headers = new Headers(options.headers);
  if (body !== undefined) headers.set('Content-Type', 'application/json');
  const isAuthRequest = path.startsWith('/auth/');
  const activeToken = isAuthRequest ? null : currentAccessToken || token;
  if (activeToken) headers.set('Authorization', `Bearer ${activeToken}`);

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
    credentials: 'include',
    body: body === undefined ? options.body : JSON.stringify(body)
  });
  let payload = null;
  if (response.status !== 204 && response.headers.get('content-type')?.includes('application/json')) {
    payload = await response.json();
  }

  if (!response.ok) {
    if (response.status === 401 && activeToken && path !== '/auth/refresh') {
      const session = await refreshSession();
      return apiRequest(path, { ...options, body, token: session.accessToken });
    }
    throw new ApiError(
      payload?.message || `Request failed with status ${response.status}.`,
      response.status,
      payload?.errors
    );
  }
  if (response.status !== 204 && payload === null) {
    throw new ApiError('The server returned an unexpected response.', response.status);
  }
  return payload;
}

export function refreshSession() {
  if (!refreshInFlight) {
    refreshInFlight = apiRequest('/auth/refresh', { method: 'POST' })
      .then(session => {
        currentAccessToken = session.accessToken;
        return session;
      })
      .finally(() => { refreshInFlight = undefined; });
  }
  return refreshInFlight;
}
