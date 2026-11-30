import type { ApiErrorBody } from '../types/api';
import { getToken, notifyUnauthorized } from './session';

/**
 * Single HTTP entry point for the Spring Boot API.
 *
 * Responsibilities: base URL construction, JWT attachment, JSON handling,
 * consistent user-facing error messages and 401 session cleanup. Components
 * never build an API URL or set an Authorization header themselves.
 */

const DEFAULT_DEV_BASE_URL = 'http://localhost:18080';

function baseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL;
  const value = typeof configured === 'string' && configured.trim() ? configured.trim() : null;
  if (value) {
    return value.replace(/\/+$/, '');
  }
  if (import.meta.env.DEV) {
    return DEFAULT_DEV_BASE_URL;
  }
  throw new Error('VITE_API_BASE_URL must be set for production builds');
}

const FRIENDLY_MESSAGES: Record<number, string> = {
  400: 'The request could not be completed because some information is invalid. Please check your input.',
  401: 'Your session has expired. Please sign in again.',
  403: 'You do not have permission to perform this action.',
  404: 'The requested record could not be found.',
  409: 'This action conflicts with existing data. Please review and try again.',
  500: 'An unexpected server error occurred. Please try again later.',
  503: 'Server or database is temporarily unavailable. Please try again later.',
};

export class ApiClientError extends Error {
  readonly status: number;
  readonly error: string;

  constructor(status: number, error: string, message: string) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.error = error;
  }
}

export function isApiError(error: unknown, status?: number): error is ApiClientError {
  return error instanceof ApiClientError && (status === undefined || error.status === status);
}

/** Returns a safe, user-facing message; never SQL, stack traces or URLs. */
export function describeApiError(error: unknown): string {
  if (error instanceof ApiClientError) {
    return error.message;
  }
  if (error instanceof Error) {
    // Unexpected local errors are intentional-safe: never expose their text.
    return 'The request could not be completed. Please try again later.';
  }
  return 'Unable to reach the server. Please try again later.';
}

interface RequestOptions extends Omit<RequestInit, 'body'> {
  /** Protected by default; set false only for the public login endpoint. */
  auth?: boolean;
  body?: unknown;
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { auth = true, body, headers, ...rest } = options;
  const url = `${baseUrl()}${path.startsWith('/') ? path : `/${path}`}`;

  const requestHeaders = new Headers(headers);
  requestHeaders.set('Accept', 'application/json');
  if (body !== undefined) {
    requestHeaders.set('Content-Type', 'application/json');
  }
  if (auth) {
    const token = getToken();
    if (token) {
      requestHeaders.set('Authorization', `Bearer ${token}`);
    }
  }

  let response: Response;
  try {
    response = await fetch(url, {
      ...rest,
      headers: requestHeaders,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiClientError(0, 'Network Error', 'Unable to reach the server. Please try again later.');
  }

  if (response.status === 401) {
    notifyUnauthorized();
  }

  if (response.status === 204) {
    return undefined as T;
  }

  let payload: unknown = null;
  const text = await response.text();
  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      payload = null;
    }
  }

  if (!response.ok) {
    const apiBody = (payload && typeof payload === 'object' ? payload : {}) as Partial<ApiErrorBody>;
    const message = FRIENDLY_MESSAGES[response.status]
      ?? 'The request could not be completed. Please try again later.';
    throw new ApiClientError(response.status, apiBody.error ?? 'Request Failed', message);
  }

  return payload as T;
}

export function apiGet<T>(path: string, auth = true): Promise<T> {
  return request<T>(path, { method: 'GET', auth });
}

export function apiPost<T>(path: string, body?: unknown, auth = true): Promise<T> {
  return request<T>(path, { method: 'POST', body, auth });
}

export function apiPut<T>(path: string, body?: unknown): Promise<T> {
  return request<T>(path, { method: 'PUT', body });
}

export function apiPatch<T>(path: string, body?: unknown): Promise<T> {
  return request<T>(path, { method: 'PATCH', body });
}
