import type { OperationResponse, ReturnRequest, ReturnResponse } from '../types/api';
import { apiGet, apiPost } from './client';

export function getReturns(): Promise<ReturnResponse[]> {
  return apiGet<ReturnResponse[]>('/api/returns');
}

export function getReturn(id: number): Promise<ReturnResponse> {
  return apiGet<ReturnResponse>(`/api/returns/${encodeURIComponent(String(id))}`);
}

export function recordReturn(body: ReturnRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/returns', body);
}
