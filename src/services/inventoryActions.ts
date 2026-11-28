import {
  AppUser,
  AuditLogEntry,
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
import { addDaysIso, computeItemStatus, todayIso } from '../utils/inventoryMath';
import { PersistedState } from './storageService';

export interface ActionActor {
  username: string;
  fullName: string;
}

export interface ActionResult {
  nextState: PersistedState;
  error?: string;
  toast?: { text: string; tone: 'success' | 'error' };
}

function ok(nextState: PersistedState, message: string): ActionResult {
  return { nextState, toast: { text: message, tone: 'success' } };
}

function fail(prev: PersistedState, error: string, withToast = false): ActionResult {
  return withToast
    ? { nextState: prev, error, toast: { text: error, tone: 'error' } }
    : { nextState: prev, error };
}

export function appendAudit(
  prev: PersistedState,
  actorUsername: string,
  action: string,
  description: string,
  record?: string
): AuditLogEntry[] {
  const now = new Date();
  const entry: AuditLogEntry = {
    id: (prev.auditLogs[0]?.id ?? 0) + 1,
    username: actorUsername || 'system',
    action,
    record: record ?? 'SYSTEM',
    description,
    date: now.toISOString().slice(0, 10),
    time: now.toTimeString().slice(0, 8),
    deviceInfo: 'Web ERP Session',
  };
  return [entry, ...prev.auditLogs].slice(0, 250);
}

/* ============================================================================
 * INVENTORY ITEMS
 * ========================================================================== */

export function addItemAction(
  prev: PersistedState,
  actor: ActionActor,
  input: Omit<InventoryItem, 'id' | 'status' | 'lastUpdated'>
): ActionResult {
  if (prev.items.some((i) => i.itemCode.toUpperCase() === input.itemCode.toUpperCase())) {
    return fail(prev, `Duplicate item code: ${input.itemCode} already exists.`);
  }
  const newItem: InventoryItem = {
    ...input,
    barcode: input.barcode || input.itemCode,
    id: Math.max(0, ...prev.items.map((i) => i.id)) + 1,
    status: computeItemStatus(input.quantity, input.minStockLevel, input.condition),
    lastUpdated: todayIso(),
  };
  return ok(
    {
      ...prev,
      items: [newItem, ...prev.items],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'ADD_ITEM',
        `Added item ${newItem.itemCode} (${newItem.itemName})`,
        newItem.itemCode
      ),
    },
    'Item added successfully.'
  );
}

export function updateItemAction(
  prev: PersistedState,
  actor: ActionActor,
  updated: InventoryItem
): ActionResult {
  if (
    prev.items.some(
      (i) => i.id !== updated.id && i.itemCode.toUpperCase() === updated.itemCode.toUpperCase()
    )
  ) {
    return fail(prev, `Duplicate item code: ${updated.itemCode} already exists.`);
  }
  const next: InventoryItem = {
    ...updated,
    barcode: updated.barcode || updated.itemCode,
    status: computeItemStatus(updated.quantity, updated.minStockLevel, updated.condition),
    lastUpdated: todayIso(),
  };
  return ok(
    {
      ...prev,
      items: prev.items.map((i) => (i.id === next.id ? next : i)),
      auditLogs: appendAudit(
        prev,
        actor.username,
        'EDIT_ITEM',
        `Updated item ${next.itemCode} (${next.itemName})`,
        next.itemCode
      ),
    },
    'Item updated successfully.'
  );
}

export function deleteItemAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number
): ActionResult {
  const target = prev.items.find((i) => i.id === id);
  return ok(
    {
      ...prev,
      items: prev.items.filter((i) => i.id !== id),
      auditLogs: appendAudit(
        prev,
        actor.username,
        'DELETE_ITEM',
        `Deleted item ${target?.itemCode ?? id}`,
        target?.itemCode ?? String(id)
      ),
    },
    'Item deleted successfully.'
  );
}

/* ============================================================================
 * MASTER DATA (CATEGORIES, DEPARTMENTS, EMPLOYEES, SUPPLIERS)
 * ========================================================================== */

export function saveCategoryAction(
  prev: PersistedState,
  actor: ActionActor,
  cat: Omit<Category, 'id'> & { id?: number }
): ActionResult {
  const dup = prev.categories.some(
    (c) => c.id !== cat.id && c.name.toLowerCase() === cat.name.toLowerCase()
  );
  if (dup) return fail(prev, 'Category name already exists.');
  return ok(
    {
      ...prev,
      categories: cat.id
        ? prev.categories.map((c) =>
            c.id === cat.id ? { ...c, name: cat.name, description: cat.description } : c
          )
        : [
            ...prev.categories,
            {
              id: Math.max(0, ...prev.categories.map((c) => c.id)) + 1,
              name: cat.name,
              description: cat.description,
            },
          ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        cat.id ? 'EDIT_CATEGORY' : 'ADD_CATEGORY',
        `Saved category ${cat.name}`,
        cat.name
      ),
    },
    'Category saved successfully.'
  );
}

export function deleteCategoryAction(prev: PersistedState, id: number): ActionResult {
  if (prev.items.some((i) => i.categoryId === id)) {
    return fail(prev, 'Cannot delete a category that has assigned items.', true);
  }
  return ok(
    { ...prev, categories: prev.categories.filter((c) => c.id !== id) },
    'Category deleted.'
  );
}

export function saveDepartmentAction(
  prev: PersistedState,
  actor: ActionActor,
  dept: Omit<Department, 'id'> & { id?: number }
): ActionResult {
  const dup = prev.departments.some(
    (d) =>
      d.id !== dept.id &&
      (d.code.toUpperCase() === dept.code.toUpperCase() ||
        d.name.toLowerCase() === dept.name.toLowerCase())
  );
  if (dup) return fail(prev, 'Department name and code must be unique.');
  return ok(
    {
      ...prev,
      departments: dept.id
        ? prev.departments.map((d) => (d.id === dept.id ? { ...dept, id: dept.id } : d))
        : [
            ...prev.departments,
            { ...dept, id: Math.max(0, ...prev.departments.map((d) => d.id)) + 1 },
          ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        dept.id ? 'EDIT_DEPARTMENT' : 'ADD_DEPARTMENT',
        `Saved department ${dept.code} (${dept.name})`,
        dept.code
      ),
    },
    'Department saved successfully.'
  );
}

