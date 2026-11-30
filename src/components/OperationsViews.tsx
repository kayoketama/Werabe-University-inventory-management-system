import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowDownToLine,
  ArrowUpFromLine,
  CheckCircle2,
  ClipboardList,
  Clock,
  FileText,
  Layers,
  RotateCcw,
  ScanBarcode,
  Search,
  ShieldAlert,
  Users,
  XCircle,
} from 'lucide-react';
import {
  DamagedAsset,
  Department,
  Employee,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  ItemCondition,
  LostAsset,
  LostInvestigationStatus,
  PurchaseRecord,
  RequestApprovalStatus,
  RequestPriority,
  ReturnedAsset,
  StockTransaction,
  Supplier,
} from '../types/inventory';
import {
  getDamageTypeSymbol,
  getTransactionSymbol,
  ItemVisual,
  SymbolTile,
} from './AssetSymbols';
import { BarcodeScannerModal } from './BarcodeTools';

export { PurchasesView } from './ProcurementFinanceViews';

/* ============================================================================
 * 1. STOCK IN / STOCK OUT VIEW (Barcode Scan + Condition + PO Reference)
 * ============================================================================ */
export const StockMovementView: React.FC<{
  mode: 'in' | 'out';
  items: InventoryItem[];
  suppliers: Supplier[];
  departments: Department[];
  purchases?: PurchaseRecord[];
  transactions: StockTransaction[];
  currentUserName: string;
  initialItemId?: number | null;
  onStockIn: (
    itemId: number,
    qty: number,
    supplierId: number | null,
    ref: string,
    date: string,
    receivedBy: string,
    notes: string,
    condition?: ItemCondition,
    purchaseId?: number | null
  ) => string | null | Promise<string | null>;
  onStockOut: (
    itemId: number,
    qty: number,
    deptId: number,
    requestedBy: string,
    approvedBy: string,
    date: string,
    purpose: string,
    notes: string
  ) => string | null | Promise<string | null>;
}> = ({
  mode,
  items,
  suppliers,
  departments,
  purchases = [],
  transactions,
  currentUserName,
  initialItemId,
  onStockIn,
  onStockOut,
}) => {
  const [itemId, setItemId] = useState<number>(initialItemId || items[0]?.id || 1);
  const [qty, setQty] = useState('1');
  const [supplierId, setSupplierId] = useState<string>(suppliers[0] ? String(suppliers[0].id) : '');
  const [purchaseId, setPurchaseId] = useState<string>('');
  const [condition, setCondition] = useState<ItemCondition>('New');
  const [deptId, setDeptId] = useState<number>(departments[0]?.id ?? 1);
  const [refNo, setRefNo] = useState('');
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [receivedBy, setReceivedBy] = useState(currentUserName);
  const [requestedBy, setRequestedBy] = useState('');
  const [approvedBy, setApprovedBy] = useState(currentUserName);
  const [purpose, setPurpose] = useState('');
  const [notes, setNotes] = useState('');
  const [scannerOpen, setScannerOpen] = useState(false);
  const [err, setErr] = useState('');

  useEffect(() => {
    if (initialItemId) setItemId(initialItemId);
  }, [initialItemId]);

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const selectedItem = items.find((i) => i.id === itemId);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const qNum = Number(qty);
    if (qNum <= 0) {
      setErr('Quantity must be greater than zero.');
      return;
    }
    if (mode === 'in') {
      if (!refNo.trim() || !receivedBy.trim()) {
        setErr('Please complete reference number and receiving officer.');
        return;
      }
      const res = await onStockIn(
        itemId,
        qNum,
        supplierId ? Number(supplierId) : null,
        refNo.trim(),
        date,
        receivedBy.trim(),
        notes.trim(),
        condition,
        purchaseId ? Number(purchaseId) : null
      );
      if (res) {
        setErr(res);
        return;
      }
      setRefNo('');
      setNotes('');
      setPurchaseId('');
    } else {
      if (!requestedBy.trim() || !approvedBy.trim() || !purpose.trim()) {
        setErr('Please complete requester, approver, and purpose.');
        return;
      }
      if (selectedItem && qNum > selectedItem.quantity) {
        setErr(`Insufficient stock available. Available balance is ${selectedItem.quantity} ${selectedItem.unit}.`);
        return;
      }
      const res = await onStockOut(
        itemId,
        qNum,
        deptId,
        requestedBy.trim(),
        approvedBy.trim(),
        date,
        purpose.trim(),
        notes.trim()
      );
      if (res) {
        setErr(res);
        return;
      }
      setRequestedBy('');
      setPurpose('');
      setNotes('');
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
          <div className="flex items-center gap-2.5">
            <div className={`flex h-9 w-9 items-center justify-center rounded-xl ${mode === 'in' ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-400' : 'bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-400'}`}>
              {mode === 'in' ? <ArrowDownToLine className="h-4 w-4" /> : <ArrowUpFromLine className="h-4 w-4" />}
            </div>
            <div>
              <h2 className="text-sm font-bold text-slate-900 dark:text-white">
                {mode === 'in' ? 'Record Incoming Stock' : 'Record Outgoing Stock'}
              </h2>
              <p className="text-[11px] text-slate-500 dark:text-slate-400">
                {mode === 'in' ? 'Increases active store balance' : 'Deducts stock for department use'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setScannerOpen(true)}
            className="inline-flex items-center gap-1 rounded-xl border border-sky-200 dark:border-sky-800 bg-sky-50 dark:bg-sky-950/40 px-2.5 py-1.5 text-[11px] font-semibold text-sky-800 dark:text-cyan-300 cursor-pointer"
          >
            <ScanBarcode className="h-3.5 w-3.5" /> Scan
          </button>
        </div>

        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Inventory Item *</label>
          <select value={itemId} onChange={(e) => setItemId(Number(e.target.value))} className="wru-input">
            {items.map((i) => <option key={i.id} value={i.id}>{i.itemCode} — {i.itemName} (Avail: {i.quantity})</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity *</label>
            <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Date *</label>
            <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="wru-input" />
          </div>
        </div>
        {mode === 'in' ? (
          <>
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Supplier</label>
                <select value={supplierId} onChange={(e) => setSupplierId(e.target.value)} className="wru-input">
                  <option value="">Direct / Internal Restock</option>
                  {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
                </select>
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Condition</label>
                <select value={condition} onChange={(e) => setCondition(e.target.value as ItemCondition)} className="wru-input">
                  {['New', 'Excellent', 'Good', 'Fair'].map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
            </div>
            {purchases.length > 0 && (
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Linked Purchase Order (Optional)</label>
                <select value={purchaseId} onChange={(e) => setPurchaseId(e.target.value)} className="wru-input">
                  <option value="">None (Direct Receipt)</option>
                  {purchases.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.poNumber || p.invoiceNumber} — {itemName(p.itemId)} ({p.quantity})
                    </option>
                  ))}
                </select>
              </div>
            )}
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Reference / Delivery Note # *</label>
              <input value={refNo} onChange={(e) => setRefNo(e.target.value)} placeholder="DEL-WRU-2026-021" className="wru-input font-mono" />
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Received By *</label>
              <input value={receivedBy} onChange={(e) => setReceivedBy(e.target.value)} className="wru-input" />
            </div>
          </>
        ) : (
          <>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Destination Department *</label>
              <select value={deptId} onChange={(e) => setDeptId(Number(e.target.value))} className="wru-input">
                {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Requested By *</label>
                <input value={requestedBy} onChange={(e) => setRequestedBy(e.target.value)} placeholder="Requester name" className="wru-input" />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Approved By *</label>
                <input value={approvedBy} onChange={(e) => setApprovedBy(e.target.value)} className="wru-input" />
              </div>
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Purpose *</label>
              <input value={purpose} onChange={(e) => setPurpose(e.target.value)} placeholder="Departmental allocation reason" className="wru-input" />
            </div>
          </>
        )}
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Notes</label>
          <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Optional remarks" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <button type="submit" className={`w-full rounded-xl py-2.5 font-semibold text-white shadow-sm cursor-pointer transition-colors ${mode === 'in' ? 'bg-emerald-600 hover:bg-emerald-500' : 'bg-amber-600 hover:bg-amber-500'}`}>
          {mode === 'in' ? 'Submit Stock In' : 'Submit Stock Out'}
        </button>
      </form>

      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div>
          <h3 className="text-lg font-bold text-slate-900 dark:text-white">Stock Movement Ledger</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">Chronological inventory inbounds, dispatches, issuances, returns, damage, lost &amp; audit logs</p>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Date</th>
                <th className="py-3 px-3 font-semibold">Type</th>
                <th className="py-3 px-3 font-semibold">Item</th>
                <th className="py-3 px-3 font-semibold text-right">Qty</th>
                <th className="py-3 px-3 font-semibold">Reference</th>
                <th className="py-3 px-3 font-semibold">Notes</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {transactions.map((tx) => (
                <tr key={tx.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3 font-mono text-slate-500 dark:text-slate-400 whitespace-nowrap">{tx.date}</td>
                  <td className="py-3 px-3 font-mono font-semibold text-slate-800 dark:text-slate-200 whitespace-nowrap">
                    <div className="flex items-center gap-2">
                      <SymbolTile spec={getTransactionSymbol(tx.type)} size="sm" />
                      <span>{tx.type}</span>
                    </div>
                  </td>
                  <td className="py-3 px-3 font-medium text-slate-900 dark:text-white">
                    <div className="flex items-center gap-2.5">
                      <ItemVisual itemName={itemName(tx.itemId)} size="sm" />
                      <span>{itemName(tx.itemId)}</span>
                    </div>
                  </td>
                  <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold">{tx.quantity}</td>
                  <td className="py-3 px-3 font-mono text-slate-500 dark:text-slate-400 whitespace-nowrap">{tx.referenceNumber}</td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{tx.notes || tx.purpose || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <BarcodeScannerModal
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        items={items}
        title={mode === 'in' ? 'Scan Item for Stock In' : 'Scan Item for Stock Out'}
        onDetected={(detected) => setItemId(detected.id)}
      />
    </div>
  );
};

/* ============================================================================
 * 2. ASSET ASSIGNMENT / ISSUED ITEMS VIEW (Barcode + Grouped Employee View)
 * ============================================================================ */
export const IssuedItemsView: React.FC<{
  issued: IssuedAsset[];
  items: InventoryItem[];
  employees: Employee[];
  departments: Department[];
  canManage: boolean;
  currentUserName?: string;
  initialItemId?: number | null;
  onIssue: (data: Omit<IssuedAsset, 'id' | 'status'>) => string | null | Promise<string | null>;
  onMarkIssueStatus?: (issueId: number, status: 'Lost' | 'Damaged') => void;
}> = ({
  issued,
  items,
  employees,
  departments,
  canManage,
  currentUserName = 'Officer',
  initialItemId,
  onIssue,
  onMarkIssueStatus,
}) => {
  const [viewMode, setViewMode] = useState<'table' | 'employee'>('table');
  const [itemId, setItemId] = useState<number>(initialItemId || items[0]?.id || 1);
  const [employeeId, setEmployeeId] = useState<number>(employees[0]?.id ?? 1);
  const [departmentId, setDepartmentId] = useState<number>(departments[0]?.id ?? 1);
  const [qty, setQty] = useState('1');
  const [issueDate, setIssueDate] = useState(new Date().toISOString().slice(0, 10));
  const [expectedReturnDate, setExpectedReturnDate] = useState('2026-12-30');
  const [notes, setNotes] = useState('');
  const [scannerOpen, setScannerOpen] = useState(false);
  const [err, setErr] = useState('');

  useEffect(() => {
    if (initialItemId) setItemId(initialItemId);
  }, [initialItemId]);

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const empName = (id: number) => employees.find((e) => e.id === id)?.fullName ?? '—';
  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';

  const groupedByEmployee = useMemo(() => {
    const map = new Map<number, { employee: Employee | undefined; rows: IssuedAsset[] }>();
    issued.forEach((row) => {
      const existing = map.get(row.employeeId) ?? {
        employee: employees.find((e) => e.id === row.employeeId),
        rows: [],
      };
      existing.rows.push(row);
      map.set(row.employeeId, existing);
    });
    return Array.from(map.values());
  }, [issued, employees]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const q = Number(qty);
    if (q <= 0) { setErr('Quantity must be greater than zero.'); return; }
    if (expectedReturnDate && expectedReturnDate < issueDate) {
      setErr('Expected return date cannot be earlier than issue date.');
      return;
    }
    const res = await onIssue({
      itemId,
      employeeId,
      departmentId,
      quantity: q,
      issueDate,
      expectedReturnDate,
      issuedBy: currentUserName,
      notes: notes.trim(),
    });
    if (res) { setErr(res); return; }
    setNotes('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className={`${canManage ? 'lg:col-span-2' : 'lg:col-span-3'} surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4`}>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <ClipboardList className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Asset Assignment &amp; Custody</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Track multiple assets assigned per employee/department with unique Asset Codes
              </p>
            </div>
          </div>
          <div className="inline-flex rounded-xl border border-slate-200 dark:border-slate-700 p-1 text-xs">
            <button
              type="button"
              onClick={() => setViewMode('table')}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 font-semibold cursor-pointer ${
                viewMode === 'table' ? 'bg-[#021d6b] text-white' : 'text-slate-600 dark:text-slate-300'
              }`}
            >
              <Layers className="h-3.5 w-3.5" /> Ledger View
            </button>
            <button
              type="button"
              onClick={() => setViewMode('employee')}
              className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 font-semibold cursor-pointer ${
                viewMode === 'employee' ? 'bg-[#021d6b] text-white' : 'text-slate-600 dark:text-slate-300'
              }`}
            >
              <Users className="h-3.5 w-3.5" /> By Employee
            </button>
          </div>
        </div>

        {viewMode === 'table' ? (
          <div className="overflow-x-auto wru-scroll">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
                <tr>
                  <th className="py-3 px-3 font-semibold">Asset Code</th>
                  <th className="py-3 px-3 font-semibold">Item</th>
                  <th className="py-3 px-3 font-semibold">Employee &amp; Dept</th>
                  <th className="py-3 px-3 font-semibold text-right">Qty</th>
                  <th className="py-3 px-3 font-semibold">Issued / Due</th>
                  <th className="py-3 px-3 font-semibold">Status</th>
                  {canManage && onMarkIssueStatus && <th className="py-3 px-3 font-semibold text-right">Action</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                {issued.map((row) => {
                  const name = itemName(row.itemId);
                  return (
                    <tr key={row.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                      <td className="py-3 px-3 font-mono font-semibold text-sky-800 dark:text-cyan-300 whitespace-nowrap">
                        {row.assetCode || `AST-WRU-${String(row.id).padStart(4, '0')}`}
                      </td>
                      <td className="py-3 px-3 font-semibold text-slate-900 dark:text-white">
                        <div className="flex items-center gap-2.5">
                          <ItemVisual itemName={name} size="sm" />
                          <div>
                            <div>{name}</div>
                            <div className="text-[10px] font-normal text-slate-500">By {row.issuedBy}</div>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 px-3">
                        <div className="font-medium text-slate-800 dark:text-slate-200">{empName(row.employeeId)}</div>
                        <div className="text-[11px] text-slate-500">{deptName(row.departmentId)}</div>
                      </td>
                      <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold">{row.quantity}</td>
                      <td className="py-3 px-3 font-mono text-[11px] text-slate-500 dark:text-slate-400 whitespace-nowrap">{row.issueDate} → {row.expectedReturnDate}</td>
                      <td className="py-3 px-3 whitespace-nowrap">
                        <span
                          className={`inline-flex items-center gap-1 font-semibold ${
                            row.status === 'Returned'
                              ? 'text-emerald-600 dark:text-emerald-400'
                              : row.status === 'Overdue' || row.status === 'Lost' || row.status === 'Damaged'
                              ? 'text-red-600 dark:text-red-400'
                              : 'text-sky-600 dark:text-cyan-400'
                          }`}
                        >
                          {row.status === 'Returned' ? <CheckCircle2 className="h-3.5 w-3.5" /> : row.status === 'Overdue' ? <Clock className="h-3.5 w-3.5" /> : null}
                          {row.status}
                        </span>
                      </td>
                      {canManage && onMarkIssueStatus && (
                        <td className="py-3 px-3 text-right whitespace-nowrap space-x-1">
                          {(row.status === 'Active' || row.status === 'Overdue') && (
                            <>
                              <button
                                type="button"
                                onClick={() => onMarkIssueStatus(row.id, 'Damaged')}
                                className="rounded-lg border border-amber-200 px-2 py-1 text-[10px] font-semibold text-amber-700 hover:bg-amber-50 cursor-pointer"
                              >
                                Damaged
                              </button>
                              <button
                                type="button"
                                onClick={() => onMarkIssueStatus(row.id, 'Lost')}
                                className="rounded-lg border border-red-200 px-2 py-1 text-[10px] font-semibold text-red-600 hover:bg-red-50 cursor-pointer"
                              >
                                Lost
                              </button>
                            </>
                          )}
                        </td>
                      )}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="space-y-3">
            {groupedByEmployee.map((group) => (
              <div key={group.employee?.id ?? 'unknown'} className="rounded-xl border border-slate-200 dark:border-slate-800 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2 pb-2 border-b border-slate-100 dark:border-slate-800">
                  <div>
                    <div className="text-sm font-bold text-slate-900 dark:text-white">
                      {group.employee?.fullName ?? 'Employee'}
                    </div>
                    <div className="text-[11px] text-slate-500">
                      {group.employee ? deptName(group.employee.departmentId) : '—'} · {group.employee?.position}
                    </div>
                  </div>
                  <span className="rounded-lg bg-sky-50 dark:bg-sky-950/50 px-2.5 py-1 text-[11px] font-mono font-semibold text-sky-800 dark:text-cyan-300">
                    {group.rows.length} assignment(s)
                  </span>
                </div>
                <div className="mt-2.5 space-y-1.5 text-xs">
                  {group.rows.map((r) => (
                    <div key={r.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-slate-50 dark:bg-slate-950/50 px-3 py-2">
                      <div>
                        <span className="font-mono font-semibold text-sky-800 dark:text-cyan-300 mr-2">
                          {r.assetCode || `AST-WRU-${String(r.id).padStart(4, '0')}`}
                        </span>
                        <span className="font-semibold text-slate-900 dark:text-white">{itemName(r.itemId)}</span>
                        <span className="ml-2 font-mono text-slate-500">×{r.quantity}</span>
                      </div>
                      <div className="flex items-center gap-3 font-mono text-[11px]">
                        <span className="text-slate-500">Due {r.expectedReturnDate}</span>
                        <span className={r.status === 'Overdue' ? 'text-red-600 font-bold' : r.status === 'Returned' ? 'text-emerald-600 font-bold' : 'text-sky-700 font-bold'}>
                          {r.status}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {canManage && (
        <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
          <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
            <div>
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">Issue Asset</h3>
              <p className="text-[11px] text-slate-500 dark:text-slate-400">Assign custody with Asset Code &amp; due date</p>
            </div>
            <button
              type="button"
              onClick={() => setScannerOpen(true)}
              className="inline-flex items-center gap-1 rounded-xl border border-sky-200 dark:border-sky-800 bg-sky-50 dark:bg-sky-950/40 px-2.5 py-1.5 text-[11px] font-semibold text-sky-800 dark:text-cyan-300 cursor-pointer"
            >
              <ScanBarcode className="h-3.5 w-3.5" /> Scan
            </button>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Asset Item *</label>
            <select value={itemId} onChange={(e) => setItemId(Number(e.target.value))} className="wru-input">
              {items.map((i) => <option key={i.id} value={i.id}>{i.itemCode} — {i.itemName} (Avail: {i.quantity})</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Recipient Employee *</label>
            <select
              value={employeeId}
              onChange={(e) => {
                const eid = Number(e.target.value);
                setEmployeeId(eid);
                const emp = employees.find((em) => em.id === eid);
                if (emp) setDepartmentId(emp.departmentId);
              }}
              className="wru-input"
            >
              {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department *</label>
            <select value={departmentId} onChange={(e) => setDepartmentId(Number(e.target.value))} className="wru-input">
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity *</label>
            <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Issue Date</label>
              <input type="date" value={issueDate} onChange={(e) => setIssueDate(e.target.value)} className="wru-input" />
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Expected Return</label>
              <input type="date" value={expectedReturnDate} onChange={(e) => setExpectedReturnDate(e.target.value)} className="wru-input" />
            </div>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Issuance Remarks</label>
            <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Lab / seminar allocation note" className="wru-input" />
          </div>
          {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
          <button type="submit" className="w-full rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
            Issue Asset
          </button>
        </form>
      )}

      <BarcodeScannerModal
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        items={items}
        title="Scan Asset Barcode to Issue"
        onDetected={(detected) => setItemId(detected.id)}
      />
    </div>
  );
};

/* ============================================================================
 * 3. RETURNED ITEMS VIEW (Asset Lookup + Excellent/Good/Fair/Damaged/Lost)
 * ============================================================================ */
export const ReturnedItemsView: React.FC<{
  returned: ReturnedAsset[];
  issued: IssuedAsset[];
  items: InventoryItem[];
  employees: Employee[];
  onRecordReturn: (r: Omit<ReturnedAsset, 'id' | 'itemId'>) => string | null | Promise<string | null>;
}> = ({ returned, issued, items, employees, onRecordReturn }) => {
  const activeIssued = issued.filter((i) => i.status === 'Active' || i.status === 'Overdue');
  const [issueId, setIssueId] = useState<number>(activeIssued[0]?.id ?? 0);
  const [lookupCode, setLookupCode] = useState('');
  const selectedIssue = activeIssued.find((i) => i.id === issueId) ?? null;

  const [empId, setEmpId] = useState<number>(selectedIssue?.employeeId ?? employees[0]?.id ?? 1);
  const [returnDate, setReturnDate] = useState(new Date().toISOString().slice(0, 10));
  const [before, setBefore] = useState<ItemCondition>('Good');
  const [after, setAfter] = useState<ItemCondition>('Good');
  const [remarks, setRemarks] = useState('');
  const [scannerOpen, setScannerOpen] = useState(false);
  const [err, setErr] = useState('');

  useEffect(() => {
    if (selectedIssue) setEmpId(selectedIssue.employeeId);
  }, [selectedIssue]);

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const empName = (id: number) => employees.find((e) => e.id === id)?.fullName ?? '—';

  const handleLookup = (code: string) => {
    setLookupCode(code);
    const q = code.trim().toLowerCase();
    if (!q) return;
    const match = activeIssued.find((a) => {
      const it = items.find((i) => i.id === a.itemId);
      return (
        (a.assetCode || `AST-WRU-${String(a.id).padStart(4, '0')}`).toLowerCase().includes(q) ||
        (it?.itemCode || '').toLowerCase().includes(q)
      );
    });
    if (match) setIssueId(match.id);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!issueId) { setErr('No active issued asset selected.'); return; }
    const res = await onRecordReturn({ issueId, returnedByEmployeeId: empId, returnDate, conditionBefore: before, conditionAfter: after, remarks: remarks.trim() });
    if (res) { setErr(res); return; }
    setRemarks('');
    setLookupCode('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-400">
            <RotateCcw className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Returned Assets Log</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">Inspect condition upon return, restore store balances, or route damaged/lost items</p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Issue #</th>
                <th className="py-3 px-3 font-semibold">Item</th>
                <th className="py-3 px-3 font-semibold">Returned By</th>
                <th className="py-3 px-3 font-semibold">Date</th>
                <th className="py-3 px-3 font-semibold">Condition (Before → After)</th>
                <th className="py-3 px-3 font-semibold">Remarks</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {returned.map((r) => {
                const name = itemName(r.itemId);
                return (
                  <tr key={r.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    <td className="py-3 px-3 font-mono font-semibold text-slate-700 dark:text-slate-300">#{r.issueId}</td>
                    <td className="py-3 px-3 font-semibold text-slate-900 dark:text-white">
                      <div className="flex items-center gap-2.5">
                        <ItemVisual itemName={name} size="sm" />
                        <span>{name}</span>
                      </div>
                    </td>
                    <td className="py-3 px-3 text-slate-700 dark:text-slate-300">{empName(r.returnedByEmployeeId)}</td>
                    <td className="py-3 px-3 font-mono text-slate-500 dark:text-slate-400 whitespace-nowrap">{r.returnDate}</td>
                    <td className="py-3 px-3 text-slate-700 dark:text-slate-300 whitespace-nowrap">{r.conditionBefore} → <span className="font-semibold text-slate-900 dark:text-white">{r.conditionAfter}</span></td>
                    <td className="py-3 px-3 text-slate-600 dark:text-slate-400">{r.remarks}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
          <div>
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">Record Asset Return</h3>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">Scan barcode or search asset code</p>
          </div>
          <button
            type="button"
            onClick={() => setScannerOpen(true)}
            className="inline-flex items-center gap-1 rounded-xl border border-sky-200 dark:border-sky-800 bg-sky-50 dark:bg-sky-950/40 px-2.5 py-1.5 text-[11px] font-semibold text-sky-800 dark:text-cyan-300 cursor-pointer"
          >
            <ScanBarcode className="h-3.5 w-3.5" /> Scan
          </button>
        </div>
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-3.5 w-3.5 text-slate-400" />
          <input
            value={lookupCode}
            onChange={(e) => handleLookup(e.target.value)}
            placeholder="Lookup Asset Code or Item Code..."
            className="wru-input pl-8 font-mono"
          />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Active Issued Record *</label>
          <select value={issueId} onChange={(e) => setIssueId(Number(e.target.value))} className="wru-input">
            {activeIssued.length === 0 && <option value={0}>No active issued items</option>}
            {activeIssued.map((a) => (
              <option key={a.id} value={a.id}>
                {a.assetCode || `#${a.id}`} — {itemName(a.itemId)} ({empName(a.employeeId)})
              </option>
            ))}
          </select>
        </div>
        {selectedIssue && (
          <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 border border-slate-200 dark:border-slate-800 p-3 space-y-1 text-[11px]">
            <div className="flex justify-between">
              <span className="text-slate-500">Assigned To</span>
              <span className="font-semibold text-slate-900 dark:text-white">{empName(selectedIssue.employeeId)}</span>
            </div>
            <div className="flex justify-between font-mono">
              <span className="text-slate-500">Issued → Due</span>
              <span className="text-slate-800 dark:text-slate-200">{selectedIssue.issueDate} → {selectedIssue.expectedReturnDate}</span>
            </div>
          </div>
        )}
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Returned By Employee *</label>
          <select value={empId} onChange={(e) => setEmpId(Number(e.target.value))} className="wru-input">
            {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Return Date</label>
          <input type="date" value={returnDate} onChange={(e) => setReturnDate(e.target.value)} className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Condition Before</label>
            <select value={before} onChange={(e) => setBefore(e.target.value as ItemCondition)} className="wru-input">
              <option value="New">New</option><option value="Excellent">Excellent</option><option value="Good">Good</option><option value="Fair">Fair</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Return Condition</label>
            <select value={after} onChange={(e) => setAfter(e.target.value as ItemCondition)} className="wru-input">
              <option value="Excellent">Excellent</option><option value="Good">Good</option><option value="Fair">Fair</option><option value="Damaged">Damaged</option><option value="Lost">Lost</option>
            </select>
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Inspection Remarks</label>
          <input value={remarks} onChange={(e) => setRemarks(e.target.value)} placeholder="Accessories and physical inspection notes" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <button type="submit" disabled={activeIssued.length === 0} className="w-full rounded-xl bg-emerald-600 hover:bg-emerald-500 disabled:opacity-40 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
          Record Return &amp; Update Stock
        </button>
      </form>

      <BarcodeScannerModal
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        items={items}
        title="Scan Returned Item Barcode"
        onDetected={(detected) => {
          const match = activeIssued.find((a) => a.itemId === detected.id);
          if (match) setIssueId(match.id);
          else setErr(`No active issued custody record found for ${detected.itemCode}.`);
        }}
      />
    </div>
  );
};

/* ============================================================================
 * 4. DAMAGED ITEMS VIEW (Damage Types, Actions & Repair Status Tracking)
 * ============================================================================ */
export const DamagedItemsView: React.FC<{
  damaged: DamagedAsset[];
  items: InventoryItem[];
  onRecordDamage: (d: Omit<DamagedAsset, 'id'>) => string | null | Promise<string | null>;
  onUpdateDamageStatus?: (id: number, status: NonNullable<DamagedAsset['status']>) => void;
}> = ({ damaged, items, onRecordDamage, onUpdateDamageStatus }) => {
  const [itemId, setItemId] = useState<number>(items[0]?.id ?? 1);
  const [assetCode, setAssetCode] = useState('');
  const [qty, setQty] = useState('1');
  const [damageType, setDamageType] = useState<DamagedAsset['damageType']>('Physical Damage');
  const [reportedBy, setReportedBy] = useState('');
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10));
  const [estimatedLoss, setEstimatedLoss] = useState('0');
  const [actionTaken, setActionTaken] = useState<DamagedAsset['actionTaken']>('Repair');
  const [status, setStatus] = useState<NonNullable<DamagedAsset['status']>>('Reported');
  const [description, setDescription] = useState('');
  const [err, setErr] = useState('');

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const q = Number(qty);
    const loss = Number(estimatedLoss);
    if (q <= 0 || Number.isNaN(loss) || loss < 0 || !reportedBy.trim() || !description.trim()) {
      setErr('Please provide valid quantity, non-negative loss, reporter, and description.');
      return;
    }
    const res = await onRecordDamage({
      assetCode: assetCode.trim().toUpperCase() || undefined,
      itemId,
      quantity: q,
      damageType,
      description: description.trim(),
      reportedBy: reportedBy.trim(),
      date,
      estimatedLoss: loss,
      actionTaken,
      status,
    });
    if (res) { setErr(res); return; }
    setAssetCode(''); setReportedBy(''); setDescription('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-red-50 text-red-700 dark:bg-red-950/60 dark:text-red-400">
            <ShieldAlert className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Damaged &amp; Unserviceable Assets</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">Incident logs, estimated loss valuation, disposition action, and repair status</p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Asset &amp; Item</th>
                <th className="py-3 px-3 font-semibold text-right">Qty</th>
                <th className="py-3 px-3 font-semibold">Damage Type</th>
                <th className="py-3 px-3 font-semibold">Action Taken</th>
                <th className="py-3 px-3 font-semibold text-right">Est. Loss (ETB)</th>
                <th className="py-3 px-3 font-semibold">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {damaged.map((d) => (
                <tr key={d.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3">
                    <div className="flex items-center gap-2.5">
                      <ItemVisual itemName={itemName(d.itemId)} size="sm" />
                      <SymbolTile spec={getDamageTypeSymbol(d.damageType)} size="sm" />
                      <div>
                        <div className="font-semibold text-slate-900 dark:text-white">{itemName(d.itemId)}</div>
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">
                          {d.assetCode ? `${d.assetCode} · ` : ''}{d.description}
                        </div>
                        <div className="text-[10px] font-mono text-slate-400">{d.reportedBy} · {d.date}</div>
                      </div>
                    </div>
                  </td>
                  <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold">{d.quantity}</td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300">{d.damageType}</td>
                  <td className="py-3 px-3 font-medium text-slate-700 dark:text-slate-300 whitespace-nowrap">{d.actionTaken}</td>
                  <td className="py-3 px-3 text-right font-mono tabular-nums text-red-600 dark:text-red-400 font-semibold whitespace-nowrap">{d.estimatedLoss.toLocaleString('en-US', { minimumFractionDigits: 2 })}</td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    {onUpdateDamageStatus ? (
                      <select
                        value={d.status || 'Reported'}
                        onChange={(e) => onUpdateDamageStatus(d.id, e.target.value as NonNullable<DamagedAsset['status']>)}
                        className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-2 py-1 text-[11px] font-semibold"
                      >
                        <option value="Reported">Reported</option>
                        <option value="Under Repair">Under Repair</option>
                        <option value="Resolved">Resolved</option>
                        <option value="Disposed">Disposed</option>
                      </select>
                    ) : (
                      <span className="font-semibold">{d.status || 'Reported'}</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">Report Damaged Item</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Deduct damaged units and log loss valuation</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Affected Item *</label>
          <select value={itemId} onChange={(e) => setItemId(Number(e.target.value))} className="wru-input">
            {items.map((i) => <option key={i.id} value={i.id}>{i.itemCode} — {i.itemName} (Avail: {i.quantity})</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Asset Code</label>
            <input value={assetCode} onChange={(e) => setAssetCode(e.target.value)} placeholder="DMG-WRU-..." className="wru-input font-mono" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Damaged Qty *</label>
            <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Damage Type</label>
            <select value={damageType} onChange={(e) => setDamageType(e.target.value as DamagedAsset['damageType'])} className="wru-input">
              {['Broken', 'Expired', 'Water Damage', 'Electrical Damage', 'Physical Damage', 'Other'].map((t) => <option key={t} value={t}>{t}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Action Taken</label>
            <select value={actionTaken} onChange={(e) => setActionTaken(e.target.value as DamagedAsset['actionTaken'])} className="wru-input">
              {['Repair', 'Replace', 'Dispose', 'Under Investigation'].map((a) => <option key={a} value={a}>{a}</option>)}
            </select>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Reported By *</label>
            <input value={reportedBy} onChange={(e) => setReportedBy(e.target.value)} placeholder="Officer name" className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Status</label>
            <select value={status} onChange={(e) => setStatus(e.target.value as NonNullable<DamagedAsset['status']>)} className="wru-input">
              <option value="Reported">Reported</option>
              <option value="Under Repair">Under Repair</option>
              <option value="Resolved">Resolved</option>
              <option value="Disposed">Disposed</option>
            </select>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Incident Date</label>
            <input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Est. Loss (ETB) *</label>
            <input type="number" min="0" step="0.01" value={estimatedLoss} onChange={(e) => setEstimatedLoss(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Incident Description *</label>
          <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Describe cause and extent of damage..." className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <button type="submit" className="w-full rounded-xl bg-red-600 hover:bg-red-500 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
          Record Damage Report
        </button>
      </form>
    </div>
  );
};

/* ============================================================================
 * 5. LOST ASSETS VIEW (Missing / Lost Asset Investigation & Recovery)
 * ============================================================================ */
export const LostAssetsView: React.FC<{
  lostAssets: LostAsset[];
  items: InventoryItem[];
  employees: Employee[];
  departments: Department[];
  currentUserName: string;
  onReportLost: (entry: Omit<LostAsset, 'id' | 'lostCode'>) => string | null;
  onUpdateLostStatus: (id: number, status: LostInvestigationStatus, resolution: string) => void;
}> = ({ lostAssets, items, employees, departments, currentUserName, onReportLost, onUpdateLostStatus }) => {
  const [itemId, setItemId] = useState<number>(items[0]?.id ?? 1);
  const [assetCode, setAssetCode] = useState('');
  const [qty, setQty] = useState('1');
  const [employeeId, setEmployeeId] = useState<string>(employees[0] ? String(employees[0].id) : '');
  const [departmentId, setDepartmentId] = useState<string>(departments[0] ? String(departments[0].id) : '');
  const [reportedDate, setReportedDate] = useState(new Date().toISOString().slice(0, 10));
  const [estimatedValue, setEstimatedValue] = useState(String(items[0]?.unitPrice ?? 0));
  const [description, setDescription] = useState('');
  const [resolution, setResolution] = useState('');
  const [err, setErr] = useState('');

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const empName = (id: number | null) => (id ? employees.find((e) => e.id === id)?.fullName ?? '—' : 'Store Custody');
  const deptName = (id: number | null) => (id ? departments.find((d) => d.id === id)?.name ?? '—' : 'Central Store');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const q = Number(qty);
    const val = Number(estimatedValue);
    if (q <= 0 || Number.isNaN(val) || val < 0 || !description.trim()) {
      setErr('Enter positive quantity, valid value, and loss description.');
      return;
    }
    const res = onReportLost({
      itemId,
      assetCode: assetCode.trim().toUpperCase() || `${items.find((i) => i.id === itemId)?.itemCode || 'WRU'}-MISSING`,
      quantity: q,
      employeeId: employeeId ? Number(employeeId) : null,
      departmentId: departmentId ? Number(departmentId) : null,
      reportedDate,
      reportedBy: currentUserName,
      description: description.trim(),
      estimatedValue: val,
      investigationStatus: 'Reported',
      resolution: resolution.trim() || 'Pending property committee investigation',
    });
    if (res) { setErr(res); return; }
    setAssetCode('');
    setDescription('');
    setResolution('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-rose-50 text-rose-700 dark:bg-rose-950/60 dark:text-rose-400">
            <AlertTriangle className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Lost &amp; Missing Assets Registry</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Investigation tracking; marking an asset as Recovered automatically restores inventory balance
            </p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Lost ID</th>
                <th className="py-3 px-3 font-semibold">Item &amp; Asset Code</th>
                <th className="py-3 px-3 font-semibold">Custodian / Dept</th>
                <th className="py-3 px-3 font-semibold text-right">Qty / Value (ETB)</th>
                <th className="py-3 px-3 font-semibold">Investigation Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {lostAssets.map((l) => (
                <tr key={l.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45">
                  <td className="py-3 px-3 font-mono font-semibold text-rose-700 dark:text-rose-400 whitespace-nowrap">
                    {l.lostCode}
                    <div className="text-[10px] text-slate-400">{l.reportedDate}</div>
                  </td>
                  <td className="py-3 px-3">
                    <div className="font-semibold text-slate-900 dark:text-white">{itemName(l.itemId)}</div>
                    <div className="font-mono text-[10px] text-sky-700 dark:text-cyan-400">{l.assetCode}</div>
                    <div className="text-[11px] text-slate-500">{l.description}</div>
                  </td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300">
                    <div>{empName(l.employeeId)}</div>
                    <div className="text-[11px] text-slate-500">{deptName(l.departmentId)}</div>
                  </td>
                  <td className="py-3 px-3 text-right font-mono whitespace-nowrap">
                    <div className="font-bold text-slate-900 dark:text-white">{l.quantity}</div>
                    <div className="text-red-600 dark:text-red-400">ETB {l.estimatedValue.toLocaleString()}</div>
                  </td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    <select
                      value={l.investigationStatus}
                      onChange={(e) =>
                        onUpdateLostStatus(
                          l.id,
                          e.target.value as LostInvestigationStatus,
                          l.resolution
                        )
                      }
                      className="rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-2 py-1 text-[11px] font-semibold"
                    >
                      <option value="Reported">Reported</option>
                      <option value="Under Investigation">Under Investigation</option>
                      <option value="Recovered">Recovered</option>
                      <option value="Confirmed Lost">Confirmed Lost</option>
                      <option value="Closed">Closed</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">Report Lost Asset</h3>
          <p className="text-[11px] text-slate-500">Log missing equipment and adjust active stock</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Item *</label>
          <select
            value={itemId}
            onChange={(e) => {
              const id = Number(e.target.value);
              setItemId(id);
              const found = items.find((i) => i.id === id);
              if (found) setEstimatedValue(String(found.unitPrice * Math.max(1, Number(qty) || 1)));
            }}
            className="wru-input"
          >
            {items.map((i) => <option key={i.id} value={i.id}>{i.itemCode} — {i.itemName} (Avail: {i.quantity})</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Asset Code</label>
            <input value={assetCode} onChange={(e) => setAssetCode(e.target.value)} placeholder="AST-WRU-..." className="wru-input font-mono" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity *</label>
            <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} className="wru-input font-mono" />
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Assigned To</label>
            <select value={employeeId} onChange={(e) => setEmployeeId(e.target.value)} className="wru-input">
              <option value="">Central Store Custody</option>
              {employees.map((e) => <option key={e.id} value={e.id}>{e.fullName}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department</label>
            <select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} className="wru-input">
              <option value="">Central Store</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Reported Date</label>
            <input type="date" value={reportedDate} onChange={(e) => setReportedDate(e.target.value)} className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Est. Value (ETB)</label>
            <input type="number" min="0" step="0.01" value={estimatedValue} onChange={(e) => setEstimatedValue(e.target.value)} className="wru-input font-mono" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Incident Description *</label>
          <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Circumstances of disappearance..." className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Initial Resolution Note</label>
          <input value={resolution} onChange={(e) => setResolution(e.target.value)} placeholder="Investigation unit / action" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-red-700">{err}</div>}
        <button type="submit" className="w-full rounded-xl bg-rose-600 hover:bg-rose-500 py-2.5 font-semibold text-white cursor-pointer">
          Submit Lost Asset Report
        </button>
      </form>
    </div>
  );
};

/* ============================================================================
 * 6. INVENTORY REQUESTS VIEW (Priority + Multi-Step Approval + Partial Qty)
 * ============================================================================ */
export const RequestsView: React.FC<{
  requests: InventoryRequest[];
  items: InventoryItem[];
  departments: Department[];
  canManagerApprove?: boolean;
  canApprove: boolean;
  canComplete: boolean;
  currentUserName?: string;
  onSubmitRequest: (req: Omit<InventoryRequest, 'id' | 'approvalStatus' | 'approvedBy' | 'approvalDate'>) => string | null | Promise<string | null>;
  onUpdateStatus: (id: number, status: RequestApprovalStatus, approvedQuantity?: number, remarks?: string) => void;
}> = ({
  requests,
  items,
  departments,
  canManagerApprove = false,
  canApprove,
  canComplete,
  currentUserName = 'Current User',
  onSubmitRequest,
  onUpdateStatus,
}) => {
  const [departmentId, setDepartmentId] = useState<number>(departments[0]?.id ?? 1);
  const [itemId, setItemId] = useState<number>(items[0]?.id ?? 1);
  const [qty, setQty] = useState('1');
  const [priority, setPriority] = useState<RequestPriority>('Normal');
  const [purpose, setPurpose] = useState('');
  const [remarks, setRemarks] = useState('');
  const [partialMap, setPartialMap] = useState<Record<number, string>>({});
  const [err, setErr] = useState('');

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const q = Number(qty);
    if (q <= 0 || !purpose.trim()) { setErr('Please specify positive quantity and purpose.'); return; }
    const res = await onSubmitRequest({
      requesterName: currentUserName,
      departmentId,
      itemId,
      quantity: q,
      approvedQuantity: q,
      priority,
      purpose: purpose.trim(),
      requestDate: new Date().toISOString().slice(0, 10),
      remarks: remarks.trim(),
    });
    if (res) { setErr(res); return; }
    setPurpose(''); setRemarks('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
            <FileText className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Department &amp; Staff Requisitions</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Multi-step approval: Pending → Manager Approved → Inventory Approved / Partially Approved → Completed
            </p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Requester · Dept</th>
                <th className="py-3 px-3 font-semibold">Item &amp; Priority</th>
                <th className="py-3 px-3 font-semibold text-right">Req / Appr</th>
                <th className="py-3 px-3 font-semibold">Purpose</th>
                <th className="py-3 px-3 font-semibold">Workflow Status</th>
                <th className="py-3 px-3 font-semibold text-right">Decision</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {requests.map((r) => {
                const name = itemName(r.itemId);
                const partialVal = partialMap[r.id] ?? String(Math.max(1, r.quantity - 1));
                const prio = r.priority ?? 'Normal';
                return (
                  <tr key={r.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    <td className="py-3 px-3">
                      <div className="font-semibold text-slate-900 dark:text-white">{r.requesterName}</div>
                      <div className="text-[11px] text-slate-500 dark:text-slate-400">{deptName(r.departmentId)} · {r.requestDate}</div>
                    </td>
                    <td className="py-3 px-3 font-medium text-slate-900 dark:text-white">
                      <div className="flex items-center gap-2.5">
                        <ItemVisual itemName={name} size="sm" />
                        <div>
                          <div>{name}</div>
                          <span
                            className={`inline-block mt-0.5 rounded px-1.5 py-0.5 text-[10px] font-bold ${
                              prio === 'Urgent'
                                ? 'bg-red-100 text-red-700'
                                : prio === 'High'
                                ? 'bg-amber-100 text-amber-800'
                                : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'
                            }`}
                          >
                            {prio}
                          </span>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold whitespace-nowrap">
                      {r.quantity} {r.approvedQuantity && r.approvedQuantity !== r.quantity ? `(Appr: ${r.approvedQuantity})` : ''}
                    </td>
                    <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{r.purpose}</td>
                    <td className="py-3 px-3 whitespace-nowrap">
                      <span
                        className={`inline-flex items-center gap-1 font-semibold ${
                          r.approvalStatus === 'Approved' || r.approvalStatus === 'Completed'
                            ? 'text-emerald-600 dark:text-emerald-400'
                            : r.approvalStatus === 'Rejected' || r.approvalStatus === 'Cancelled'
                            ? 'text-red-600 dark:text-red-400'
                            : r.approvalStatus === 'Manager Approved' || r.approvalStatus === 'Partially Approved'
                            ? 'text-sky-700 dark:text-cyan-300'
                            : 'text-amber-600 dark:text-amber-400'
                        }`}
                      >
                        {r.approvalStatus === 'Approved' || r.approvalStatus === 'Completed' ? (
                          <CheckCircle2 className="h-3.5 w-3.5" />
                        ) : r.approvalStatus === 'Rejected' || r.approvalStatus === 'Cancelled' ? (
                          <XCircle className="h-3.5 w-3.5" />
                        ) : (
                          <Clock className="h-3.5 w-3.5" />
                        )}
                        {r.approvalStatus}
                      </span>
                    </td>
                    <td className="py-3 px-3 text-right whitespace-nowrap space-x-1">
                      {(canManagerApprove || canApprove) && r.approvalStatus === 'Pending' && (
                        <>
                          <button
                            onClick={() => onUpdateStatus(r.id, 'Manager Approved')}
                            className="rounded-lg bg-sky-700 hover:bg-sky-600 px-2 py-1 text-[10px] font-semibold text-white cursor-pointer"
                          >
                            Mgr Approve
                          </button>
                          <button
                            onClick={() => onUpdateStatus(r.id, 'Rejected')}
                            className="rounded-lg bg-red-600 hover:bg-red-500 px-2 py-1 text-[10px] font-semibold text-white cursor-pointer"
                          >
                            Reject
                          </button>
                        </>
                      )}
                      {canApprove && (r.approvalStatus === 'Manager Approved' || r.approvalStatus === 'Pending') && (
                        <>
                          <button
                            onClick={() => onUpdateStatus(r.id, 'Approved', r.quantity)}
                            className="rounded-lg bg-emerald-600 hover:bg-emerald-500 px-2 py-1 text-[10px] font-semibold text-white cursor-pointer"
                          >
                            Approve All
                          </button>
                          {r.quantity > 1 && (
                            <span className="inline-flex items-center gap-1">
                              <input
                                type="number"
                                min="1"
                                max={r.quantity}
                                value={partialVal}
                                onChange={(e) => setPartialMap((prev) => ({ ...prev, [r.id]: e.target.value }))}
                                className="w-11 rounded border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 px-1 py-0.5 text-[10px] font-mono text-center"
                              />
                              <button
                                onClick={() => onUpdateStatus(r.id, 'Partially Approved', Math.min(r.quantity, Math.max(1, Number(partialVal) || 1)))}
                                className="rounded-lg bg-amber-600 hover:bg-amber-500 px-2 py-1 text-[10px] font-semibold text-white cursor-pointer"
                              >
                                Partial
                              </button>
                            </span>
                          )}
                        </>
                      )}
                      {canComplete && (r.approvalStatus === 'Approved' || r.approvalStatus === 'Partially Approved') && (
                        <button
                          onClick={() => onUpdateStatus(r.id, 'Completed')}
                          className="rounded-lg bg-[#021d6b] hover:bg-[#052a8f] px-2.5 py-1 text-[10px] font-semibold text-white cursor-pointer"
                        >
                          Issue Stock &amp; Complete
                        </button>
                      )}
                      {r.approvalStatus === 'Pending' && (
                        <button
                          onClick={() => onUpdateStatus(r.id, 'Cancelled')}
                          className="rounded-lg border border-slate-200 dark:border-slate-700 px-2 py-1 text-[10px] font-semibold text-slate-600 dark:text-slate-300 cursor-pointer"
                        >
                          Cancel
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">Submit Item Request</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Request equipment or supplies for your unit</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department *</label>
          <select value={departmentId} onChange={(e) => setDepartmentId(Number(e.target.value))} className="wru-input">
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Requested Item *</label>
          <select value={itemId} onChange={(e) => setItemId(Number(e.target.value))} className="wru-input">
            {items.map((i) => <option key={i.id} value={i.id}>{i.itemName} (Avail: {i.quantity})</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity Needed *</label>
            <input type="number" min="1" value={qty} onChange={(e) => setQty(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Priority</label>
            <select value={priority} onChange={(e) => setPriority(e.target.value as RequestPriority)} className="wru-input">
              <option value="Low">Low</option>
              <option value="Normal">Normal</option>
              <option value="High">High</option>
              <option value="Urgent">Urgent</option>
            </select>
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Purpose *</label>
          <input value={purpose} onChange={(e) => setPurpose(e.target.value)} placeholder="Academic or office requirement" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Remarks</label>
          <input value={remarks} onChange={(e) => setRemarks(e.target.value)} placeholder="Optional urgency or room note" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <button type="submit" className="w-full rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
          Submit Request
        </button>
      </form>
    </div>
  );
};
