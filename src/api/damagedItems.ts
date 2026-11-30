import type { DamagedItemRequest, DamagedItemResponse, OperationResponse } from '../types/api';
import { apiGet, apiPost } from './client';

export function getDamagedItems(): Promise<DamagedItemResponse[]> {
  return apiGet<DamagedItemResponse[]>('/api/damaged-items');
}

export function getDamagedItem(id: number): Promise<DamagedItemResponse> {
  return apiGet<DamagedItemResponse>(`/api/damaged-items/${encodeURIComponent(String(id))}`);
}

export function recordDamage(body: DamagedItemRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/damaged-items', body);
}