export function deleteDepartmentAction(prev: PersistedState, id: number): ActionResult {
  if (
    prev.items.some((i) => i.departmentId === id) ||
    prev.employees.some((e) => e.departmentId === id)
  ) {
    return fail(prev, 'Cannot delete a department with assigned items or employees.', true);
  }
  return ok(
    { ...prev, departments: prev.departments.filter((d) => d.id !== id) },
    'Department deleted.'
  );
}

export function saveEmployeeAction(
  prev: PersistedState,
  actor: ActionActor,
  emp: Omit<Employee, 'id'> & { id?: number }
): ActionResult {
  const dup = prev.employees.some(
    (e) => e.id !== emp.id && e.email.toLowerCase() === emp.email.toLowerCase()
  );
  if (dup) return fail(prev, 'Employee email must be unique.');
  return ok(
    {
      ...prev,
      employees: emp.id
        ? prev.employees.map((e) => (e.id === emp.id ? { ...emp, id: emp.id } : e))
        : [
            ...prev.employees,
            { ...emp, id: Math.max(0, ...prev.employees.map((e) => e.id)) + 1 },
          ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        emp.id ? 'EDIT_EMPLOYEE' : 'ADD_EMPLOYEE',
        `Saved employee ${emp.fullName}`,
        emp.email
      ),
    },
    'Employee saved successfully.'
  );
}

export function deleteEmployeeAction(prev: PersistedState, id: number): ActionResult {
  return ok(
    { ...prev, employees: prev.employees.filter((e) => e.id !== id) },
    'Employee removed.'
  );
}

export function saveSupplierAction(
  prev: PersistedState,
  actor: ActionActor,
  sup: Omit<Supplier, 'id'> & { id?: number }
): ActionResult {
  const dup = prev.suppliers.some(
    (s) =>
      s.id !== sup.id &&
      (s.tin === sup.tin || s.companyName.toLowerCase() === sup.companyName.toLowerCase())
  );
  if (dup) return fail(prev, 'Supplier company name and TIN must be unique.');
  return ok(
    {
      ...prev,
      suppliers: sup.id
        ? prev.suppliers.map((s) => (s.id === sup.id ? { ...sup, id: sup.id } : s))
        : [
            ...prev.suppliers,
            { ...sup, id: Math.max(0, ...prev.suppliers.map((s) => s.id)) + 1 },
          ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        sup.id ? 'EDIT_SUPPLIER' : 'ADD_SUPPLIER',
        `Saved supplier ${sup.companyName}`,
        sup.tin
      ),
    },
    'Supplier saved successfully.'
  );
}

export function deleteSupplierAction(prev: PersistedState, id: number): ActionResult {
  if (prev.purchases.some((p) => p.supplierId === id)) {
    return fail(prev, 'Cannot delete a supplier linked to existing purchases.', true);
  }
  return ok(
    { ...prev, suppliers: prev.suppliers.filter((s) => s.id !== id) },
    'Supplier deleted.'
  );
}

/* ============================================================================
 * PROCUREMENT, INVOICES & SUPPLIER PAYMENTS
 * ========================================================================== */

export function recordPurchaseAction(
  prev: PersistedState,
  actor: ActionActor,
  p: Omit<PurchaseRecord, 'id' | 'totalAmount'>
): ActionResult {
  if (prev.purchases.some((x) => x.invoiceNumber.toUpperCase() === p.invoiceNumber.toUpperCase())) {
    return fail(prev, 'Invoice number already exists.');
  }
  const subtotal = p.subtotal ?? p.quantity * p.unitPrice;
  const tax = p.tax ?? 0;
  const discount = p.discount ?? 0;
  const totalAmount = Math.max(0, subtotal + tax - discount);
  const wf: PurchaseWorkflowStatus = p.workflowStatus ?? 'Received';
  const shouldReceiveStock = wf === 'Received' || wf === 'Partially Received' || wf === 'Completed';
  const nextPurchaseId = Math.max(0, ...prev.purchases.map((x) => x.id)) + 1;

  const newPurchase: PurchaseRecord = {
    ...p,
    id: nextPurchaseId,
    poNumber: p.poNumber || `PO-WRU-2026-${String(nextPurchaseId).padStart(3, '0')}`,
    subtotal,
    tax,
    discount,
    totalAmount,
    workflowStatus: wf,
    receivedBy: actor.fullName,
  };

  const nextInvoiceId = Math.max(0, ...prev.invoices.map((i) => i.id)) + 1;
  const isPaid = p.paymentStatus === 'Paid';
  const dueDate = addDaysIso(p.purchaseDate, 21);
  const today = todayIso();

  const linkedInvoice: SupplierInvoice | null =
    wf === 'Cancelled'
      ? null
      : {
          id: nextInvoiceId,
          invoiceNumber: newPurchase.invoiceNumber,
          supplierId: newPurchase.supplierId,
          purchaseId: newPurchase.id,
          invoiceDate: newPurchase.purchaseDate,
          dueDate,
          subtotal,
          tax,
          discount,
          totalAmount,
          paidAmount: isPaid ? totalAmount : 0,
          remainingAmount: isPaid ? 0 : totalAmount,
          paymentStatus: isPaid ? 'PAID' : dueDate < today ? 'OVERDUE' : 'UNPAID',
          notes: `Linked to ${newPurchase.poNumber}`,
        };

  const autoPayment: SupplierPayment | null =
    linkedInvoice && isPaid
      ? {
          id: Math.max(0, ...prev.payments.map((pay) => pay.id)) + 1,
          paymentNumber: `PAY-WRU-2026-${String(prev.payments.length + 1).padStart(3, '0')}`,
          invoiceId: linkedInvoice.id,
          supplierId: newPurchase.supplierId,
          paymentDate: newPurchase.purchaseDate,
          amount: totalAmount,
          paymentMethod: 'Bank Transfer',
          referenceNumber: `AUTO-${newPurchase.invoiceNumber}`,
          recordedBy: actor.fullName,
          notes: `Settled on purchase creation (${newPurchase.poNumber})`,
        }
      : null;

  return ok(
    {
      ...prev,
      purchases: [newPurchase, ...prev.purchases],
      invoices: linkedInvoice ? [linkedInvoice, ...prev.invoices] : prev.invoices,
      payments: autoPayment ? [autoPayment, ...prev.payments] : prev.payments,
      items: shouldReceiveStock
        ? prev.items.map((item) => {
            if (item.id !== p.itemId) return item;
            const nextQty = item.quantity + p.quantity;
            return {
              ...item,
              quantity: nextQty,
              unitPrice: p.unitPrice,
              status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
              lastUpdated: p.purchaseDate,
            };
          })
        : prev.items,
      transactions: shouldReceiveStock
        ? [
            {
              id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
              itemId: p.itemId,
              type: 'STOCK_IN',
              quantity: p.quantity,
              referenceNumber: p.invoiceNumber,
              date: p.purchaseDate,
              performedBy: actor.fullName,
              supplierId: p.supplierId,
              purchaseId: newPurchase.id,
              notes: `Purchase ${wf}: ${newPurchase.poNumber}`,
            },
            ...prev.transactions,
          ]
        : prev.transactions,
      auditLogs: appendAudit(
        prev,
        actor.username,
        'PURCHASE',
        `Created ${newPurchase.poNumber} (${wf}) for ${p.invoiceNumber}`,
        newPurchase.poNumber
      ),
    },
    shouldReceiveStock
      ? 'Purchase recorded, invoice logged, and stock updated.'
      : 'Purchase order created.'
  );
}

