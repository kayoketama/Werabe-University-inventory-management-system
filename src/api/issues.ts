import type { IssueRequest, IssueResponse, OperationResponse } from '../types/api';
import { apiGet, apiPost } from './client';

export function getIssues(): Promise<IssueResponse[]> {
  return apiGet<IssueResponse[]>('/api/issues');
}

export function getIssue(id: number): Promise<IssueResponse> {
  return apiGet<IssueResponse>(`/api/issues/${encodeURIComponent(String(id))}`);
}

export function createIssue(body: IssueRequest): Promise<OperationResponse> {
  return apiPost<OperationResponse>('/api/issues', body);
}
