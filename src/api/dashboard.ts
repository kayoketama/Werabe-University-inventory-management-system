import type { DashboardResponse } from '../types/api';
import { apiGet } from './client';

export function getDashboard(): Promise<DashboardResponse> {
  return apiGet<DashboardResponse>('/api/dashboard');
}
