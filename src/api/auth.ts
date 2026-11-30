import type { LoginRequest, LoginResponse } from '../types/api';
import { apiPost } from './client';
import { clearSession, getSession, saveSession, type StoredAuth } from './session';

/** Calls the real Spring Boot login endpoint and persists the returned session. */
export async function login(username: string, password: string): Promise<StoredAuth> {
  const body: LoginRequest = { username: username.trim(), password };
  const response = await apiPost<LoginResponse>('/api/auth/login', body, false);
  if (!response || typeof response.token !== 'string' || response.token.length === 0) {
    throw new Error('The server returned an invalid sign-in response.');
  }
  return saveSession(response);
}

export function logout(): void {
  clearSession();
}

export function currentAuth(): StoredAuth | null {
  return getSession();
}
