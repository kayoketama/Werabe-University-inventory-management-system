import type { ItemResponse } from '../types/api';
import { apiGet } from './client';

export function getItems(): Promise<ItemResponse[]> {
  return apiGet<ItemResponse[]>('/api/items');
}

export function getItem(id: number): Promise<ItemResponse> {
  return apiGet<ItemResponse>(`/api/items/${encodeURIComponent(String(id))}`);
}
