import type { OperationResponse, PurchaseCreateRequest, PurchaseResponse } from '../types/api';
import { apiGet, apiPost } from './client';

export function getPurchases(): Promise<PurchaseResponse[]> {
  return apiGet<PurchaseResponse[]>('/api/purchases');
}

export function getPurchase(id: number): Promise<PurchaseResponse> {
  return apiGet<PurchaseResponse>(`/api/purchases/${encodeURIComponent(String(id))}`);
}

export function recordPurchase(body: PurchaseCreateRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/purchases', body);
}
