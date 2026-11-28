import {
  INITIAL_AUDIT_LOGS,
  INITIAL_AUDITS,
  INITIAL_CATEGORIES,
  INITIAL_DAMAGED,
  INITIAL_DEPARTMENTS,
  INITIAL_EMPLOYEES,
  INITIAL_INVOICES,
  INITIAL_ISSUED,
  INITIAL_ITEMS,
  INITIAL_LOST_ASSETS,
  INITIAL_PAYMENTS,
  INITIAL_PURCHASES,
  INITIAL_REQUESTS,
  INITIAL_RETURNED,
  INITIAL_SUPPLIERS,
  INITIAL_TRANSACTIONS,
  INITIAL_USERS,
} from '../data/seedData';
import {
  AppUser,
  AuditLogEntry,
  Category,
  DamagedAsset,
  Department,
  Employee,
  InventoryAuditRecord,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  LostAsset,
  PurchaseRecord,
  ReturnedAsset,
  StockTransaction,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
} from '../types/inventory';
import { debugError, debugLog, debugWarn } from '../utils/logger';

export const STORAGE_KEY = 'werabe_inventory_state_v1';

export interface PersistedState {
  users: AppUser[];
  categories: Category[];
  departments: Department[];
  employees: Employee[];
  suppliers: Supplier[];
  items: InventoryItem[];
  purchases: PurchaseRecord[];
  invoices: SupplierInvoice[];
  payments: SupplierPayment[];
  transactions: StockTransaction[];
  issued: IssuedAsset[];
  returned: ReturnedAsset[];
  damaged: DamagedAsset[];
  lostAssets: LostAsset[];
  audits: InventoryAuditRecord[];
  requests: InventoryRequest[];
  auditLogs: AuditLogEntry[];
  readNotificationIds: string[];
}

export function getDefaultState(): PersistedState {
  return {
    users: INITIAL_USERS,
    categories: INITIAL_CATEGORIES,
    departments: INITIAL_DEPARTMENTS,
    employees: INITIAL_EMPLOYEES,
    suppliers: INITIAL_SUPPLIERS,
    items: INITIAL_ITEMS,
    purchases: INITIAL_PURCHASES,
    invoices: INITIAL_INVOICES,
    payments: INITIAL_PAYMENTS,
    transactions: INITIAL_TRANSACTIONS,
    issued: INITIAL_ISSUED,
    returned: INITIAL_RETURNED,
    damaged: INITIAL_DAMAGED,
    lostAssets: INITIAL_LOST_ASSETS,
    audits: INITIAL_AUDITS,
    requests: INITIAL_REQUESTS,
    auditLogs: INITIAL_AUDIT_LOGS,
    readNotificationIds: [],
  };
}

/**
 * Hydrates state from localStorage while safely merging missing arrays/fields
 * from newer schema versions so legacy browser storage never crashes the app.
 */
export function loadState(): PersistedState {
  const defaults = getDefaultState();
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      debugLog('STORAGE', 'No saved state found; using Werabe seed dataset.');
      return defaults;
    }

    const parsed = JSON.parse(raw) as Partial<PersistedState>;
    const hydrated: PersistedState = {
      users: parsed.users?.length ? parsed.users : defaults.users,
      categories: parsed.categories?.length ? parsed.categories : defaults.categories,
      departments: parsed.departments?.length ? parsed.departments : defaults.departments,
      employees: parsed.employees?.length ? parsed.employees : defaults.employees,
      suppliers: parsed.suppliers?.length ? parsed.suppliers : defaults.suppliers,
      items: parsed.items?.length ? parsed.items : defaults.items,
      purchases: parsed.purchases ?? defaults.purchases,
      invoices: parsed.invoices ?? defaults.invoices,
      payments: parsed.payments ?? defaults.payments,
      transactions: parsed.transactions ?? defaults.transactions,
      issued: parsed.issued ?? defaults.issued,
      returned: parsed.returned ?? defaults.returned,
      damaged: parsed.damaged ?? defaults.damaged,
      lostAssets: parsed.lostAssets ?? defaults.lostAssets,
      audits: parsed.audits ?? defaults.audits,
      requests: parsed.requests ?? defaults.requests,
      auditLogs: parsed.auditLogs ?? defaults.auditLogs,
      readNotificationIds: parsed.readNotificationIds ?? [],
    };
    debugLog('STORAGE', 'Loaded persisted state', {
      items: hydrated.items.length,
      purchases: hydrated.purchases.length,
      invoices: hydrated.invoices.length,
    });
    return hydrated;
  } catch (err) {
    debugWarn('STORAGE', 'Failed to parse localStorage state; falling back to defaults.', err);
    return defaults;
  }
}

export function saveState(state: PersistedState): void {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch (err) {
    debugError('STORAGE', 'Failed to persist state to localStorage (quota or privacy mode).', err);
  }
}

export function clearAndResetState(): PersistedState {
  try {
    localStorage.removeItem(STORAGE_KEY);
  } catch (err) {
    debugError('STORAGE', 'Failed to clear localStorage key.', err);
  }
  const fresh = getDefaultState();
  debugLog('STORAGE', 'Reset state back to seed dataset.');
  return fresh;
}
