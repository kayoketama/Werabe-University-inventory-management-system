import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { currentAuth, login as apiLogin, logout as apiLogout } from '../api/auth';
import { describeApiError } from '../api/client';
import * as stockApi from '../api/stock';
import * as issueApi from '../api/issues';
import * as returnApi from '../api/returns';
import * as damageApi from '../api/damagedItems';
import * as requestApi from '../api/requests';
import * as purchaseApi from '../api/purchases';
import * as userApi from '../api/users';
import { loadApiSnapshot } from '../api/snapshot';
import { setUnauthorizedHandler, type StoredAuth } from '../api/session';
import type { DashboardResponse, PermissionResponse, RoleResponse } from '../types/api';
import {
  ActionActor,
  ActionResult,
  addItemAction,
  appendAudit,
  cancelInvoiceAction,
  createInvoiceAction,
  deleteCategoryAction,
  deleteDepartmentAction,
  deleteEmployeeAction,
  deleteItemAction,
  deleteSupplierAction,
  issueItemAction,
  markIssueStatusAction,
  recordAuditAction,
  recordDamageAction,
  recordPaymentAction,
  recordPurchaseAction,
  recordReturnAction,
  reportLostAction,
  saveCategoryAction,
  saveDepartmentAction,
  saveEmployeeAction,
  saveSupplierAction,
  saveUserAction,
  stockInAction,
  stockOutAction,
  submitRequestAction,
  transitionPurchaseAction,
  updateDamageStatusAction,
  updateItemAction,
  updateLostStatusAction,
  updatePurchaseAction,
  updateRequestStatusAction,
} from '../services/inventoryActions';
import {
  clearAndResetState,
  loadState,
  PersistedState,
  saveState,
} from '../services/storageService';
import {
  AppUser,
  Category,
  DamagedAsset,
  DamageStatusOption,
  Department,
  Employee,
  InventoryAuditRecord,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  ItemCondition,
  LostAsset,
  LostInvestigationStatus,
  PurchaseRecord,
  PurchaseWorkflowStatus,
  RequestApprovalStatus,
  ReturnedAsset,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
  UserRole,
} from '../types/inventory';
import { deriveNotifications, validateStateIntegrity } from '../utils/inventoryMath';
import { debugLog, registerDevDebugHandle } from '../utils/logger';

export interface ToastMessage {
  text: string;
  tone: 'success' | 'error';
}

export type ApiLoadStatus = 'idle' | 'loading' | 'ready' | 'error';

const UI_ROLES: UserRole[] = ['ADMIN', 'INVENTORY_MANAGER', 'DEPARTMENT_MANAGER', 'STAFF'];

