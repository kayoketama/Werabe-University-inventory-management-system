import { PersistedState } from '../services/storageService';
import {
  AppNotification,
  ItemCondition,
  ItemStatus,
  NavSection,
} from '../types/inventory';
import { debugWarn } from './logger';

/**
 * Computes canonical inventory status from live quantity, threshold, and condition.
 */
export function computeItemStatus(
  qty: number,
  minStock: number,
  condition: ItemCondition
): ItemStatus {
  if (condition === 'Damaged') return 'Damaged';
  if (qty <= 0) return 'Out of Stock';
  if (qty <= minStock) return 'Low Stock';
  return 'Available';
}

export function addDaysIso(dateIso: string, days: number): string {
  const d = new Date(dateIso);
  if (Number.isNaN(d.getTime())) return dateIso;
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

export function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

/**
 * Derives live alert notifications across all 9 operational categories.
 */
export function deriveNotifications(state: PersistedState): AppNotification[] {
  const list: AppNotification[] = [];
  const today = todayIso();

  state.items.forEach((item) => {
    if (item.quantity === 0) {
      list.push({
        id: `out-${item.id}`,
        category: 'OUT_OF_STOCK',
        title: `Out of Stock: ${item.itemName}`,
        message: `${item.itemCode} has 0 remaining units (Min: ${item.minStockLevel}).`,
        severity: 'critical',
        targetNav: 'inventory',
        targetItemId: item.id,
        date: item.lastUpdated,
      });
    } else if (item.quantity <= item.minStockLevel) {
      list.push({
        id: `low-${item.id}`,
        category: 'LOW_STOCK',
        title: `Low Stock: ${item.itemName}`,
        message: `${item.quantity} ${item.unit} remaining (Min level: ${item.minStockLevel}).`,
        severity: 'warning',
        targetNav: 'inventory',
        targetItemId: item.id,
        date: item.lastUpdated,
      });
    }
  });

  state.issued.forEach((iss) => {
    if (iss.status === 'Overdue' || (iss.status === 'Active' && iss.expectedReturnDate < today)) {
      const it = state.items.find((i) => i.id === iss.itemId);
      list.push({
        id: `overdue-iss-${iss.id}`,
        category: 'OVERDUE_ASSET',
        title: `Overdue Asset: ${it?.itemName ?? iss.assetCode ?? `#${iss.id}`}`,
        message: `${iss.assetCode ?? `AST-${iss.id}`} due back on ${iss.expectedReturnDate}.`,
        severity: 'critical',
        targetNav: 'issued-items',
        date: iss.expectedReturnDate,
      });
    }
  });

  state.requests.forEach((req) => {
    if (req.approvalStatus === 'Pending') {
      const it = state.items.find((i) => i.id === req.itemId);
      list.push({
        id: `pend-req-${req.id}`,
        category: 'PENDING_REQUEST',
        title: `Pending Request #${req.id}: ${it?.itemName ?? 'Item'}`,
        message: `${req.requesterName} requested ${req.quantity} unit(s) (${req.priority ?? 'Normal'}).`,
        severity: req.priority === 'Urgent' ? 'critical' : 'info',
        targetNav: 'requests',
        date: req.requestDate,
      });
    } else if (req.approvalStatus === 'Manager Approved') {
      const it = state.items.find((i) => i.id === req.itemId);
      list.push({
        id: `appr-req-${req.id}`,
        category: 'PENDING_APPROVAL',
        title: `Awaiting Inventory Approval #${req.id}`,
        message: `${it?.itemName ?? 'Item'} (${req.quantity}) manager-approved; awaiting store clearance.`,
        severity: 'warning',
        targetNav: 'requests',
        date: req.managerApprovalDate ?? req.requestDate,
      });
    }
  });

  state.purchases.forEach((po) => {
    if (po.workflowStatus === 'Pending') {
      list.push({
        id: `pend-po-${po.id}`,
        category: 'PENDING_APPROVAL',
        title: `Pending Purchase Order ${po.poNumber ?? po.invoiceNumber}`,
        message: `ETB ${po.totalAmount.toLocaleString()} awaiting procurement approval.`,
        severity: 'warning',
        targetNav: 'purchases',
        date: po.purchaseDate,
      });
    }
  });

  state.invoices.forEach((inv) => {
    if (
      inv.paymentStatus === 'OVERDUE' ||
      (inv.remainingAmount > 0 && inv.paymentStatus !== 'CANCELLED' && inv.dueDate < today)
    ) {
      list.push({
        id: `overdue-inv-${inv.id}`,
        category: 'OVERDUE_INVOICE',
        title: `Overdue Supplier Invoice ${inv.invoiceNumber}`,
        message: `ETB ${inv.remainingAmount.toLocaleString()} overdue since ${inv.dueDate}.`,
        severity: 'critical',
        targetNav: 'invoices',
        date: inv.dueDate,
      });
    } else if (inv.paymentStatus === 'UNPAID' || inv.paymentStatus === 'PARTIALLY PAID') {
      list.push({
        id: `unpaid-inv-${inv.id}`,
        category: 'UNPAID_INVOICE',
        title: `Unpaid Invoice ${inv.invoiceNumber}`,
        message: `Remaining balance: ETB ${inv.remainingAmount.toLocaleString()} (Due ${inv.dueDate}).`,
        severity: 'warning',
        targetNav: 'invoices',
        date: inv.dueDate,
      });
    }
  });

  state.damaged.forEach((d) => {
    if (d.status !== 'Resolved' && d.status !== 'Disposed') {
      const it = state.items.find((i) => i.id === d.itemId);
      list.push({
        id: `dmg-${d.id}`,
        category: 'DAMAGED_ASSET',
        title: `Damaged Asset: ${it?.itemName ?? d.assetCode ?? `#${d.id}`}`,
        message: `${d.quantity} unit(s) · ${d.damageType} · Status: ${d.status ?? 'Reported'}.`,
        severity: 'warning',
        targetNav: 'damaged-items',
        date: d.date,
      });
    }
  });

  state.lostAssets.forEach((l) => {
    if (l.investigationStatus !== 'Recovered' && l.investigationStatus !== 'Closed') {
      const it = state.items.find((i) => i.id === l.itemId);
      list.push({
        id: `lost-${l.id}`,
        category: 'LOST_ASSET',
        title: `Lost Asset Alert: ${l.lostCode}`,
        message: `${it?.itemName ?? l.assetCode} (${l.quantity}) — ${l.investigationStatus}.`,
        severity: 'critical',
        targetNav: 'lost-assets',
        date: l.reportedDate,
      });
    }
  });

  return list;
}

export interface GlobalSearchMatch {
  key: string;
  type: string;
  title: string;
  subtitle: string;
  targetNav: NavSection;
  itemId?: number;
  inventorySearch?: string;
}

export function searchEntities(state: PersistedState, rawQuery: string): GlobalSearchMatch[] {
  const q = rawQuery.trim().toLowerCase();
  if (!q) return [];
  const results: GlobalSearchMatch[] = [];

  state.items.forEach((i) => {
    if (
      i.itemName.toLowerCase().includes(q) ||
      i.itemCode.toLowerCase().includes(q) ||
      (i.barcode || '').toLowerCase().includes(q)
    ) {
      results.push({
        key: `item-${i.id}`,
        type: 'Item',
        title: `${i.itemCode} — ${i.itemName}`,
        subtitle: `Qty ${i.quantity} ${i.unit} · ${i.status} · ${i.location}`,
        targetNav: 'inventory',
        itemId: i.id,
      });
    }
  });

  state.categories.forEach((c) => {
    if (c.name.toLowerCase().includes(q)) {
      results.push({
        key: `cat-${c.id}`,
        type: 'Category',
        title: c.name,
        subtitle: c.description,
        targetNav: 'inventory',
        inventorySearch: c.name,
      });
    }
  });

  state.departments.forEach((d) => {
    if (d.name.toLowerCase().includes(q) || d.code.toLowerCase().includes(q)) {
      results.push({
        key: `dept-${d.id}`,
        type: 'Department',
        title: `${d.code} — ${d.name}`,
        subtitle: `${d.faculty} · Head: ${d.head}`,
        targetNav: 'department-inventory',
      });
    }
  });

  state.employees.forEach((e) => {
    if (e.fullName.toLowerCase().includes(q) || e.email.toLowerCase().includes(q)) {
      results.push({
        key: `emp-${e.id}`,
        type: 'Employee',
        title: e.fullName,
        subtitle: `${e.position} · ${e.email}`,
        targetNav: 'employees',
      });
    }
  });

  state.suppliers.forEach((s) => {
    if (s.companyName.toLowerCase().includes(q) || s.tin.toLowerCase().includes(q)) {
      results.push({
        key: `sup-${s.id}`,
        type: 'Supplier',
        title: s.companyName,
        subtitle: `TIN ${s.tin} · ${s.contactPerson}`,
        targetNav: 'suppliers',
      });
    }
  });

  state.invoices.forEach((inv) => {
    if (inv.invoiceNumber.toLowerCase().includes(q)) {
      results.push({
        key: `inv-${inv.id}`,
        type: 'Invoice',
        title: inv.invoiceNumber,
        subtitle: `ETB ${inv.totalAmount.toLocaleString()} · ${inv.paymentStatus}`,
        targetNav: 'invoices',
      });
    }
  });

  state.purchases.forEach((po) => {
    if ((po.poNumber || '').toLowerCase().includes(q) || po.invoiceNumber.toLowerCase().includes(q)) {
      results.push({
        key: `po-${po.id}`,
        type: 'Purchase',
        title: po.poNumber || po.invoiceNumber,
        subtitle: `ETB ${po.totalAmount.toLocaleString()} · ${po.workflowStatus || 'Received'}`,
        targetNav: 'purchases',
      });
    }
  });

  state.issued.forEach((iss) => {
    if ((iss.assetCode || '').toLowerCase().includes(q)) {
      results.push({
        key: `iss-${iss.id}`,
        type: 'Issued Asset',
        title: iss.assetCode || `AST-${iss.id}`,
        subtitle: `Status: ${iss.status} · Due ${iss.expectedReturnDate}`,
        targetNav: 'issued-items',
      });
    }
  });

  return results.slice(0, 12);
}

/**
 * Runs non-destructive invariant checks in dev mode to catch state corruption early.
 */
export function validateStateIntegrity(state: PersistedState): string[] {
  const issues: string[] = [];

  state.items.forEach((item) => {
    if (item.quantity < 0) {
      issues.push(`Negative stock detected on ${item.itemCode} (${item.quantity})`);
    }
  });

  state.invoices.forEach((inv) => {
    if (inv.paymentStatus !== 'CANCELLED') {
      const expectedRem = Math.max(0, Number((inv.totalAmount - inv.paidAmount).toFixed(2)));
      if (Math.abs(inv.remainingAmount - expectedRem) > 0.05) {
        issues.push(
          `Invoice ${inv.invoiceNumber} remainingAmount mismatch: ${inv.remainingAmount} vs ${expectedRem}`
        );
      }
    }
  });

  if (issues.length > 0) {
    debugWarn('INTEGRITY', `Detected ${issues.length} data invariant warning(s):`, issues);
  }
  return issues;
}
