import { readToken } from '@/lib/token-store';

const BASE = (process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080/api/v1').replace(/\/+$/, '');

export class ApiError extends Error {
  code: string;
  status: number;

  constructor(code: string, message: string, status: number) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
    this.status = status;
  }
}

type QueryValue = string | number | boolean | undefined | null;

function buildQuery(query?: Record<string, QueryValue>): string {
  if (!query) {
    return '';
  }
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== null && value !== '') {
      params.append(key, String(value));
    }
  }
  const qs = params.toString();
  return qs ? `?${qs}` : '';
}

let sessionEpoch = 0;
let sessionController = new AbortController();

/** Advances the active session epoch and aborts all in-flight API requests. */
export function resetRequestSession(): number {
  sessionEpoch += 1;
  sessionController.abort();
  sessionController = new AbortController();
  return sessionEpoch;
}

export function getRequestSessionEpoch(): number {
  return sessionEpoch;
}

function linkAbortSignals(a: AbortSignal, b?: AbortSignal): { signal: AbortSignal; cleanup: () => void } {
  if (!b) {
    return { signal: a, cleanup: () => undefined };
  }
  const combined = new AbortController();
  const abort = () => combined.abort();
  if (a.aborted || b.aborted) {
    combined.abort();
    return { signal: combined.signal, cleanup: () => undefined };
  }
  a.addEventListener('abort', abort, { once: true });
  b.addEventListener('abort', abort, { once: true });
  return {
    signal: combined.signal,
    cleanup: () => {
      a.removeEventListener('abort', abort);
      b.removeEventListener('abort', abort);
    },
  };
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  formData?: FormData;
  query?: Record<string, QueryValue>;
  headers?: Record<string, string>;
  signal?: AbortSignal;
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, formData, query, headers: extraHeaders, signal: callerSignal } = options;
  const epoch = sessionEpoch;
  const { signal, cleanup } = linkAbortSignals(sessionController.signal, callerSignal);
  const ensureSameSession = () => {
    if (epoch !== sessionEpoch || signal.aborted) {
      throw new ApiError('SESSION_CHANGED', 'Session changed. Request was cancelled.', 0);
    }
  };
  try {
    const headers: Record<string, string> = { ...(extraHeaders ?? {}) };
    const token = await readToken();
    ensureSameSession();
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
    let payload: BodyInit | undefined;
    if (formData) {
      payload = formData;
    } else if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      payload = JSON.stringify(body);
    }

    let response: Response;
    try {
      response = await fetch(`${BASE}${path}${buildQuery(query)}`, {
        method,
        headers,
        body: payload,
        signal,
      });
    } catch {
      ensureSameSession();
      throw new ApiError('NETWORK', 'Could not reach the server. Check your connection and try again.', 0);
    }
    ensureSameSession();

    if (!response.ok) {
      let code = `HTTP_${response.status}`;
      let message = '';
      try {
        const raw = await response.text();
        if (raw) {
          try {
            const parsed = JSON.parse(raw) as { code?: string; message?: string };
            code = parsed.code ?? code;
            message = parsed.message ?? '';
          } catch {
            message = raw.slice(0, 200);
          }
        }
      } catch {
        // ignore body read failures
      }
      ensureSameSession();
      if (!message) {
        message = statusMessage(response.status);
      }
      throw new ApiError(code, message, response.status);
    }

    if (response.status === 204) {
      return undefined as T;
    }
    const text = await response.text();
    ensureSameSession();
    if (!text) {
      return undefined as T;
    }
    return JSON.parse(text) as T;
  } finally {
    cleanup();
  }
}

function statusMessage(status: number): string {
  switch (status) {
    case 400:
      return 'The request was invalid. Please check the entered values.';
    case 401:
      return 'Your session has expired. Please sign in again.';
    case 403:
      return 'You do not have permission to perform this action.';
    case 404:
      return 'The requested record was not found.';
    case 409:
      return 'The change conflicts with existing data, for example a duplicate hearing date.';
    default:
      return `The server reported an error (${status}).`;
  }
}

export const api = {
  get: <T>(path: string, query?: Record<string, QueryValue>, signal?: AbortSignal) =>
    request<T>(path, { query, signal }),
  post: <T>(path: string, body?: unknown, signal?: AbortSignal, headers?: Record<string, string>) =>
    request<T>(path, { method: 'POST', body, headers, signal }),
  postForm: <T>(path: string, formData: FormData, signal?: AbortSignal) =>
    request<T>(path, { method: 'POST', formData, signal }),
  put: <T>(path: string, body?: unknown, signal?: AbortSignal) =>
    request<T>(path, { method: 'PUT', body, signal }),
  patch: <T>(path: string, body?: unknown, signal?: AbortSignal) =>
    request<T>(path, { method: 'PATCH', body, signal }),
  delete: <T>(path: string, signal?: AbortSignal) =>
    request<T>(path, { method: 'DELETE', signal }),
  getText: async (path: string, query?: Record<string, QueryValue>, signal?: AbortSignal): Promise<string> => {
    const token = await readToken();
    const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
    const response = await fetch(`${BASE}${path}${buildQuery(query)}`, { headers, signal });
    if (!response.ok) {
      throw new ApiError(`HTTP_${response.status}`, statusMessage(response.status), response.status);
    }
    return response.text();
  },
  getBlob: async (path: string, query?: Record<string, QueryValue>, signal?: AbortSignal): Promise<Blob> => {
    const token = await readToken();
    const headers: Record<string, string> = token ? { Authorization: `Bearer ${token}` } : {};
    const response = await fetch(`${BASE}${path}${buildQuery(query)}`, { headers, signal });
    if (!response.ok) {
      let code = `HTTP_${response.status}`;
      let message = '';
      try {
        const raw = await response.text();
        if (raw) {
          const parsed = JSON.parse(raw) as { code?: string; message?: string };
          code = parsed.code ?? code;
          message = parsed.message ?? '';
        }
      } catch {
        // ignore body parse errors
      }
      throw new ApiError(code, message || statusMessage(response.status), response.status);
    }
    return response.blob();
  },
};

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message;
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return 'Something went wrong. Please try again.';
}

export function isAuthError(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401;
}

export const API_BASE = BASE;
