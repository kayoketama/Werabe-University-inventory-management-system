/**
 * Structured developer debug logger for Werabe University Inventory System.
 * Active in Vite dev builds (`import.meta.env.DEV`) and silent in production.
 * Exposes `window.__WRU_DEBUG__` in dev mode for quick console inspection.
 */

const isDev = typeof import.meta !== 'undefined' && Boolean(import.meta.env?.DEV);

export type LogScope =
  | 'STORAGE'
  | 'ACTION'
  | 'AUTH'
  | 'INTEGRITY'
  | 'NAVIGATION'
  | 'ERROR_BOUNDARY';

export function debugLog(scope: LogScope, message: string, data?: unknown): void {
  if (!isDev) return;
  if (data !== undefined) {
    console.debug(`[WRU:${scope}] ${message}`, data);
  } else {
    console.debug(`[WRU:${scope}] ${message}`);
  }
}

export function debugWarn(scope: LogScope, message: string, data?: unknown): void {
  if (!isDev) return;
  if (data !== undefined) {
    console.warn(`[WRU:${scope}] ${message}`, data);
  } else {
    console.warn(`[WRU:${scope}] ${message}`);
  }
}

export function debugError(scope: LogScope, message: string, error?: unknown): void {
  console.error(`[WRU:${scope}] ${message}`, error ?? '');
}

export function registerDevDebugHandle(
  getState: () => unknown,
  resetState: () => void
): void {
  if (!isDev || typeof window === 'undefined') return;
  (window as unknown as Record<string, unknown>).__WRU_DEBUG__ = {
    getState,
    resetState,
    help: 'Use __WRU_DEBUG__.getState() to inspect live store state or __WRU_DEBUG__.resetState() to restore seed data.',
  };
}