export function useInventoryStore() {
  const [state, setState] = useState<PersistedState>(() => loadState());
  const [auth, setAuth] = useState<StoredAuth | null>(() => currentAuth());
  const [apiStatus, setApiStatus] = useState<ApiLoadStatus>(() => (currentAuth() ? 'loading' : 'idle'));
  const [apiError, setApiError] = useState<string | null>(null);
  const [apiDashboard, setApiDashboard] = useState<DashboardResponse | null>(null);
  const [apiRoles, setApiRoles] = useState<RoleResponse[]>([]);
  const [apiPermissions, setApiPermissions] = useState<PermissionResponse[]>([]);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const stateRef = useRef(state);
  stateRef.current = state;

  // The API token is the only source of authenticated identity.
  const currentUser = useMemo<AppUser | null>(() => {
    if (!auth) return null;
    const role = UI_ROLES.find((candidate) => auth.roles.includes(candidate)) ?? 'STAFF';
    return {
      id: auth.userId,
      username: auth.username,
      fullName: auth.username,
      email: '',
      phone: '',
      departmentId: null,
      role,
      status: 'Active',
    };
  }, [auth]);

  const showToast = useCallback((text: string, tone: 'success' | 'error' = 'success') => {
    setToast({ text, tone });
    window.setTimeout(() => setToast(null), 3200);
  }, []);

  useEffect(() => {
    saveState(state);
    validateStateIntegrity(state);
  }, [state]);

  useEffect(() => {
    registerDevDebugHandle(
      () => stateRef.current,
      () => {
        setState(clearAndResetState());
        showToast('Dataset restored to Werabe University seed state.');
      }
    );
  }, [showToast]);

  const actor: ActionActor = useMemo(
    () => ({
      username: currentUser?.username ?? 'system',
      fullName: currentUser?.fullName ?? 'System Officer',
    }),
    [currentUser]
  );

  /**
   * Executes a pure action against latest state, logs action telemetry in DEV,
   * updates state when valid, displays toast feedback, and returns optional form error string.
   */
  const runAction = useCallback(
    (actionName: string, executor: (prev: PersistedState) => ActionResult): string | null => {
      const result = executor(stateRef.current);
      if (result.error) {
        debugLog('ACTION', `${actionName} rejected`, { error: result.error });
        if (result.toast) showToast(result.toast.text, result.toast.tone);
        return result.error;
      }
      debugLog('ACTION', `${actionName} committed`);
      setState(result.nextState);
      if (result.toast) showToast(result.toast.text, result.toast.tone);
      return null;
    },
    [showToast]
  );

  const notifications = useMemo(() => deriveNotifications(state), [state]);
  const unreadNotificationsCount = useMemo(
    () => notifications.filter((n) => !state.readNotificationIds.includes(n.id)).length,
    [notifications, state.readNotificationIds]
  );

  /** Loads the real API snapshot into the existing view state. */
  const hydrateFromApi = useCallback(async (silent = false) => {
    if (!silent) {
      setApiStatus('loading');
    }
    setApiError(null);
    try {
      const snapshot = await loadApiSnapshot();
      setState((prev) => ({
        ...prev,
        ...(snapshot.items ? { items: snapshot.items } : {}),
        ...(snapshot.categories ? { categories: snapshot.categories } : {}),
        ...(snapshot.departments ? { departments: snapshot.departments } : {}),
        ...(snapshot.employees ? { employees: snapshot.employees } : {}),
        ...(snapshot.suppliers ? { suppliers: snapshot.suppliers } : {}),
        ...(snapshot.transactions ? { transactions: snapshot.transactions } : {}),
        ...(snapshot.issued ? { issued: snapshot.issued } : {}),
        ...(snapshot.returned ? { returned: snapshot.returned } : {}),
        ...(snapshot.damaged ? { damaged: snapshot.damaged } : {}),
        ...(snapshot.requests ? { requests: snapshot.requests } : {}),
        ...(snapshot.purchases ? { purchases: snapshot.purchases } : {}),
        ...(snapshot.users ? { users: snapshot.users } : {}),
      }));
      setApiDashboard(snapshot.dashboard ?? null);
      setApiRoles(snapshot.roles ?? []);
      setApiPermissions(snapshot.permissions ?? []);
      const hasOutage = snapshot.failures.some((status) => status === 0 || status >= 500);
      if (snapshot.failures.includes(401)) {
        setApiStatus('idle');
        return;
      }
      if (hasOutage) {
        setApiStatus('error');
        setApiError('Server or database is temporarily unavailable. Please try again later.');
        return;
      }
      setApiStatus('ready');
    } catch (error) {
      setApiStatus('error');
      setApiError(describeApiError(error));
    }
  }, []);

  useEffect(() => {
    if (auth) {
      void hydrateFromApi();
    }
  }, [auth, hydrateFromApi]);

  const clearAuthState = useCallback(() => {
    apiLogout();
    setAuth(null);
    setApiDashboard(null);
    setApiRoles([]);
    setApiPermissions([]);
    setApiStatus('idle');
    setApiError(null);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(clearAuthState);
    return () => setUnauthorizedHandler(null);
  }, [clearAuthState]);

  const login = useCallback(
    async (username: string, password: string): Promise<string | null> => {
      try {
        const session = await apiLogin(username, password);
        debugLog('AUTH', `Signed in as ${session.username}`);
        setAuth(session);
        setState((prev) => ({
          ...prev,
          auditLogs: appendAudit(
            prev,
            session.username,
            'LOGIN',
            `${session.username} signed in`,
            session.username
          ),
        }));
        showToast(`Welcome back, ${session.username}.`);
        return null;
      } catch (error) {
        return describeApiError(error);
      }
    },
    [showToast]
  );

  const logout = useCallback(() => {
    if (currentUser) {
      debugLog('AUTH', `Signed out ${currentUser.username}`);
      setState((prev) => ({
        ...prev,
        auditLogs: appendAudit(
          prev,
          currentUser.username,
          'LOGOUT',
          `${currentUser.username} signed out.`,
          currentUser.username
        ),
      }));
    }
    clearAuthState();
  }, [currentUser, clearAuthState]);

  /** Sends a write through the real API, then refreshes all read-only views. */
  const runApiMutation = useCallback(
    async (label: string, call: () => Promise<unknown>): Promise<string | null> => {
      try {
        await call();
        await hydrateFromApi(true);
        showToast(`${label} saved.`);
        return null;
      } catch (error) {
        const message = describeApiError(error);
        showToast(message, 'error');
        return message;
      }
    },
    [hydrateFromApi, showToast]
  );

  const resetToSeedData = useCallback(() => {
    setState(clearAndResetState());
    showToast('Dataset restored to Werabe University seed state.');
  }, [showToast]);

  const markNotificationRead = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      readNotificationIds: prev.readNotificationIds.includes(id)
        ? prev.readNotificationIds
        : [...prev.readNotificationIds, id],
    }));
  }, []);

  const markAllNotificationsRead = useCallback(() => {
    setState((prev) => ({
      ...prev,
      readNotificationIds: Array.from(
        new Set([...prev.readNotificationIds, ...notifications.map((n) => n.id)])
      ),
    }));
  }, [notifications]);

  return {
    state,
    currentUser,
    auth,
    apiStatus,
    apiError,
    apiDashboard,
    apiRoles,
    apiPermissions,
    retryApiLoad: hydrateFromApi,
    forceLogout: clearAuthState,
    toast,
    notifications,
    unreadNotificationsCount,
    showToast,
    login,
    logout,
    resetToSeedData,
    markNotificationRead,
    markAllNotificationsRead,

    addItem: (input: Omit<InventoryItem, 'id' | 'status' | 'lastUpdated'>) =>
      runAction('addItem', (prev) => addItemAction(prev, actor, input)),
    updateItem: (updated: InventoryItem) =>
      runAction('updateItem', (prev) => updateItemAction(prev, actor, updated)),
    deleteItem: (id: number) => {
      runAction('deleteItem', (prev) => deleteItemAction(prev, actor, id));
    },

    saveCategory: (cat: Omit<Category, 'id'> & { id?: number }) =>
      runAction('saveCategory', (prev) => saveCategoryAction(prev, actor, cat)),
    deleteCategory: (id: number) => {
      runAction('deleteCategory', (prev) => deleteCategoryAction(prev, id));
    },

    saveDepartment: (dept: Omit<Department, 'id'> & { id?: number }) =>
      runAction('saveDepartment', (prev) => saveDepartmentAction(prev, actor, dept)),
    deleteDepartment: (id: number) => {
      runAction('deleteDepartment', (prev) => deleteDepartmentAction(prev, id));
    },

    saveEmployee: (emp: Omit<Employee, 'id'> & { id?: number }) =>
      runAction('saveEmployee', (prev) => saveEmployeeAction(prev, actor, emp)),
    deleteEmployee: (id: number) => {
      runAction('deleteEmployee', (prev) => deleteEmployeeAction(prev, id));
    },

    saveSupplier: (sup: Omit<Supplier, 'id'> & { id?: number }) =>
      runAction('saveSupplier', (prev) => saveSupplierAction(prev, actor, sup)),
    deleteSupplier: (id: number) => {
      runAction('deleteSupplier', (prev) => deleteSupplierAction(prev, id));
    },

    recordPurchase: (p: Omit<PurchaseRecord, 'id' | 'totalAmount'>) =>
      runApiMutation('Purchase', () => purchaseApi.recordPurchase({
        supplierId: p.supplierId,
        purchaseDate: p.purchaseDate,
        invoiceNumber: p.invoiceNumber,
        itemId: p.itemId,
        quantity: p.quantity,
        unitPrice: p.unitPrice,
        paymentStatus: p.paymentStatus,
        notes: p.notes,
      })),
    updatePurchase: (updated: PurchaseRecord) =>
      runAction('updatePurchase', (prev) => updatePurchaseAction(prev, actor, updated)),
    transitionPurchase: (id: number, status: PurchaseWorkflowStatus) =>
      runAction('transitionPurchase', (prev) => transitionPurchaseAction(prev, actor, id, status)),

    createInvoice: (
      inv: Omit<SupplierInvoice, 'id' | 'paidAmount' | 'remainingAmount' | 'paymentStatus'>
    ) => runAction('createInvoice', (prev) => createInvoiceAction(prev, actor, inv)),
    cancelInvoice: (id: number) => {
      runAction('cancelInvoice', (prev) => cancelInvoiceAction(prev, actor, id));
    },
    recordPayment: (p: Omit<SupplierPayment, 'id' | 'paymentNumber'>) =>
      runAction('recordPayment', (prev) => recordPaymentAction(prev, actor, p)),

    // condition and purchaseId have no REST request field and are intentionally not sent.
    stockIn: (
      itemId: number,
      qty: number,
      supplierId: number | null,
      ref: string,
      date: string,
      receivedBy: string,
      notes: string
    ) =>
      runApiMutation('Stock in', () => stockApi.stockIn({
        itemId,
        quantity: qty,
        supplierId,
        referenceNumber: ref || null,
        date,
        receivedBy: receivedBy || null,
        notes: notes || null,
      })),

    stockOut: (
      itemId: number,
      qty: number,
      deptId: number,
      requestedBy: string,
      approvedBy: string,
      date: string,
      purpose: string,
      notes: string
    ) =>
      runApiMutation('Stock out', () => stockApi.stockOut({
        itemId,
        quantity: qty,
        departmentId: deptId,
        requestedBy: requestedBy || null,
        approvedBy: approvedBy || null,
        date,
        purpose: purpose || null,
        referenceNumber: null,
        notes: notes || null,
      })),

    issueItem: (data: Omit<IssuedAsset, 'id' | 'status'>) =>
      runApiMutation('Issue', () => issueApi.createIssue({
        itemId: data.itemId,
        employeeId: data.employeeId,
        departmentId: data.departmentId,
        quantity: data.quantity,
        issueDate: data.issueDate,
        expectedReturnDate: data.expectedReturnDate,
        notes: data.notes || null,
      })),
    markIssueStatus: (issueId: number, status: 'Lost' | 'Damaged') => {
      runAction('markIssueStatus', (prev) => markIssueStatusAction(prev, actor, issueId, status));
    },
    recordReturn: (r: Omit<ReturnedAsset, 'id' | 'itemId'>) => {
      const issue = stateRef.current.issued.find((item) => item.id === r.issueId);
      if (!issue) {
        const message = 'The selected issue record is not available.';
        showToast(message, 'error');
        return Promise.resolve(message);
      }
      return runApiMutation('Return', () => returnApi.recordReturn({
        issueId: r.issueId,
        returnedBy: r.returnedByEmployeeId,
        returnDate: r.returnDate,
        conditionBeforeReturn: r.conditionBefore,
        conditionAfterReturn: r.conditionAfter,
        remarks: r.remarks || null,
      }));
    },

    recordDamage: (d: Omit<DamagedAsset, 'id'>) =>
      runApiMutation('Damage record', () => damageApi.recordDamage({
        itemId: d.itemId,
        quantity: d.quantity,
        damageType: d.damageType,
        description: d.description || null,
        reportedBy: d.reportedBy || null,
        date: d.date,
        estimatedLoss: d.estimatedLoss,
        actionTaken: d.actionTaken || null,
      })),
    updateDamageStatus: (id: number, status: DamageStatusOption) => {
      runAction('updateDamageStatus', (prev) => updateDamageStatusAction(prev, actor, id, status));
    },

    reportLost: (entry: Omit<LostAsset, 'id' | 'lostCode'>) =>
      runAction('reportLost', (prev) => reportLostAction(prev, actor, entry)),
    updateLostStatus: (id: number, status: LostInvestigationStatus, resolution: string) => {
      runAction('updateLostStatus', (prev) =>
        updateLostStatusAction(prev, actor, id, status, resolution)
      );
    },

    recordAudit: (
      entry: Omit<
        InventoryAuditRecord,
        'id' | 'auditCode' | 'missingQuantity' | 'extraQuantity' | 'status'
      >,
      reconcileStock: boolean
    ) => runAction('recordAudit', (prev) => recordAuditAction(prev, actor, entry, reconcileStock)),

    submitRequest: (
      req: Omit<InventoryRequest, 'id' | 'approvalStatus' | 'approvedBy' | 'approvalDate'>
    ) => runApiMutation('Request', () => requestApi.submitRequest({
      departmentId: req.departmentId,
      itemId: req.itemId,
      quantity: req.quantity,
      purpose: req.purpose || null,
      requestDate: req.requestDate,
      remarks: req.remarks || null,
    })),
    updateRequestStatus: (
      id: number,
      status: RequestApprovalStatus,
      _approvedQuantity?: number,
      remarks?: string
    ) => {
      const body = { remarks: remarks ?? null };
      if (status === 'Approved') return runApiMutation('Request approval', () => requestApi.approveRequest(id, body));
      if (status === 'Rejected') return runApiMutation('Request rejection', () => requestApi.rejectRequest(id, body));
      if (status === 'Completed') return runApiMutation('Request completion', () => requestApi.completeRequest(id, body));
      const message = `The REST API does not support the "${status}" request action.`;
      showToast(message, 'error');
      return Promise.resolve(message);
    },

    saveUser: (u: Omit<AppUser, 'id'> & { id?: number }, password?: string) => {
      if (!u.id) {
        if (!password) {
          const message = 'A password of at least 8 characters is required for a new user.';
          showToast(message, 'error');
          return Promise.resolve(message);
        }
        return runApiMutation('User', () => userApi.createUser({
          username: u.username,
          password,
          fullName: u.fullName || null,
          email: u.email || null,
          phone: u.phone || null,
          departmentId: u.departmentId ?? null,
          status: u.status,
          roleName: u.role,
        }));
      }
      return runApiMutation('User', () => userApi.updateUser(u.id as number, {
        fullName: u.fullName || null,
        email: u.email || null,
        phone: u.phone || null,
        departmentId: u.departmentId ?? null,
        status: u.status,
        roleName: u.role,
      }));
    },
    changePassword: (id: number, newPassword: string) =>
      runApiMutation('Password', () => userApi.changePassword(id, { newPassword })),
  };
}