export function updatePurchaseAction(
  prev: PersistedState,
  actor: ActionActor,
  updated: PurchaseRecord
): ActionResult {
  const subtotal = updated.subtotal ?? updated.quantity * updated.unitPrice;
  const totalAmount = Math.max(0, subtotal + (updated.tax ?? 0) - (updated.discount ?? 0));
  const nextPurchase: PurchaseRecord = { ...updated, subtotal, totalAmount };
  return ok(
    {
      ...prev,
      purchases: prev.purchases.map((p) => (p.id === nextPurchase.id ? nextPurchase : p)),
      invoices: prev.invoices.map((inv) => {
        if (inv.purchaseId !== nextPurchase.id || inv.paidAmount > 0) return inv;
        return {
          ...inv,
          invoiceNumber: nextPurchase.invoiceNumber,
          subtotal,
          tax: nextPurchase.tax ?? 0,
          discount: nextPurchase.discount ?? 0,
          totalAmount,
          remainingAmount: totalAmount,
        };
      }),
      auditLogs: appendAudit(
        prev,
        actor.username,
        'EDIT_PURCHASE',
        `Updated purchase ${nextPurchase.poNumber || nextPurchase.invoiceNumber}`,
        nextPurchase.poNumber || nextPurchase.invoiceNumber
      ),
    },
    'Purchase order updated.'
  );
}

export function transitionPurchaseAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number,
  status: PurchaseWorkflowStatus
): ActionResult {
  const target = prev.purchases.find((p) => p.id === id);
  if (!target) return fail(prev, 'Purchase order not found.');

  const prevWf = target.workflowStatus ?? 'Received';
  const wasReceived =
    prevWf === 'Received' || prevWf === 'Partially Received' || prevWf === 'Completed';
  const nowReceived = status === 'Received' || status === 'Completed';
  const shouldAddStock = !wasReceived && nowReceived;
  const today = todayIso();

  const nextInvExists = prev.invoices.some((inv) => inv.purchaseId === id);
  const createdInv: SupplierInvoice | null =
    shouldAddStock && !nextInvExists
      ? {
          id: Math.max(0, ...prev.invoices.map((i) => i.id)) + 1,
          invoiceNumber: target.invoiceNumber,
          supplierId: target.supplierId,
          purchaseId: target.id,
          invoiceDate: today,
          dueDate: addDaysIso(today, 21),
          subtotal: target.subtotal ?? target.totalAmount,
          tax: target.tax ?? 0,
          discount: target.discount ?? 0,
          totalAmount: target.totalAmount,
          paidAmount: 0,
          remainingAmount: target.totalAmount,
          paymentStatus: 'UNPAID',
          notes: `Auto-generated on receipt of ${target.poNumber || target.invoiceNumber}`,
        }
      : null;

  return ok(
    {
      ...prev,
      purchases: prev.purchases.map((p) =>
        p.id === id
          ? {
              ...p,
              workflowStatus: status,
              paymentStatus: status === 'Cancelled' ? 'Cancelled' : p.paymentStatus,
            }
          : p
      ),
      invoices: createdInv
        ? [createdInv, ...prev.invoices]
        : status === 'Cancelled'
        ? prev.invoices.map((inv) =>
            inv.purchaseId === id && inv.paidAmount === 0
              ? { ...inv, paymentStatus: 'CANCELLED', remainingAmount: 0 }
              : inv
          )
        : prev.invoices,
      items: shouldAddStock
        ? prev.items.map((item) => {
            if (item.id !== target.itemId) return item;
            const nextQty = item.quantity + target.quantity;
            return {
              ...item,
              quantity: nextQty,
              unitPrice: target.unitPrice,
              status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
              lastUpdated: today,
            };
          })
        : prev.items,
      transactions: shouldAddStock
        ? [
            {
              id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
              itemId: target.itemId,
              type: 'STOCK_IN',
              quantity: target.quantity,
              referenceNumber: target.invoiceNumber,
              date: today,
              performedBy: actor.fullName,
              supplierId: target.supplierId,
              purchaseId: target.id,
              notes: `Purchase ${status}: ${target.poNumber || target.invoiceNumber}`,
            },
            ...prev.transactions,
          ]
        : prev.transactions,
      auditLogs: appendAudit(
        prev,
        actor.username,
        'PURCHASE_WORKFLOW',
        `Purchase ${target.poNumber || target.invoiceNumber} transitioned to ${status}`,
        target.poNumber || target.invoiceNumber
      ),
    },
    `Purchase ${target.poNumber || target.invoiceNumber} updated to ${status}.`
  );
}

