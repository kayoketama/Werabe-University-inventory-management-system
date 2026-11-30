import type {
  CategoryResponse,
  DepartmentResponse,
  EmployeeResponse,
  PermissionResponse,
  RoleResponse,
  SupplierResponse,
  UserResponse,
} from '../types/api';
import { apiGet } from './client';

export function getCategories(): Promise<CategoryResponse[]> {
  return apiGet<CategoryResponse[]>('/api/categories');
}

export function getCategory(id: number): Promise<CategoryResponse> {
  return apiGet<CategoryResponse>(`/api/categories/${encodeURIComponent(String(id))}`);
}

export function getDepartments(): Promise<DepartmentResponse[]> {
  return apiGet<DepartmentResponse[]>('/api/departments');
}

export function getDepartment(id: number): Promise<DepartmentResponse> {
  return apiGet<DepartmentResponse>(`/api/departments/${encodeURIComponent(String(id))}`);
}

export function getEmployees(): Promise<EmployeeResponse[]> {
  return apiGet<EmployeeResponse[]>('/api/employees');
}

export function getEmployee(id: number): Promise<EmployeeResponse> {
  return apiGet<EmployeeResponse>(`/api/employees/${encodeURIComponent(String(id))}`);
}

export function getSuppliers(): Promise<SupplierResponse[]> {
  return apiGet<SupplierResponse[]>('/api/suppliers');
}

export function getSupplier(id: number): Promise<SupplierResponse> {
  return apiGet<SupplierResponse>(`/api/suppliers/${encodeURIComponent(String(id))}`);
}

export function getUsers(): Promise<UserResponse[]> {
  return apiGet<UserResponse[]>('/api/users');
}

export function getUser(id: number): Promise<UserResponse> {
  return apiGet<UserResponse>(`/api/users/${encodeURIComponent(String(id))}`);
}

export function getRoles(): Promise<RoleResponse[]> {
  return apiGet<RoleResponse[]>('/api/roles');
}

export function getRole(id: number): Promise<RoleResponse> {
  return apiGet<RoleResponse>(`/api/roles/${encodeURIComponent(String(id))}`);
}

export function getPermissions(): Promise<PermissionResponse[]> {
  return apiGet<PermissionResponse[]>('/api/permissions');
}

export function getPermission(id: number): Promise<PermissionResponse> {
  return apiGet<PermissionResponse>(`/api/permissions/${encodeURIComponent(String(id))}`);
}
