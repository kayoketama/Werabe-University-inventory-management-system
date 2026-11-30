import type {
  Category,
  DamagedAsset,
  Department,
  Employee,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  PurchaseRecord,
  ReturnedAsset,
  StockTransaction,
  Supplier,
} from '../types/inventory';
import type { AppUser } from '../types/inventory';
import type { DashboardResponse, PermissionResponse, RoleResponse } from '../types/api';
import { getDashboard } from './dashboard';
import { getItems } from './items';
import { mapCategory, mapDamaged, mapDepartment, mapEmployee, mapIssue, mapItem, mapPurchase, mapRequest, mapReturn, mapStockTransaction, mapSupplier, mapUser } from './mappers';
import { getCategories, getDepartments, getEmployees, getPermissions, getRoles, getSuppliers, getUsers } from './catalog';
import { getStock } from './stock';
import { getIssues } from './issues';
import { getReturns } from './returns';
import { getDamagedItems } from './damagedItems';
import { getRequests } from './requests';
import { getPurchases } from './purchases';

/**
 * Loads every read-only resource the React shell consumes from the real API.
 * A failed resource (for example /api/users without USER_ADMIN) keeps the
 * previous local value instead of clearing the page or fabricating data.
 */
export interface ApiSnapshot {
  items?: InventoryItem[];
  categories?: Category[];
  departments?: Department[];
  employees?: Employee[];
  suppliers?: Supplier[];
  transactions?: StockTransaction[];
  issued?: IssuedAsset[];
  returned?: ReturnedAsset[];
  damaged?: DamagedAsset[];
  requests?: InventoryRequest[];
  purchases?: PurchaseRecord[];
  users?: AppUser[];
  roles?: RoleResponse[];
  permissions?: PermissionResponse[];
  dashboard?: DashboardResponse;
  failures: number[];
}

export async function loadApiSnapshot(): Promise<ApiSnapshot> {
  const snapshot: ApiSnapshot = { failures: [] };

  const tasks: Array<{ key: keyof Omit<ApiSnapshot, 'failures'>; run: () => Promise<unknown> }> = [
    { key: 'dashboard', run: () => getDashboard() },
    { key: 'items', run: () => getItems().then((rows) => rows.map(mapItem)) },
    { key: 'categories', run: () => getCategories().then((rows) => rows.map(mapCategory)) },
    { key: 'departments', run: () => getDepartments().then((rows) => rows.map(mapDepartment)) },
    { key: 'employees', run: () => getEmployees().then((rows) => rows.map(mapEmployee)) },
    { key: 'suppliers', run: () => getSuppliers().then((rows) => rows.map(mapSupplier)) },
    { key: 'transactions', run: () => getStock().then((rows) => rows.map(mapStockTransaction)) },
    { key: 'issued', run: () => getIssues().then((rows) => rows.map(mapIssue)) },
    { key: 'returned', run: () => getReturns().then((rows) => rows.map(mapReturn)) },
    { key: 'damaged', run: () => getDamagedItems().then((rows) => rows.map(mapDamaged)) },
    { key: 'requests', run: () => getRequests().then((rows) => rows.map(mapRequest)) },
    { key: 'purchases', run: () => getPurchases().then((rows) => rows.map(mapPurchase).filter((p): p is PurchaseRecord => p !== null)) },
    { key: 'users', run: () => getUsers().then((rows) => rows.map(mapUser)) },
    { key: 'roles', run: () => getRoles() },
    { key: 'permissions', run: () => getPermissions() },
  ];

  const settled = await Promise.allSettled(tasks.map((task) => task.run()));

  settled.forEach((result, index) => {
    const key = tasks[index].key;
    if (result.status === 'fulfilled') {
      // The cast is safe: each task maps to the type named by its key.
      (snapshot as unknown as Record<string, unknown>)[key] = result.value;
    } else {
      const status = result.reason && typeof result.reason === 'object' && 'status' in result.reason
        ? Number((result.reason as { status: unknown }).status)
        : 0;
      snapshot.failures.push(status);
    }
  });

  return snapshot;
}
