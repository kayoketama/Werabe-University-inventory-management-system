import type { LoginResponse } from '../types/api';

/**
 * Authentication storage for the React client.
 *
 * Only the fields returned by POST /api/auth/login are stored: token, userId,
 * username, roles and permissions. No password, password hash, JWT secret or
 * database value is ever written to localStorage.
 */

const TOKEN_KEY = 'werabe_auth_token';
const USER_KEY = 'werabe_auth_user';

export interface StoredAuth {
  token: string;
  userId: number;
  username: string;
  roles: string[];
  permissions: string[];
}

let unauthorizedHandler: (() => void) | null = null;

function toArray(value: unknown): string[] {
  return Array.isArray(value) ? value.filter((item): item is string => typeof item === 'string') : [];
}

export function saveSession(login: LoginResponse): StoredAuth {
  const session: StoredAuth = {
    token: login.token,
    userId: login.userId,
    username: login.username,
    roles: toArray(login.roles),
    permissions: toArray(login.permissions),
  };
  localStorage.setItem(TOKEN_KEY, session.token);
  localStorage.setItem(USER_KEY, JSON.stringify({
    userId: session.userId,
    username: session.username,
    roles: session.roles,
    permissions: session.permissions,
  }));
  return session;
}

export function getSession(): StoredAuth | null {
  const token = localStorage.getItem(TOKEN_KEY);
  if (!token) {
    return null;
  }
  try {
    const raw = localStorage.getItem(USER_KEY);
    const parsed: unknown = raw ? JSON.parse(raw) : {};
    const user = (parsed && typeof parsed === 'object' ? parsed : {}) as Record<string, unknown>;
    return {
      token,
      userId: typeof user.userId === 'number' ? user.userId : 0,
      username: typeof user.username === 'string' ? user.username : '',
      roles: toArray(user.roles),
      permissions: toArray(user.permissions),
    };
  } catch {
    // A corrupt user payload must not break token restoration.
    return { token, userId: 0, username: '', roles: [], permissions: [] };
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function clearSession(): void {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export function hasPermission(permission: string): boolean {
  return getSession()?.permissions.includes(permission) ?? false;
}

export function hasRole(role: string): boolean {
  return getSession()?.roles.includes(role) ?? false;
}

/** Registered by the application shell to clear React auth state on a 401. */
export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

export function notifyUnauthorized(): void {
  clearSession();
  unauthorizedHandler?.();
}
