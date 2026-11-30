import type {
  OperationResponse,
  PasswordChangeRequest,
  UserCreateRequest,
  UserResponse,
  UserUpdateRequest,
} from '../types/api';
import { apiGet, apiPatch, apiPost, apiPut } from './client';

export { getUser, getUsers } from './catalog';

export function createUser(body: UserCreateRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/users', body);
}

export function updateUser(id: number, body: UserUpdateRequest): Promise<OperationResponse> {
  return apiPut<OperationResponse>(`/api/users/${encodeURIComponent(String(id))}`, body);
}

export function changePassword(id: number, body: PasswordChangeRequest): Promise<OperationResponse> {
  return apiPatch<OperationResponse>(`/api/users/${encodeURIComponent(String(id))}/password`, body);
}