export function createInvoiceAction(
  prev: PersistedState,
  actor: ActionActor,
  inv: Omit<SupplierInvoice, 'id' | 'paidAmount' | 'remainingAmount' | 'paymentStatus'>
): ActionResult {
  if (
    prev.invoices.some((i) => i.invoiceNumber.toUpperCase() === inv.invoiceNumber.toUpperCase())
  ) {
    return fail(prev, 'Invoice number already exists.');
  }
  const today = todayIso();
  const nextInv: SupplierInvoice = {
    ...inv,
    id: Math.max(0, ...prev.invoices.map((i) => i.id)) + 1,
    paidAmount: 0,
    remainingAmount: inv.totalAmount,
    paymentStatus: inv.dueDate < today ? 'OVERDUE' : 'UNPAID',
  };
  return ok(
    {
      ...prev,
      invoices: [nextInv, ...prev.invoices],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'CREATE_INVOICE',
        `Registered supplier invoice ${nextInv.invoiceNumber} (ETB ${nextInv.totalAmount.toLocaleString()})`,
        nextInv.invoiceNumber
      ),
    },
    'Supplier invoice registered.'
  );
}

export function cancelInvoiceAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number
): ActionResult {
  const target = prev.invoices.find((i) => i.id === id);
  if (!target || target.paidAmount > 0) {
    return fail(prev, 'Paid or partially paid invoices cannot be cancelled.', true);
  }
  return ok(
    {
      ...prev,
      invoices: prev.invoices.map((i) =>
        i.id === id ? { ...i, paymentStatus: 'CANCELLED', remainingAmount: 0 } : i
      ),
      auditLogs: appendAudit(
        prev,
        actor.username,
        'CANCEL_INVOICE',
        `Cancelled invoice ${target.invoiceNumber}`,
        target.invoiceNumber
      ),
    },
    `Invoice ${target.invoiceNumber} cancelled.`
  );
}

export function recordPaymentAction(
  prev: PersistedState,
  actor: ActionActor,
  p: Omit<SupplierPayment, 'id' | 'paymentNumber'>
): ActionResult {
  const inv = prev.invoices.find((i) => i.id === p.invoiceId);
  if (!inv || inv.paymentStatus === 'CANCELLED') {
    return fail(prev, 'Selected invoice is invalid or cancelled.');
  }
  if (p.amount <= 0 || p.amount > inv.remainingAmount) {
    return fail(prev, 'Payment amount must be positive and cannot exceed remaining balance.');
  }
  const today = todayIso();
  const nextPaymentId = Math.max(0, ...prev.payments.map((x) => x.id)) + 1;
  const newPay: SupplierPayment = {
    ...p,
    id: nextPaymentId,
    paymentNumber: `PAY-WRU-2026-${String(nextPaymentId).padStart(3, '0')}`,
  };
  const newPaid = inv.paidAmount + p.amount;
  const newRem = Math.max(0, inv.totalAmount - newPaid);
  const nextInvStatus =
    newRem === 0 ? 'PAID' : inv.dueDate < today ? 'OVERDUE' : 'PARTIALLY PAID';

  return ok(
    {
      ...prev,
      payments: [newPay, ...prev.payments],
      invoices: prev.invoices.map((i) =>
        i.id === inv.id
          ? {
              ...i,
              paidAmount: newPaid,
              remainingAmount: newRem,
              paymentStatus: nextInvStatus,
            }
          : i
      ),
      purchases: inv.purchaseId
        ? prev.purchases.map((po) =>
            po.id === inv.purchaseId
              ? { ...po, paymentStatus: newRem === 0 ? 'Paid' : 'Partial' }
              : po
          )
        : prev.purchases,
      auditLogs: appendAudit(
        prev,
        actor.username,
        'SUPPLIER_PAYMENT',
        `Recorded ${newPay.paymentNumber} (ETB ${p.amount.toLocaleString()}) against ${inv.invoiceNumber}`,
        newPay.paymentNumber
      ),
    },
    `Payment ${newPay.paymentNumber} recorded successfully.`
  );
}

/* ============================================================================
 * STOCK MOVEMENTS, ASSET CUSTODY, RETURNS, DAMAGE, LOST & PHYSICAL AUDITS
 * ========================================================================== */

