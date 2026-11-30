import type { OperationResponse, StockInRequest, StockOutRequest, StockTransactionResponse } from '../types/api';
import { apiGet, apiPost } from './client';

export function getStock(): Promise<StockTransactionResponse[]> {
  return apiGet<StockTransactionResponse[]>('/api/stock');
}

export function getStockTransaction(id: number): Promise<StockTransactionResponse> {
  return apiGet<StockTransactionResponse>(`/api/stock/${encodeURIComponent(String(id))}`);
}

export function stockIn(body: StockInRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/stock/in', body);
}

export function stockOut(body: StockOutRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/stock/out', body);
}
