import type { DashboardResponse, ReportResponse } from '../types/api';
import { apiGet } from './client';

/** Exact slugs accepted by the STEP 12 report API. No other value is sent. */
export const REPORT_SLUGS = [
  'inventory',
  'inventory-by-department',
  'department-inventory',
  'inventory-by-category',
  'low-stock',
  'out-of-stock',
  'stock-in',
  'stock-out',
  'purchases',
  'supplier-purchases',
  'issues',
  'returns',
  'damaged-items',
  'valuation',
  'audit-log',
] as const;

export type ReportSlug = (typeof REPORT_SLUGS)[number];

export const REPORT_LABELS: Record<ReportSlug, string> = {
  inventory: 'Complete Inventory',
  'inventory-by-department': 'Inventory by Department',
  'department-inventory': 'Department Inventory',
  'inventory-by-category': 'Inventory by Category',
  'low-stock': 'Low Stock',
  'out-of-stock': 'Out of Stock',
  'stock-in': 'Stock In',
  'stock-out': 'Stock Out',
  purchases: 'Purchases',
  'supplier-purchases': 'Supplier Purchases',
  issues: 'Issued Items',
  returns: 'Returned Items',
  'damaged-items': 'Damaged Items',
  valuation: 'Inventory Valuation',
  'audit-log': 'Audit Log',
};

/** Report dashboard uses the dedicated STEP 12 endpoint, not /api/dashboard. */
export function getReportDashboard(): Promise<DashboardResponse> {
  return apiGet<DashboardResponse>('/api/reports/dashboard');
}

export function getReport(slug: ReportSlug): Promise<ReportResponse> {
  return apiGet<ReportResponse>(`/api/reports/${slug}`);
}