export function stockInAction(
  prev: PersistedState,
  actor: ActionActor,
  payload: {
    itemId: number;
    qty: number;
    supplierId: number | null;
    ref: string;
    date: string;
    receivedBy: string;
    notes: string;
    condition?: ItemCondition;
    purchaseId?: number | null;
  }
): ActionResult {
  const {
    itemId,
    qty,
    supplierId,
    ref,
    date,
    receivedBy,
    notes,
    condition = 'New',
    purchaseId = null,
  } = payload;
  const target = prev.items.find((i) => i.id === itemId);
  return ok(
    {
      ...prev,
      items: prev.items.map((item) => {
        if (item.id !== itemId) return item;
        const nextQty = item.quantity + qty;
        return {
          ...item,
          quantity: nextQty,
          condition,
          status: computeItemStatus(nextQty, item.minStockLevel, condition),
          lastUpdated: date,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId,
          type: 'STOCK_IN',
          quantity: qty,
          referenceNumber: ref,
          date,
          performedBy: receivedBy,
          supplierId,
          purchaseId,
          condition,
          notes,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'STOCK_IN',
        `Stock In +${qty} ${target?.itemName ?? ''} (Ref: ${ref})`,
        target?.itemCode ?? ref
      ),
    },
    'Stock updated successfully.'
  );
}

export function stockOutAction(
  prev: PersistedState,
  actor: ActionActor,
  payload: {
    itemId: number;
    qty: number;
    deptId: number;
    requestedBy: string;
    approvedBy: string;
    date: string;
    purpose: string;
    notes: string;
  }
): ActionResult {
  const { itemId, qty, deptId, requestedBy, approvedBy, date, purpose, notes } = payload;
  const target = prev.items.find((i) => i.id === itemId);
  if (!target || target.quantity < qty) {
    return fail(prev, 'Insufficient stock.');
  }
  const ref = `OUT-${Date.now().toString().slice(-5)}`;
  return ok(
    {
      ...prev,
      items: prev.items.map((item) => {
        if (item.id !== itemId) return item;
        const nextQty = item.quantity - qty;
        return {
          ...item,
          quantity: nextQty,
          status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
          lastUpdated: date,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId,
          type: 'STOCK_OUT',
          quantity: qty,
          referenceNumber: ref,
          date,
          performedBy: approvedBy,
          departmentId: deptId,
          requestedBy,
          approvedBy,
          purpose,
          notes,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'STOCK_OUT',
        `Stock Out -${qty} ${target.itemName} (${purpose})`,
        target.itemCode
      ),
    },
    'Stock updated successfully.'
  );
}

export function issueItemAction(
  prev: PersistedState,
  actor: ActionActor,
  data: Omit<IssuedAsset, 'id' | 'status'>
): ActionResult {
  const target = prev.items.find((i) => i.id === data.itemId);
  if (!target || target.quantity < data.quantity) {
    return fail(prev, 'Insufficient stock.');
  }
  const nextId = Math.max(0, ...prev.issued.map((i) => i.id)) + 1;
  const assetCode = data.assetCode || `AST-WRU-${String(nextId).padStart(4, '0')}`;
  const newIssue: IssuedAsset = {
    ...data,
    id: nextId,
    assetCode,
    issuedBy: actor.fullName,
    status:
      data.expectedReturnDate && data.expectedReturnDate < todayIso() ? 'Overdue' : 'Active',
  };
  return ok(
    {
      ...prev,
      issued: [newIssue, ...prev.issued],
      items: prev.items.map((item) => {
        if (item.id !== data.itemId) return item;
        const nextQty = item.quantity - data.quantity;
        return {
          ...item,
          quantity: nextQty,
          status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
          lastUpdated: data.issueDate,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId: data.itemId,
          type: 'ISSUE',
          quantity: data.quantity,
          referenceNumber: assetCode,
          date: data.issueDate,
          performedBy: actor.fullName,
          departmentId: data.departmentId,
          notes: data.notes,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'ISSUE_ITEM',
        `Issued ${data.quantity}x ${target.itemName} (${assetCode})`,
        assetCode
      ),
    },
    `Asset ${assetCode} issued successfully.`
  );
}

export function markIssueStatusAction(
  prev: PersistedState,
  actor: ActionActor,
  issueId: number,
  status: 'Lost' | 'Damaged'
): ActionResult {
  const issue = prev.issued.find((i) => i.id === issueId);
  if (!issue || (issue.status !== 'Active' && issue.status !== 'Overdue')) {
    return { nextState: prev };
  }
  const targetItem = prev.items.find((i) => i.id === issue.itemId);
  const today = todayIso();
  const assetCode = issue.assetCode || `AST-WRU-${String(issue.id).padStart(4, '0')}`;

  if (status === 'Lost') {
    const nextLostId = Math.max(0, ...prev.lostAssets.map((l) => l.id)) + 1;
    const lostEntry: LostAsset = {
      id: nextLostId,
      lostCode: `LST-WRU-${String(nextLostId).padStart(3, '0')}`,
      itemId: issue.itemId,
      assetCode,
      quantity: issue.quantity,
      employeeId: issue.employeeId,
      departmentId: issue.departmentId,
      reportedDate: today,
      reportedBy: actor.fullName,
      description: `Marked lost from issued custody (${assetCode}).`,
      estimatedValue: (targetItem?.unitPrice ?? 0) * issue.quantity,
      investigationStatus: 'Reported',
      resolution: 'Awaiting property investigation',
    };
    return ok(
      {
        ...prev,
        issued: prev.issued.map((i) => (i.id === issueId ? { ...i, status: 'Lost' } : i)),
        lostAssets: [lostEntry, ...prev.lostAssets],
        transactions: [
          {
            id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
            itemId: issue.itemId,
            type: 'LOST',
            quantity: issue.quantity,
            referenceNumber: lostEntry.lostCode,
            date: today,
            performedBy: actor.fullName,
            departmentId: issue.departmentId,
            notes: `Issued asset ${assetCode} marked Lost`,
          },
          ...prev.transactions,
        ],
        auditLogs: appendAudit(
          prev,
          actor.username,
          'MARK_LOST',
          `Issued asset ${assetCode} marked Lost`,
          assetCode
        ),
      },
      `Issued asset ${assetCode} marked as Lost.`
    );
  }

  const nextDmgId = Math.max(0, ...prev.damaged.map((d) => d.id)) + 1;
  const dmgEntry: DamagedAsset = {
    id: nextDmgId,
    assetCode,
    itemId: issue.itemId,
    quantity: issue.quantity,
    damageType: 'Physical Damage',
    description: `Issued asset ${assetCode} reported damaged during custody.`,
    reportedBy: actor.fullName,
    date: today,
    estimatedLoss: (targetItem?.unitPrice ?? 0) * issue.quantity * 0.5,
    actionTaken: 'Under Investigation',
    status: 'Reported',
  };
  return ok(
    {
      ...prev,
      issued: prev.issued.map((i) => (i.id === issueId ? { ...i, status: 'Damaged' } : i)),
      damaged: [dmgEntry, ...prev.damaged],
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId: issue.itemId,
          type: 'DAMAGE',
          quantity: issue.quantity,
          referenceNumber: `DMG-${nextDmgId}`,
          date: today,
          performedBy: actor.fullName,
          departmentId: issue.departmentId,
          notes: `Issued asset ${assetCode} marked Damaged`,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'MARK_DAMAGED',
        `Issued asset ${assetCode} marked Damaged`,
        assetCode
      ),
    },
    `Issued asset ${assetCode} marked as Damaged.`
  );
}

export function recordReturnAction(
  prev: PersistedState,
  actor: ActionActor,
  r: Omit<ReturnedAsset, 'id' | 'itemId'>
): ActionResult {
  const issue = prev.issued.find((i) => i.id === r.issueId);
  if (!issue || (issue.status !== 'Active' && issue.status !== 'Overdue')) {
    return fail(prev, 'Selected issue record is already closed or returned.');
  }
  const targetItem = prev.items.find((i) => i.id === issue.itemId);
  const assetCode = issue.assetCode || `AST-WRU-${String(issue.id).padStart(4, '0')}`;
  const newRet: ReturnedAsset = {
    ...r,
    id: Math.max(0, ...prev.returned.map((x) => x.id)) + 1,
    itemId: issue.itemId,
  };

  if (r.conditionAfter === 'Lost') {
    const nextLostId = Math.max(0, ...prev.lostAssets.map((l) => l.id)) + 1;
    const lostEntry: LostAsset = {
      id: nextLostId,
      lostCode: `LST-WRU-${String(nextLostId).padStart(3, '0')}`,
      itemId: issue.itemId,
      assetCode,
      quantity: issue.quantity,
      employeeId: issue.employeeId,
      departmentId: issue.departmentId,
      reportedDate: r.returnDate,
      reportedBy: actor.fullName,
      description: r.remarks || `Reported lost during return check (${assetCode}).`,
      estimatedValue: (targetItem?.unitPrice ?? 0) * issue.quantity,
      investigationStatus: 'Reported',
      resolution: 'Awaiting property committee investigation',
    };
    return ok(
      {
        ...prev,
        returned: [newRet, ...prev.returned],
        issued: prev.issued.map((i) => (i.id === issue.id ? { ...i, status: 'Lost' } : i)),
        lostAssets: [lostEntry, ...prev.lostAssets],
        transactions: [
          {
            id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
            itemId: issue.itemId,
            type: 'LOST',
            quantity: issue.quantity,
            referenceNumber: lostEntry.lostCode,
            date: r.returnDate,
            performedBy: actor.fullName,
            notes: `Return check marked Lost (${assetCode})`,
          },
          ...prev.transactions,
        ],
        auditLogs: appendAudit(
          prev,
          actor.username,
          'RETURN_LOST',
          `Issue ${assetCode} closed as Lost on return check`,
          assetCode
        ),
      },
      'Return processed: Asset logged in Lost Assets registry.'
    );
  }

  if (r.conditionAfter === 'Damaged') {
    const nextDmgId = Math.max(0, ...prev.damaged.map((d) => d.id)) + 1;
    const dmgEntry: DamagedAsset = {
      id: nextDmgId,
      assetCode,
      itemId: issue.itemId,
      quantity: issue.quantity,
      damageType: 'Physical Damage',
      description: r.remarks || `Returned in damaged condition (${assetCode}).`,
      reportedBy: actor.fullName,
      date: r.returnDate,
      estimatedLoss: (targetItem?.unitPrice ?? 0) * issue.quantity * 0.5,
      actionTaken: 'Repair',
      status: 'Reported',
    };
    return ok(
      {
        ...prev,
        returned: [newRet, ...prev.returned],
        issued: prev.issued.map((i) => (i.id === issue.id ? { ...i, status: 'Damaged' } : i)),
        damaged: [dmgEntry, ...prev.damaged],
        transactions: [
          {
            id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
            itemId: issue.itemId,
            type: 'DAMAGE',
            quantity: issue.quantity,
            referenceNumber: `DMG-${nextDmgId}`,
            date: r.returnDate,
            performedBy: actor.fullName,
            notes: `Returned Damaged (${assetCode})`,
          },
          ...prev.transactions,
        ],
        auditLogs: appendAudit(
          prev,
          actor.username,
          'RETURN_DAMAGED',
          `Returned ${assetCode} in Damaged condition`,
          assetCode
        ),
      },
      'Return processed: Asset routed to Damaged Items for repair/inspection.'
    );
  }

  return ok(
    {
      ...prev,
      returned: [newRet, ...prev.returned],
      issued: prev.issued.map((i) => (i.id === issue.id ? { ...i, status: 'Returned' } : i)),
      items: prev.items.map((item) => {
        if (item.id !== issue.itemId) return item;
        const nextQty = item.quantity + issue.quantity;
        return {
          ...item,
          quantity: nextQty,
          condition: r.conditionAfter,
          status: computeItemStatus(nextQty, item.minStockLevel, r.conditionAfter),
          lastUpdated: r.returnDate,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId: issue.itemId,
          type: 'RETURN',
          quantity: issue.quantity,
          referenceNumber: `RET-${issue.id}`,
          date: r.returnDate,
          performedBy: actor.fullName,
          notes: `Returned (${r.conditionAfter})`,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'RETURN_ITEM',
        `Returned ${assetCode} (${r.conditionAfter})`,
        assetCode
      ),
    },
    'Asset returned and inventory restored.'
  );
}

export function recordDamageAction(
  prev: PersistedState,
  actor: ActionActor,
  d: Omit<DamagedAsset, 'id'>
): ActionResult {
  const target = prev.items.find((i) => i.id === d.itemId);
  if (!target || target.quantity < d.quantity) {
    return fail(prev, 'Damaged quantity exceeds available stock.');
  }
  const nextId = Math.max(0, ...prev.damaged.map((x) => x.id)) + 1;
  const entry: DamagedAsset = {
    ...d,
    id: nextId,
    assetCode: d.assetCode || `DMG-WRU-${String(nextId).padStart(3, '0')}`,
    status: d.status ?? 'Reported',
  };
  return ok(
    {
      ...prev,
      damaged: [entry, ...prev.damaged],
      items: prev.items.map((item) => {
        if (item.id !== d.itemId) return item;
        const nextQty = item.quantity - d.quantity;
        return {
          ...item,
          quantity: nextQty,
          status:
            nextQty === 0
              ? 'Damaged'
              : computeItemStatus(nextQty, item.minStockLevel, item.condition),
          lastUpdated: d.date,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId: d.itemId,
          type: 'DAMAGE',
          quantity: d.quantity,
          referenceNumber: entry.assetCode || `DMG-${entry.id}`,
          date: d.date,
          performedBy: actor.fullName,
          notes: `${d.damageType}: ${d.actionTaken}`,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'DAMAGE_REPORT',
        `Reported ${d.quantity} damaged (${d.damageType})`,
        entry.assetCode
      ),
    },
    'Damaged asset logged successfully.'
  );
}

export function updateDamageStatusAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number,
  status: DamageStatusOption
): ActionResult {
  const target = prev.damaged.find((d) => d.id === id);
  return ok(
    {
      ...prev,
      damaged: prev.damaged.map((d) => (d.id === id ? { ...d, status } : d)),
      auditLogs: appendAudit(
        prev,
        actor.username,
        'DAMAGE_STATUS',
        `Updated damage record #${id} status to ${status}`,
        target?.assetCode ?? `DMG-${id}`
      ),
    },
    `Damage report status updated to ${status}.`
  );
}

export function reportLostAction(
  prev: PersistedState,
  actor: ActionActor,
  entry: Omit<LostAsset, 'id' | 'lostCode'>
): ActionResult {
  const target = prev.items.find((i) => i.id === entry.itemId);
  if (!target || target.quantity < entry.quantity) {
    return fail(
      prev,
      'Reported lost quantity exceeds available store stock (for issued custody, mark Lost from Issued Items).'
    );
  }
  const nextId = Math.max(0, ...prev.lostAssets.map((l) => l.id)) + 1;
  const lostCode = `LST-WRU-${String(nextId).padStart(3, '0')}`;
  const newLost: LostAsset = { ...entry, id: nextId, lostCode };
  return ok(
    {
      ...prev,
      lostAssets: [newLost, ...prev.lostAssets],
      items: prev.items.map((item) => {
        if (item.id !== entry.itemId) return item;
        const nextQty = item.quantity - entry.quantity;
        return {
          ...item,
          quantity: nextQty,
          status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
          lastUpdated: entry.reportedDate,
        };
      }),
      transactions: [
        {
          id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
          itemId: entry.itemId,
          type: 'LOST',
          quantity: entry.quantity,
          referenceNumber: lostCode,
          date: entry.reportedDate,
          performedBy: actor.fullName,
          departmentId: entry.departmentId ?? undefined,
          notes: entry.description,
        },
        ...prev.transactions,
      ],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'REPORT_LOST',
        `Logged lost asset ${lostCode} (${target.itemName})`,
        lostCode
      ),
    },
    `Lost asset ${lostCode} logged.`
  );
}

export function updateLostStatusAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number,
  status: LostInvestigationStatus,
  resolution: string
): ActionResult {
  const existing = prev.lostAssets.find((l) => l.id === id);
  if (!existing) return { nextState: prev };

  const wasRecovered = existing.investigationStatus === 'Recovered';
  const nowRecovered = status === 'Recovered';
  const today = todayIso();

  return ok(
    {
      ...prev,
      lostAssets: prev.lostAssets.map((l) =>
        l.id === id ? { ...l, investigationStatus: status, resolution } : l
      ),
      items:
        !wasRecovered && nowRecovered
          ? prev.items.map((item) => {
              if (item.id !== existing.itemId) return item;
              const nextQty = item.quantity + existing.quantity;
              return {
                ...item,
                quantity: nextQty,
                status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
                lastUpdated: today,
              };
            })
          : wasRecovered && !nowRecovered
          ? prev.items.map((item) => {
              if (item.id !== existing.itemId) return item;
              const nextQty = Math.max(0, item.quantity - existing.quantity);
              return {
                ...item,
                quantity: nextQty,
                status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
                lastUpdated: today,
              };
            })
          : prev.items,
      transactions:
        !wasRecovered && nowRecovered
          ? [
              {
                id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
                itemId: existing.itemId,
                type: 'AUDIT_ADJUST',
                quantity: existing.quantity,
                referenceNumber: existing.lostCode,
                date: today,
                performedBy: actor.fullName,
                notes: `Recovered lost asset ${existing.lostCode}`,
              },
              ...prev.transactions,
            ]
          : prev.transactions,
      auditLogs: appendAudit(
        prev,
        actor.username,
        'LOST_INVESTIGATION',
        `Updated ${existing.lostCode} to ${status}`,
        existing.lostCode
      ),
    },
    !wasRecovered && nowRecovered
      ? `${existing.lostCode} marked Recovered and stock restored.`
      : `${existing.lostCode} updated to ${status}.`
  );
}

export function recordAuditAction(
  prev: PersistedState,
  actor: ActionActor,
  entry: Omit<
    InventoryAuditRecord,
    'id' | 'auditCode' | 'missingQuantity' | 'extraQuantity' | 'status'
  >,
  reconcileStock: boolean
): ActionResult {
  const missingQuantity = Math.max(0, entry.expectedQuantity - entry.scannedQuantity);
  const extraQuantity = Math.max(0, entry.scannedQuantity - entry.expectedQuantity);
  const nextId = Math.max(0, ...prev.audits.map((a) => a.id)) + 1;
  const auditCode = `AUD-WRU-${String(nextId).padStart(3, '0')}`;
  const hasVariance = missingQuantity > 0 || extraQuantity > 0;
  const status: InventoryAuditRecord['status'] = !hasVariance
    ? 'Matched'
    : reconcileStock
    ? 'Reconciled'
    : 'Variance';

  const newAudit: InventoryAuditRecord = {
    ...entry,
    id: nextId,
    auditCode,
    missingQuantity,
    extraQuantity,
    status,
  };

  return ok(
    {
      ...prev,
      audits: [newAudit, ...prev.audits],
      items: reconcileStock
        ? prev.items.map((item) => {
            if (item.id !== entry.itemId) return item;
            return {
              ...item,
              quantity: entry.scannedQuantity,
              status: computeItemStatus(entry.scannedQuantity, item.minStockLevel, item.condition),
              lastUpdated: entry.auditDate,
            };
          })
        : prev.items,
      transactions:
        reconcileStock && hasVariance
          ? [
              {
                id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
                itemId: entry.itemId,
                type: 'AUDIT_ADJUST',
                quantity: Math.abs(entry.scannedQuantity - entry.expectedQuantity),
                referenceNumber: auditCode,
                date: entry.auditDate,
                performedBy: entry.auditedBy,
                notes: `Audit reconciliation: ${entry.expectedQuantity} -> ${entry.scannedQuantity}`,
              },
              ...prev.transactions,
            ]
          : prev.transactions,
      auditLogs: appendAudit(
        prev,
        actor.username,
        'INVENTORY_AUDIT',
        `Completed physical audit ${auditCode} for ${entry.itemCode} (Exp: ${entry.expectedQuantity}, Scan: ${entry.scannedQuantity})`,
        auditCode
      ),
    },
    `Audit ${auditCode} recorded (${status}).`
  );
}

/* ============================================================================
 * REQUISITIONS & USER MANAGEMENT
 * ========================================================================== */

export function submitRequestAction(
  prev: PersistedState,
  actor: ActionActor,
  req: Omit<InventoryRequest, 'id' | 'approvalStatus' | 'approvedBy' | 'approvalDate'>
): ActionResult {
  const newReq: InventoryRequest = {
    ...req,
    id: Math.max(0, ...prev.requests.map((r) => r.id)) + 1,
    requesterName: actor.fullName,
    approvalStatus: 'Pending',
    approvedBy: null,
    approvalDate: null,
  };
  return ok(
    {
      ...prev,
      requests: [newReq, ...prev.requests],
      auditLogs: appendAudit(
        prev,
        actor.username,
        'SUBMIT_REQUEST',
        `Submitted request #${newReq.id}`,
        `REQ-${newReq.id}`
      ),
    },
    'Request submitted successfully.'
  );
}

export function updateRequestStatusAction(
  prev: PersistedState,
  actor: ActionActor,
  id: number,
  status: RequestApprovalStatus,
  approvedQuantity?: number
): ActionResult {
  const req = prev.requests.find((r) => r.id === id);
  if (!req) return { nextState: prev };
  const today = todayIso();

  if (status === 'Completed') {
    const qtyToDispatch = req.approvedQuantity ?? req.quantity;
    const targetItem = prev.items.find((i) => i.id === req.itemId);
    if (!targetItem || targetItem.quantity < qtyToDispatch) {
      return fail(prev, 'Insufficient stock available to complete and dispatch this request.', true);
    }
    return ok(
      {
        ...prev,
        requests: prev.requests.map((r) =>
          r.id === id
            ? { ...r, approvalStatus: 'Completed', approvedBy: actor.fullName, approvalDate: today }
            : r
        ),
        items: prev.items.map((item) => {
          if (item.id !== req.itemId) return item;
          const nextQty = item.quantity - qtyToDispatch;
          return {
            ...item,
            quantity: nextQty,
            status: computeItemStatus(nextQty, item.minStockLevel, item.condition),
            lastUpdated: today,
          };
        }),
        transactions: [
          {
            id: Math.max(0, ...prev.transactions.map((t) => t.id)) + 1,
            itemId: req.itemId,
            type: 'STOCK_OUT',
            quantity: qtyToDispatch,
            referenceNumber: `REQ-${id}`,
            date: today,
            performedBy: actor.fullName,
            departmentId: req.departmentId,
            requestedBy: req.requesterName,
            approvedBy: actor.fullName,
            purpose: req.purpose,
            notes: `Completed approved request #${id}`,
          },
          ...prev.transactions,
        ],
        auditLogs: appendAudit(
          prev,
          actor.username,
          'COMPLETE_REQUEST',
          `Completed & dispatched request #${id} (${qtyToDispatch} units)`,
          `REQ-${id}`
        ),
      },
      `Request #${id} completed and stock dispatched.`
    );
  }

  return ok(
    {
      ...prev,
      requests: prev.requests.map((r) => {
        if (r.id !== id) return r;
        if (status === 'Manager Approved') {
          return {
            ...r,
            approvalStatus: status,
            managerApprovedBy: actor.fullName,
            managerApprovalDate: today,
          };
        }
        return {
          ...r,
          approvalStatus: status,
          approvedQuantity: approvedQuantity ?? r.approvedQuantity ?? r.quantity,
          approvedBy: actor.fullName,
          approvalDate: today,
        };
      }),
      auditLogs: appendAudit(
        prev,
        actor.username,
        `${status.toUpperCase().replace(/\s+/g, '_')}_REQUEST`,
        `${status} inventory request #${id}`,
        `REQ-${id}`
      ),
    },
    `Request #${id} marked as ${status}.`
  );
}

export function saveUserAction(
  prev: PersistedState,
  actor: ActionActor,
  u: Omit<AppUser, 'id'> & { id?: number }
): ActionResult {
  if (!u.id && prev.users.some((x) => x.username.toLowerCase() === u.username.toLowerCase())) {
    return fail(prev, 'Username already exists.');
  }
  return ok(
    {
      ...prev,
      users: u.id
        ? prev.users.map((x) => (x.id === u.id ? { ...u, id: u.id } : x))
        : [...prev.users, { ...u, id: Math.max(0, ...prev.users.map((x) => x.id)) + 1 }],
      auditLogs: appendAudit(
        prev,
        actor.username,
        u.id ? 'UPDATE_USER' : 'CREATE_USER',
        `Saved user ${u.username} (${u.role})`,
        u.username
      ),
    },
    'User account saved.'
  );
}
