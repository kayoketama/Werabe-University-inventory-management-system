import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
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
} from '../types/inventory';
import { deriveNotifications, validateStateIntegrity } from '../utils/inventoryMath';
import { debugLog, registerDevDebugHandle } from '../utils/logger';

export interface ToastMessage {
  text: string;
  tone: 'success' | 'error';
}

export function useInventoryStore() {
  const [state, setState] = useState<PersistedState>(() => loadState());
  const [currentUser, setCurrentUser] = useState<AppUser | null>(null);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const stateRef = useRef(state);
  stateRef.current = state;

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

  const login = useCallback(
    (user: AppUser) => {
      debugLog('AUTH', `Signed in as ${user.username} (${user.role})`);
      setCurrentUser(user);
      setState((prev) => ({
        ...prev,
        auditLogs: appendAudit(
          prev,
          user.username,
          'LOGIN',
          `${user.fullName} signed in (${user.role})`,
          user.username
        ),
      }));
      showToast(`Welcome back, ${user.fullName}.`);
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
          `${currentUser.fullName} signed out.`,
          currentUser.username
        ),
      }));
    }
    setCurrentUser(null);
  }, [currentUser]);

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
      runAction('recordPurchase', (prev) => recordPurchaseAction(prev, actor, p)),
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

    stockIn: (
      itemId: number,
      qty: number,
      supplierId: number | null,
      ref: string,
      date: string,
      receivedBy: string,
      notes: string,
      condition?: ItemCondition,
      purchaseId?: number | null
    ) =>
      runAction('stockIn', (prev) =>
        stockInAction(prev, actor, {
          itemId,
          qty,
          supplierId,
          ref,
          date,
          receivedBy,
          notes,
          condition,
          purchaseId,
        })
      ),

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
      runAction('stockOut', (prev) =>
        stockOutAction(prev, actor, {
          itemId,
          qty,
          deptId,
          requestedBy,
          approvedBy,
          date,
          purpose,
          notes,
        })
      ),

    issueItem: (data: Omit<IssuedAsset, 'id' | 'status'>) =>
      runAction('issueItem', (prev) => issueItemAction(prev, actor, data)),
    markIssueStatus: (issueId: number, status: 'Lost' | 'Damaged') => {
      runAction('markIssueStatus', (prev) => markIssueStatusAction(prev, actor, issueId, status));
    },
    recordReturn: (r: Omit<ReturnedAsset, 'id' | 'itemId'>) =>
      runAction('recordReturn', (prev) => recordReturnAction(prev, actor, r)),

    recordDamage: (d: Omit<DamagedAsset, 'id'>) =>
      runAction('recordDamage', (prev) => recordDamageAction(prev, actor, d)),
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
    ) => runAction('submitRequest', (prev) => submitRequestAction(prev, actor, req)),
    updateRequestStatus: (
      id: number,
      status: RequestApprovalStatus,
      approvedQuantity?: number
    ) => {
      runAction('updateRequestStatus', (prev) =>
        updateRequestStatusAction(prev, actor, id, status, approvedQuantity)
      );
    },

    saveUser: (u: Omit<AppUser, 'id'> & { id?: number }) =>
      runAction('saveUser', (prev) => saveUserAction(prev, actor, u)),
  };
}
