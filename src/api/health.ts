import { apiGet } from './client';

export interface HealthResponse {
  status: string;
  service?: string;
  database?: string;
}

/** Public endpoints; called without an Authorization header. */
export function getHealth(): Promise<HealthResponse> {
  return apiGet<HealthResponse>('/api/health', false);
}

export function getDatabaseHealth(): Promise<HealthResponse> {
  return apiGet<HealthResponse>('/api/health/db', false);
}
