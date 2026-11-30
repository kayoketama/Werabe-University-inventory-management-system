import type {
  InventoryRequestCreateRequest,
  InventoryRequestResponse,
  OperationResponse,
  RequestActionRequest,
} from '../types/api';
import { apiGet, apiPost } from './client';

export function getRequests(): Promise<InventoryRequestResponse[]> {
  return apiGet<InventoryRequestResponse[]>('/api/requests');
}

export function getRequest(id: number): Promise<InventoryRequestResponse> {
  return apiGet<InventoryRequestResponse>(`/api/requests/${encodeURIComponent(String(id))}`);
}

export function submitRequest(body: InventoryRequestCreateRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/requests', body);
}

export function approveRequest(id: number, body: RequestActionRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>(`/api/requests/${encodeURIComponent(String(id))}/approve`, body);
}

export function rejectRequest(id: number, body: RequestActionRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>(`/api/requests/${encodeURIComponent(String(id))}/reject`, body);
}

export function completeRequest(id: number, body: RequestActionRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>(`/api/requests/${encodeURIComponent(String(id))}/complete`, body);
}
