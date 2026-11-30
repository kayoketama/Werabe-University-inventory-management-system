import React, { useMemo, useState } from 'react';
import {
  CheckCircle2,
  ClipboardCheck,
  CreditCard,
  Download,
  Edit3,
  Eye,
  FileSpreadsheet,
  Printer,
  Receipt,
  ScanBarcode,
  ShoppingCart,
  X,
  XCircle,
} from 'lucide-react';
import {
  InventoryAuditRecord,
  InventoryItem,
  PaymentMethod,
  PurchaseRecord,
  PurchaseWorkflowStatus,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
} from '../types/inventory';
import { ItemVisual } from './AssetSymbols';
import { BarcodeScannerModal } from './BarcodeTools';

/* ============================================================================
 * 1. PROCUREMENT & PURCHASES VIEW (Full Workflow + Tax/Discount + Invoice Print)
 * ============================================================================ */
export const PurchasesView: React.FC<{
  purchases: PurchaseRecord[];
  items: InventoryItem[];
  suppliers: Supplier[];
  currentUserName: string;
  onRecordPurchase: (p: Omit<PurchaseRecord, 'id' | 'totalAmount'>) => string | null | Promise<string | null>;
  onUpdatePurchase?: (p: PurchaseRecord) => string | null;
  onTransitionPurchase?: (id: number, status: PurchaseWorkflowStatus) => string | null;
}> = ({
  purchases,
  items,
  suppliers,
  currentUserName,
  onRecordPurchase,
  onUpdatePurchase,
  onTransitionPurchase,
}) => {
  const [editingId, setEditingId] = useState<number | null>(null);
  const [supplierId, setSupplierId] = useState<number>(suppliers[0]?.id ?? 1);
  const [itemId, setItemId] = useState<number>(items[0]?.id ?? 1);
  const [purchaseDate, setPurchaseDate] = useState(new Date().toISOString().slice(0, 10));
  const [poNumber, setPoNumber] = useState(`PO-WRU-2026-${String(purchases.length + 1).padStart(3, '0')}`);
  const [invoiceNumber, setInvoiceNumber] = useState('');
  const [quantity, setQuantity] = useState('1');
  const [unitPrice, setUnitPrice] = useState(String(items[0]?.unitPrice ?? 0));
  const [tax, setTax] = useState('0');
  const [discount, setDiscount] = useState('0');
  const [workflowStatus, setWorkflowStatus] = useState<PurchaseWorkflowStatus>('Received');
  const [paymentStatus, setPaymentStatus] = useState<PurchaseRecord['paymentStatus']>('Pending');
  const [notes, setNotes] = useState('');
  const [err, setErr] = useState('');
  const [viewingPurchase, setViewingPurchase] = useState<PurchaseRecord | null>(null);

  const subtotal = Math.max(0, Number(quantity) || 0) * Math.max(0, Number(unitPrice) || 0);
  const taxVal = Math.max(0, Number(tax) || 0);
  const discountVal = Math.max(0, Number(discount) || 0);
  const computedTotal = Math.max(0, subtotal + taxVal - discountVal);

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const supName = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? '—';

  const resetForm = () => {
    setEditingId(null);
    setInvoiceNumber('');
    setTax('0');
    setDiscount('0');
    setWorkflowStatus('Received');
    setPaymentStatus('Pending');
    setNotes('');
    setErr('');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const qty = Number(quantity);
    const price = Number(unitPrice);
    if (!invoiceNumber.trim() || qty <= 0 || Number.isNaN(price) || price < 0) {
      setErr('Enter a valid invoice number, positive quantity, and non-negative unit price.');
      return;
    }

    if (editingId && onUpdatePurchase) {
      const existing = purchases.find((p) => p.id === editingId);
      if (existing) {
        const res = await onUpdatePurchase({
          ...existing,
          poNumber: poNumber.trim().toUpperCase(),
          supplierId,
          itemId,
          purchaseDate,
          invoiceNumber: invoiceNumber.trim().toUpperCase(),
          quantity: qty,
          unitPrice: price,
          subtotal,
          tax: taxVal,
          discount: discountVal,
          totalAmount: computedTotal,
          workflowStatus,
          paymentStatus,
          notes: notes.trim(),
        });
        if (res) {
          setErr(res);
          return;
        }
        resetForm();
        return;
      }
    }

    const res = await onRecordPurchase({
      poNumber: poNumber.trim().toUpperCase(),
      supplierId,
      itemId,
      purchaseDate,
      invoiceNumber: invoiceNumber.trim().toUpperCase(),
      quantity: qty,
      unitPrice: price,
      subtotal,
      tax: taxVal,
      discount: discountVal,
      workflowStatus,
      paymentStatus,
      receivedBy: currentUserName,
      notes: notes.trim(),
    });
    if (res) {
      setErr(res);
      return;
    }
    resetForm();
    setPoNumber(`PO-WRU-2026-${String(purchases.length + 2).padStart(3, '0')}`);
  };

  const loadForEdit = (p: PurchaseRecord) => {
    setEditingId(p.id);
    setSupplierId(p.supplierId);
    setItemId(p.itemId);
    setPurchaseDate(p.purchaseDate);
    setPoNumber(p.poNumber || `PO-WRU-${p.id}`);
    setInvoiceNumber(p.invoiceNumber);
    setQuantity(String(p.quantity));
    setUnitPrice(String(p.unitPrice));
    setTax(String(p.tax ?? 0));
    setDiscount(String(p.discount ?? 0));
    setWorkflowStatus(p.workflowStatus ?? 'Received');
    setPaymentStatus(p.paymentStatus);
    setNotes(p.notes);
    setErr('');
  };

  return (
    <div className="grid grid-cols-1 xl:grid-cols-3 gap-5 animate-page-in">
      <div className="xl:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <ShoppingCart className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Procurement &amp; Purchase Orders</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Full procurement workflow (Pending → Approved → Ordered → Received → Completed) with automatic invoice &amp; stock sync
              </p>
            </div>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">PO / Invoice #</th>
                <th className="py-3 px-3 font-semibold">Supplier &amp; Item</th>
                <th className="py-3 px-3 font-semibold text-right">Qty</th>
                <th className="py-3 px-3 font-semibold text-right">Total (ETB)</th>
                <th className="py-3 px-3 font-semibold">Workflow</th>
                <th className="py-3 px-3 font-semibold">Payment</th>
                <th className="py-3 px-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {purchases.map((p) => {
                const name = itemName(p.itemId);
                const wf = p.workflowStatus ?? 'Received';
                return (
                  <tr key={p.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    <td className="py-3 px-3 whitespace-nowrap">
                      <div className="font-mono font-semibold text-slate-900 dark:text-white">{p.invoiceNumber}</div>
                      <div className="font-mono text-[10px] text-slate-500">{p.poNumber || `PO-${p.id}`} · {p.purchaseDate}</div>
                    </td>
                    <td className="py-3 px-3">
                      <div className="flex items-center gap-2">
                        <ItemVisual itemName={name} size="sm" />
                        <div>
                          <div className="font-semibold text-slate-900 dark:text-white">{name}</div>
                          <div className="text-[11px] text-slate-500 dark:text-slate-400">{supName(p.supplierId)}</div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-3 text-right font-mono tabular-nums">{p.quantity}</td>
                    <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white">
                      {p.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 px-3 whitespace-nowrap">
                      <span
                        className={`inline-flex rounded-full px-2 py-0.5 text-[10px] font-bold ${
                          wf === 'Completed' || wf === 'Received'
                            ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
                            : wf === 'Cancelled'
                            ? 'bg-red-100 text-red-700 dark:bg-red-950/60 dark:text-red-300'
                            : 'bg-sky-100 text-sky-800 dark:bg-sky-950/60 dark:text-cyan-300'
                        }`}
                      >
                        {wf}
                      </span>
                    </td>
                    <td
                      className={`py-3 px-3 font-semibold whitespace-nowrap ${
                        p.paymentStatus === 'Paid'
                          ? 'text-emerald-600 dark:text-emerald-400'
                          : p.paymentStatus === 'Cancelled'
                          ? 'text-slate-400'
                          : 'text-amber-600 dark:text-amber-400'
                      }`}
                    >
                      {p.paymentStatus}
                    </td>
                    <td className="py-3 px-3 text-right whitespace-nowrap space-x-1">
                      <button
                        type="button"
                        onClick={() => setViewingPurchase(p)}
                        title="View / Print Purchase Invoice"
                        className="inline-flex rounded-lg p-1 text-sky-700 dark:text-cyan-400 hover:bg-sky-50 dark:hover:bg-slate-800 cursor-pointer"
                      >
                        <Eye className="h-3.5 w-3.5" />
                      </button>
                      {onUpdatePurchase && wf !== 'Cancelled' && (
                        <button
                          type="button"
                          onClick={() => loadForEdit(p)}
                          title="Edit Purchase"
                          className="inline-flex rounded-lg p-1 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                        </button>
                      )}
                      {onTransitionPurchase && (wf === 'Pending' || wf === 'Approved' || wf === 'Ordered') && (
                        <button
                          type="button"
                          onClick={() =>
                            onTransitionPurchase(
                              p.id,
                              wf === 'Pending' ? 'Approved' : wf === 'Approved' ? 'Ordered' : 'Received'
                            )
                          }
                          className="rounded-lg bg-emerald-600 hover:bg-emerald-500 px-2 py-1 text-[10px] font-semibold text-white cursor-pointer"
                        >
                          {wf === 'Pending' ? 'Approve' : wf === 'Approved' ? 'Order' : 'Receive'}
                        </button>
                      )}
                      {onTransitionPurchase && wf !== 'Cancelled' && wf !== 'Completed' && (
                        <button
                          type="button"
                          onClick={() => onTransitionPurchase(p.id, 'Cancelled')}
                          title="Cancel Purchase"
                          className="inline-flex rounded-lg p-1 text-red-600 hover:bg-red-50 dark:hover:bg-red-950/40 cursor-pointer"
                        >
                          <XCircle className="h-3.5 w-3.5" />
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

      {/* Create / Edit Purchase Form */}
      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
          <div>
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">
              {editingId ? 'Update Purchase Order' : 'Record New Purchase'}
            </h3>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">
              Total = (Qty × Price) + Tax − Discount
            </p>
          </div>
          {editingId && (
            <button type="button" onClick={resetForm} className="text-[11px] font-semibold text-sky-700 hover:underline cursor-pointer">
              New Entry
            </button>
          )}
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">PO Number</label>
            <input value={poNumber} onChange={(e) => setPoNumber(e.target.value)} className="wru-input font-mono" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Invoice Number *</label>
            <input value={invoiceNumber} onChange={(e) => setInvoiceNumber(e.target.value)} placeholder="INV-WRU-2026-014" className="wru-input font-mono" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Supplier *</label>
          <select value={supplierId} onChange={(e) => setSupplierId(Number(e.target.value))} className="wru-input">
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Inventory Item *</label>
          <select
            value={itemId}
            onChange={(e) => {
              const id = Number(e.target.value);
              setItemId(id);
              const found = items.find((i) => i.id === id);
              if (found) setUnitPrice(String(found.unitPrice));
            }}
            className="wru-input"
          >
            {items.map((i) => <option key={i.id} value={i.id}>{i.itemCode} — {i.itemName}</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Purchase Date</label>
            <input type="date" value={purchaseDate} onChange={(e) => setPurchaseDate(e.target.value)} className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Workflow Stage</label>
            <select value={workflowStatus} onChange={(e) => setWorkflowStatus(e.target.value as PurchaseWorkflowStatus)} className="wru-input">
              {['Pending', 'Approved', 'Ordered', 'Received', 'Partially Received', 'Completed'].map((st) => (
                <option key={st} value={st}>{st}</option>
              ))}
            </select>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity *</label>
            <input type="number" min="1" value={quantity} onChange={(e) => setQuantity(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Unit Price (ETB) *</label>
            <input type="number" min="0" step="0.01" value={unitPrice} onChange={(e) => setUnitPrice(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Tax / VAT (ETB)</label>
            <input type="number" min="0" step="0.01" value={tax} onChange={(e) => setTax(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Discount (ETB)</label>
            <input type="number" min="0" step="0.01" value={discount} onChange={(e) => setDiscount(e.target.value)} className="wru-input font-mono tabular-nums" />
          </div>
        </div>
        <div className="rounded-xl bg-sky-50 dark:bg-sky-950/40 border border-sky-200 dark:border-sky-800 px-3.5 py-2.5 space-y-1 text-[11px] font-mono tabular-nums">
          <div className="flex justify-between text-slate-600 dark:text-slate-300">
            <span>Subtotal</span>
            <span>ETB {subtotal.toLocaleString('en-US', { minimumFractionDigits: 2 })}</span>
          </div>
          <div className="flex justify-between font-bold text-sky-800 dark:text-cyan-300 text-xs">
            <span>Total Payable</span>
            <span>ETB {computedTotal.toLocaleString('en-US', { minimumFractionDigits: 2 })}</span>
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Initial Payment Status</label>
          <select value={paymentStatus} onChange={(e) => setPaymentStatus(e.target.value as PurchaseRecord['paymentStatus'])} className="wru-input">
            <option value="Paid">Paid (Full Settlement)</option>
            <option value="Pending">Pending / Unpaid</option>
            <option value="Partial">Partial</option>
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Notes</label>
          <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Procurement remarks" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <button type="submit" className="w-full rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
          {editingId ? 'Save Purchase Changes' : 'Submit Purchase Order'}
        </button>
      </form>

      {/* Printable Purchase Invoice Modal */}
      {viewingPurchase && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="w-full max-w-lg rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 p-6 shadow-2xl space-y-4 text-xs">
            <div className="flex items-start justify-between border-b border-slate-200 dark:border-slate-800 pb-3">
              <div>
                <p className="font-bold uppercase tracking-wider text-[#9e6612] dark:text-amber-400">
                  Werabe University · Purchase Invoice
                </p>
                <h3 className="text-lg font-bold text-slate-900 dark:text-white mt-0.5">
                  {viewingPurchase.invoiceNumber}
                </h3>
                <p className="font-mono text-[11px] text-slate-500">
                  {viewingPurchase.poNumber || `PO-${viewingPurchase.id}`} · {viewingPurchase.purchaseDate}
                </p>
              </div>
              <button onClick={() => setViewingPurchase(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <span className="text-slate-500">Supplier</span>
                <div className="font-semibold text-slate-900 dark:text-white">{supName(viewingPurchase.supplierId)}</div>
              </div>
              <div>
                <span className="text-slate-500">Item</span>
                <div className="font-semibold text-slate-900 dark:text-white">{itemName(viewingPurchase.itemId)}</div>
              </div>
              <div>
                <span className="text-slate-500">Quantity × Unit Price</span>
                <div className="font-mono font-semibold text-slate-900 dark:text-white">
                  {viewingPurchase.quantity} × ETB {viewingPurchase.unitPrice.toLocaleString()}
                </div>
              </div>
              <div>
                <span className="text-slate-500">Subtotal / Tax / Discount</span>
                <div className="font-mono text-slate-700 dark:text-slate-300">
                  {(viewingPurchase.subtotal ?? viewingPurchase.totalAmount).toLocaleString()} / +{(viewingPurchase.tax ?? 0).toLocaleString()} / -{(viewingPurchase.discount ?? 0).toLocaleString()}
                </div>
              </div>
              <div>
                <span className="text-slate-500">Grand Total</span>
                <div className="font-mono text-base font-bold text-[#021d6b] dark:text-cyan-300">
                  ETB {viewingPurchase.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div>
                <span className="text-slate-500">Workflow &amp; Payment</span>
                <div className="font-semibold text-slate-900 dark:text-white">
                  {viewingPurchase.workflowStatus ?? 'Received'} · {viewingPurchase.paymentStatus}
                </div>
              </div>
            </div>
            <div className="flex justify-end gap-2 pt-3 border-t border-slate-100 dark:border-slate-800">
              <button
                type="button"
                onClick={() => window.print()}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#021d6b] px-4 py-2 font-semibold text-white cursor-pointer"
              >
                <Printer className="h-3.5 w-3.5" /> Print Invoice
              </button>
              <button
                type="button"
                onClick={() => setViewingPurchase(null)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

/* ============================================================================
 * 2. SUPPLIER INVOICES VIEW
 * ============================================================================ */
export const InvoicesView: React.FC<{
  invoices: SupplierInvoice[];
  suppliers: Supplier[];
  canManage: boolean;
  onCreateInvoice: (inv: Omit<SupplierInvoice, 'id' | 'paidAmount' | 'remainingAmount' | 'paymentStatus'>) => string | null;
  onCancelInvoice: (id: number) => void;
  onJumpToPayment: (invoiceId: number) => void;
}> = ({ invoices, suppliers, canManage, onCreateInvoice, onCancelInvoice, onJumpToPayment }) => {
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [supplierFilter, setSupplierFilter] = useState<string>('ALL');
  const [invoiceNumber, setInvoiceNumber] = useState('');
  const [supplierId, setSupplierId] = useState<number>(suppliers[0]?.id ?? 1);
  const [invoiceDate, setInvoiceDate] = useState(new Date().toISOString().slice(0, 10));
  const [dueDate, setDueDate] = useState(new Date(Date.now() + 21 * 86400000).toISOString().slice(0, 10));
  const [subtotal, setSubtotal] = useState('0');
  const [tax, setTax] = useState('0');
  const [discount, setDiscount] = useState('0');
  const [notes, setNotes] = useState('');
  const [err, setErr] = useState('');

  const supName = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? '—';

  const filtered = useMemo(
    () =>
      invoices.filter((inv) => {
        if (statusFilter !== 'ALL' && inv.paymentStatus !== statusFilter) return false;
        if (supplierFilter !== 'ALL' && inv.supplierId !== Number(supplierFilter)) return false;
        return true;
      }),
    [invoices, statusFilter, supplierFilter]
  );

  const summary = useMemo(() => {
    const active = invoices.filter((i) => i.paymentStatus !== 'CANCELLED');
    const total = active.reduce((s, i) => s + i.totalAmount, 0);
    const paid = active.reduce((s, i) => s + i.paidAmount, 0);
    const remaining = active.reduce((s, i) => s + i.remainingAmount, 0);
    return { total, paid, remaining };
  }, [invoices]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    const sub = Number(subtotal);
    const tx = Number(tax);
    const disc = Number(discount);
    const totalAmount = Math.max(0, sub + tx - disc);
    if (!invoiceNumber.trim() || totalAmount <= 0) {
      setErr('Provide a valid invoice number and positive total amount.');
      return;
    }
    const res = onCreateInvoice({
      invoiceNumber: invoiceNumber.trim().toUpperCase(),
      supplierId,
      purchaseId: null,
      invoiceDate,
      dueDate,
      subtotal: sub,
      tax: tx,
      discount: disc,
      totalAmount,
      notes: notes.trim(),
    });
    if (res) {
      setErr(res);
      return;
    }
    setInvoiceNumber('');
    setSubtotal('0');
    setTax('0');
    setDiscount('0');
    setNotes('');
  };

  return (
    <div className="space-y-5 animate-page-in">
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <div className="text-xs text-slate-500">Total Invoiced Value</div>
          <div className="mt-1 font-display text-xl font-bold font-mono text-slate-900 dark:text-white">
            ETB {summary.total.toLocaleString('en-US', { minimumFractionDigits: 2 })}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <div className="text-xs text-slate-500">Total Paid to Suppliers</div>
          <div className="mt-1 font-display text-xl font-bold font-mono text-emerald-700 dark:text-emerald-400">
            ETB {summary.paid.toLocaleString('en-US', { minimumFractionDigits: 2 })}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <div className="text-xs text-slate-500">Outstanding Supplier Payables</div>
          <div className="mt-1 font-display text-xl font-bold font-mono text-red-600 dark:text-red-400">
            ETB {summary.remaining.toLocaleString('en-US', { minimumFractionDigits: 2 })}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 xl:grid-cols-3 gap-5">
        <div className={`${canManage ? 'xl:col-span-2' : 'xl:col-span-3'} surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4`}>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-amber-50 text-[#9e6612] dark:bg-amber-950/60 dark:text-amber-300">
                <Receipt className="h-4 w-4" />
              </div>
              <div>
                <h2 className="text-lg font-bold text-slate-900 dark:text-white">Supplier Invoices Ledger</h2>
                <p className="text-xs text-slate-500 dark:text-slate-400">Track supplier payables, partial settlements, and overdue balances</p>
              </div>
            </div>
            <div className="flex gap-2">
              <select value={supplierFilter} onChange={(e) => setSupplierFilter(e.target.value)} className="wru-input text-xs">
                <option value="ALL">All Suppliers</option>
                {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
              </select>
              <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="wru-input text-xs">
                <option value="ALL">All Statuses</option>
                <option value="UNPAID">UNPAID</option>
                <option value="PARTIALLY PAID">PARTIALLY PAID</option>
                <option value="PAID">PAID</option>
                <option value="OVERDUE">OVERDUE</option>
                <option value="CANCELLED">CANCELLED</option>
              </select>
            </div>
          </div>

          <div className="overflow-x-auto wru-scroll">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
                <tr>
                  <th className="py-3 px-3 font-semibold">Invoice #</th>
                  <th className="py-3 px-3 font-semibold">Supplier</th>
                  <th className="py-3 px-3 font-semibold">Dates</th>
                  <th className="py-3 px-3 font-semibold text-right">Total</th>
                  <th className="py-3 px-3 font-semibold text-right">Paid</th>
                  <th className="py-3 px-3 font-semibold text-right">Remaining</th>
                  <th className="py-3 px-3 font-semibold">Status</th>
                  <th className="py-3 px-3 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                {filtered.map((inv) => (
                  <tr key={inv.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45">
                    <td className="py-3 px-3 font-mono font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      {inv.invoiceNumber}
                      {inv.purchaseId && <div className="text-[10px] text-slate-400">PO Ref #{inv.purchaseId}</div>}
                    </td>
                    <td className="py-3 px-3 font-medium text-slate-800 dark:text-slate-200">{supName(inv.supplierId)}</td>
                    <td className="py-3 px-3 font-mono text-[11px] text-slate-500 whitespace-nowrap">
                      <div>Inv: {inv.invoiceDate}</div>
                      <div>Due: {inv.dueDate}</div>
                    </td>
                    <td className="py-3 px-3 text-right font-mono font-semibold text-slate-900 dark:text-white">
                      {inv.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 px-3 text-right font-mono text-emerald-700 dark:text-emerald-400">
                      {inv.paidAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 px-3 text-right font-mono font-bold text-red-600 dark:text-red-400">
                      {inv.remainingAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 px-3 whitespace-nowrap">
                      <span
                        className={`inline-flex rounded-full px-2 py-0.5 text-[10px] font-bold ${
                          inv.paymentStatus === 'PAID'
                            ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
                            : inv.paymentStatus === 'OVERDUE' || inv.paymentStatus === 'UNPAID'
                            ? 'bg-red-100 text-red-700 dark:bg-red-950/60 dark:text-red-300'
                            : inv.paymentStatus === 'CANCELLED'
                            ? 'bg-slate-100 text-slate-500 dark:bg-slate-800'
                            : 'bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300'
                        }`}
                      >
                        {inv.paymentStatus}
                      </span>
                    </td>
                    <td className="py-3 px-3 text-right whitespace-nowrap space-x-1">
                      {inv.remainingAmount > 0 && inv.paymentStatus !== 'CANCELLED' && (
                        <button
                          type="button"
                          onClick={() => onJumpToPayment(inv.id)}
                          className="rounded-lg bg-[#021d6b] hover:bg-[#052a8f] px-2.5 py-1 text-[10px] font-semibold text-white cursor-pointer"
                        >
                          Record Payment
                        </button>
                      )}
                      {canManage && inv.paidAmount === 0 && inv.paymentStatus !== 'CANCELLED' && (
                        <button
                          type="button"
                          onClick={() => onCancelInvoice(inv.id)}
                          className="rounded-lg border border-red-200 px-2 py-1 text-[10px] font-semibold text-red-600 hover:bg-red-50 cursor-pointer"
                        >
                          Cancel
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {canManage && (
          <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
            <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">Register Supplier Invoice</h3>
              <p className="text-[11px] text-slate-500">Log standalone vendor bill for internal settlement tracking</p>
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Invoice Number *</label>
              <input value={invoiceNumber} onChange={(e) => setInvoiceNumber(e.target.value)} placeholder="INV-WRU-2026-021" className="wru-input font-mono" />
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Supplier *</label>
              <select value={supplierId} onChange={(e) => setSupplierId(Number(e.target.value))} className="wru-input">
                {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-2.5">
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Invoice Date</label>
                <input type="date" value={invoiceDate} onChange={(e) => setInvoiceDate(e.target.value)} className="wru-input" />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Due Date</label>
                <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} className="wru-input" />
              </div>
            </div>
            <div className="grid grid-cols-3 gap-2">
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Subtotal</label>
                <input type="number" min="0" step="0.01" value={subtotal} onChange={(e) => setSubtotal(e.target.value)} className="wru-input font-mono" />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Tax</label>
                <input type="number" min="0" step="0.01" value={tax} onChange={(e) => setTax(e.target.value)} className="wru-input font-mono" />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Discount</label>
                <input type="number" min="0" step="0.01" value={discount} onChange={(e) => setDiscount(e.target.value)} className="wru-input font-mono" />
              </div>
            </div>
            <div>
              <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Notes</label>
              <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Finance verification note" className="wru-input" />
            </div>
            {err && <div className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-red-700">{err}</div>}
            <button type="submit" className="w-full rounded-xl bg-[#021d6b] hover:bg-[#052a8f] py-2.5 font-semibold text-white cursor-pointer">
              Create Supplier Invoice
            </button>
          </form>
        )}
      </div>
    </div>
  );
};

/* ============================================================================
 * 3. INTERNAL SUPPLIER PAYMENT TRACKING VIEW
 * ============================================================================ */
export const PaymentsView: React.FC<{
  payments: SupplierPayment[];
  invoices: SupplierInvoice[];
  suppliers: Supplier[];
  currentUserName: string;
  initialInvoiceId?: number | null;
  onRecordPayment: (p: Omit<SupplierPayment, 'id' | 'paymentNumber'>) => string | null;
}> = ({ payments, invoices, suppliers, currentUserName, initialInvoiceId, onRecordPayment }) => {
  const payableInvoices = invoices.filter((i) => i.remainingAmount > 0 && i.paymentStatus !== 'CANCELLED');
  const [invoiceId, setInvoiceId] = useState<number>(initialInvoiceId || payableInvoices[0]?.id || 0);
  const selectedInvoice = invoices.find((i) => i.id === invoiceId) ?? null;

  const [paymentDate, setPaymentDate] = useState(new Date().toISOString().slice(0, 10));
  const [amount, setAmount] = useState(selectedInvoice ? String(selectedInvoice.remainingAmount) : '0');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('Bank Transfer');
  const [referenceNumber, setReferenceNumber] = useState('');
  const [notes, setNotes] = useState('');
  const [err, setErr] = useState('');

  React.useEffect(() => {
    if (initialInvoiceId) {
      setInvoiceId(initialInvoiceId);
      const found = invoices.find((i) => i.id === initialInvoiceId);
      if (found) setAmount(String(found.remainingAmount));
    }
  }, [initialInvoiceId, invoices]);

  const supName = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? '—';
  const invNumber = (id: number) => invoices.find((i) => i.id === id)?.invoiceNumber ?? `INV-#${id}`;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!selectedInvoice) {
      setErr('Select an unpaid or partially paid invoice.');
      return;
    }
    const amt = Number(amount);
    if (Number.isNaN(amt) || amt <= 0) {
      setErr('Payment amount must be greater than zero.');
      return;
    }
    if (amt > selectedInvoice.remainingAmount) {
      setErr(`Payment exceeds remaining balance (ETB ${selectedInvoice.remainingAmount.toLocaleString()}).`);
      return;
    }
    if (!referenceNumber.trim()) {
      setErr('Please enter bank / receipt reference number.');
      return;
    }
    const res = onRecordPayment({
      invoiceId: selectedInvoice.id,
      supplierId: selectedInvoice.supplierId,
      paymentDate,
      amount: amt,
      paymentMethod,
      referenceNumber: referenceNumber.trim().toUpperCase(),
      recordedBy: currentUserName,
      notes: notes.trim(),
    });
    if (res) {
      setErr(res);
      return;
    }
    setReferenceNumber('');
    setNotes('');
  };

  return (
    <div className="grid grid-cols-1 xl:grid-cols-3 gap-5 animate-page-in">
      <div className="xl:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-400">
            <CreditCard className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">Internal University Payment Ledger</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Audit-logged internal supplier disbursement tracking (no external payment gateway required)
            </p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Payment ID</th>
                <th className="py-3 px-3 font-semibold">Invoice #</th>
                <th className="py-3 px-3 font-semibold">Supplier</th>
                <th className="py-3 px-3 font-semibold">Date</th>
                <th className="py-3 px-3 font-semibold">Method &amp; Ref</th>
                <th className="py-3 px-3 font-semibold text-right">Amount (ETB)</th>
                <th className="py-3 px-3 font-semibold">Recorded By</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {payments.map((p) => (
                <tr key={p.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45">
                  <td className="py-3 px-3 font-mono font-semibold text-sky-800 dark:text-cyan-300 whitespace-nowrap">{p.paymentNumber}</td>
                  <td className="py-3 px-3 font-mono text-slate-900 dark:text-white whitespace-nowrap">{invNumber(p.invoiceId)}</td>
                  <td className="py-3 px-3 text-slate-800 dark:text-slate-200">{supName(p.supplierId)}</td>
                  <td className="py-3 px-3 font-mono text-slate-500 whitespace-nowrap">{p.paymentDate}</td>
                  <td className="py-3 px-3">
                    <div className="font-semibold text-slate-800 dark:text-slate-200">{p.paymentMethod}</div>
                    <div className="font-mono text-[10px] text-slate-500">{p.referenceNumber}</div>
                  </td>
                  <td className="py-3 px-3 text-right font-mono font-bold text-emerald-700 dark:text-emerald-400">
                    {p.amount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                  </td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{p.recordedBy}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">Record Supplier Payment</h3>
          <p className="text-[11px] text-slate-500">Automatically updates invoice remaining balance &amp; status</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Payable Invoice *</label>
          <select
            value={invoiceId}
            onChange={(e) => {
              const id = Number(e.target.value);
              setInvoiceId(id);
              const inv = invoices.find((i) => i.id === id);
              if (inv) setAmount(String(inv.remainingAmount));
            }}
            className="wru-input"
          >
            {payableInvoices.length === 0 && <option value={0}>All supplier invoices are settled</option>}
            {payableInvoices.map((i) => (
              <option key={i.id} value={i.id}>
                {i.invoiceNumber} — {supName(i.supplierId)} (Rem: ETB {i.remainingAmount.toLocaleString()})
              </option>
            ))}
          </select>
        </div>
        {selectedInvoice && (
          <div className="rounded-xl bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-800 px-3 py-2 text-[11px] font-mono">
            Remaining Due: <strong className="text-red-700 dark:text-red-300">ETB {selectedInvoice.remainingAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}</strong>
          </div>
        )}
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Payment Date *</label>
            <input type="date" value={paymentDate} onChange={(e) => setPaymentDate(e.target.value)} className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Amount (ETB) *</label>
            <input type="number" min="0.01" step="0.01" value={amount} onChange={(e) => setAmount(e.target.value)} className="wru-input font-mono" />
          </div>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Method *</label>
            <select value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value as PaymentMethod)} className="wru-input">
              <option value="Bank Transfer">Bank Transfer</option>
              <option value="Bank Deposit">Bank Deposit</option>
              <option value="Cash">Cash</option>
              <option value="Other">Other</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Reference # *</label>
            <input value={referenceNumber} onChange={(e) => setReferenceNumber(e.target.value)} placeholder="CBE-FT-..." className="wru-input font-mono" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Notes</label>
          <input value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Treasury voucher / remark" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-red-700">{err}</div>}
        <button
          type="submit"
          disabled={!selectedInvoice}
          className="w-full rounded-xl bg-emerald-600 hover:bg-emerald-500 disabled:opacity-40 py-2.5 font-semibold text-white cursor-pointer"
        >
          Confirm Payment Record
        </button>
      </form>
    </div>
  );
};

/* ============================================================================
 * 4. PHYSICAL INVENTORY AUDIT VIEW (Barcode Scanning & Discrepancy Reconciliation)
 * ============================================================================ */
export const InventoryAuditView: React.FC<{
  audits: InventoryAuditRecord[];
  items: InventoryItem[];
  currentUserName: string;
  onRecordAudit: (entry: Omit<InventoryAuditRecord, 'id' | 'auditCode' | 'missingQuantity' | 'extraQuantity' | 'status'>, reconcileStock: boolean) => string | null;
}> = ({ audits, items, currentUserName, onRecordAudit }) => {
  const [itemId, setItemId] = useState<number>(items[0]?.id ?? 1);
  const selectedItem = items.find((i) => i.id === itemId);
  const [scannedQty, setScannedQty] = useState<string>(String(items[0]?.quantity ?? 0));
  const [auditDate, setAuditDate] = useState(new Date().toISOString().slice(0, 10));
  const [notes, setNotes] = useState('');
  const [reconcileStock, setReconcileStock] = useState(false);
  const [scannerOpen, setScannerOpen] = useState(false);
  const [err, setErr] = useState('');

  const expected = selectedItem?.quantity ?? 0;
  const scanned = Math.max(0, Number(scannedQty) || 0);
  const missing = Math.max(0, expected - scanned);
  const extra = Math.max(0, scanned - expected);

  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!selectedItem) return;
    if (Number.isNaN(Number(scannedQty)) || Number(scannedQty) < 0) {
      setErr('Scanned quantity cannot be negative.');
      return;
    }
    const res = onRecordAudit(
      {
        itemId: selectedItem.id,
        itemCode: selectedItem.itemCode,
        expectedQuantity: expected,
        scannedQuantity: scanned,
        auditDate,
        auditedBy: currentUserName,
        notes: notes.trim(),
      },
      reconcileStock
    );
    if (res) {
      setErr(res);
      return;
    }
    setNotes('');
  };

  const exportAuditCsv = () => {
    const headers = ['Audit Code', 'Item Code', 'Item Name', 'Expected Qty', 'Scanned Qty', 'Missing', 'Extra', 'Date', 'Audited By', 'Status', 'Notes'];
    const rows = audits.map((a) => [
      a.auditCode,
      a.itemCode,
      itemName(a.itemId),
      String(a.expectedQuantity),
      String(a.scannedQuantity),
      String(a.missingQuantity),
      String(a.extraQuantity),
      a.auditDate,
      a.auditedBy,
      a.status,
      a.notes,
    ]);
    const csv = [headers, ...rows].map((r) => r.map((c) => `"${c.replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'werabe_inventory_audit_report.csv';
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="grid grid-cols-1 xl:grid-cols-3 gap-5 animate-page-in">
      <div className="xl:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <ClipboardCheck className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Physical Inventory Audit</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Barcode-assisted physical verification comparing Expected vs Scanned stock counts
              </p>
            </div>
          </div>
          <div className="flex gap-2 no-print">
            <button
              type="button"
              onClick={exportAuditCsv}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3 py-2 text-xs font-semibold text-slate-700 dark:text-slate-200 cursor-pointer"
            >
              <Download className="h-3.5 w-3.5" /> Export Audit CSV
            </button>
            <button
              type="button"
              onClick={() => window.print()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#021d6b] px-3 py-2 text-xs font-semibold text-white cursor-pointer"
            >
              <Printer className="h-3.5 w-3.5" /> Print Audit
            </button>
          </div>
        </div>

        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Audit #</th>
                <th className="py-3 px-3 font-semibold">Item</th>
                <th className="py-3 px-3 font-semibold text-right">Expected</th>
                <th className="py-3 px-3 font-semibold text-right">Scanned</th>
                <th className="py-3 px-3 font-semibold text-right">Missing / Extra</th>
                <th className="py-3 px-3 font-semibold">Date &amp; Auditor</th>
                <th className="py-3 px-3 font-semibold">Status</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {audits.map((a) => (
                <tr key={a.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45">
                  <td className="py-3 px-3 font-mono font-semibold text-sky-800 dark:text-cyan-300 whitespace-nowrap">{a.auditCode}</td>
                  <td className="py-3 px-3">
                    <div className="font-semibold text-slate-900 dark:text-white">{itemName(a.itemId)}</div>
                    <div className="font-mono text-[10px] text-slate-500">{a.itemCode}</div>
                  </td>
                  <td className="py-3 px-3 text-right font-mono">{a.expectedQuantity}</td>
                  <td className="py-3 px-3 text-right font-mono font-bold text-slate-900 dark:text-white">{a.scannedQuantity}</td>
                  <td className="py-3 px-3 text-right font-mono whitespace-nowrap">
                    <span className={a.missingQuantity > 0 ? 'text-red-600 font-bold' : 'text-slate-400'}>-{a.missingQuantity}</span>
                    {' / '}
                    <span className={a.extraQuantity > 0 ? 'text-emerald-600 font-bold' : 'text-slate-400'}>+{a.extraQuantity}</span>
                  </td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-300">
                    <div className="font-mono text-[11px]">{a.auditDate}</div>
                    <div className="text-[11px]">{a.auditedBy}</div>
                  </td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    <span
                      className={`inline-flex items-center gap-1 font-semibold ${
                        a.status === 'Matched' || a.status === 'Reconciled'
                          ? 'text-emerald-600 dark:text-emerald-400'
                          : 'text-amber-600 dark:text-amber-400'
                      }`}
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> {a.status}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 pb-3">
          <div>
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">Conduct Physical Audit</h3>
            <p className="text-[11px] text-slate-500">Scan asset barcode and record physical count</p>
          </div>
          <button
            type="button"
            onClick={() => setScannerOpen(true)}
            className="inline-flex items-center gap-1 rounded-xl bg-sky-50 dark:bg-sky-950/50 border border-sky-200 dark:border-sky-800 px-2.5 py-1.5 text-[11px] font-semibold text-sky-800 dark:text-cyan-300 cursor-pointer"
          >
            <ScanBarcode className="h-3.5 w-3.5" /> Scan
          </button>
        </div>

        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Audited Item *</label>
          <select
            value={itemId}
            onChange={(e) => {
              const id = Number(e.target.value);
              setItemId(id);
              const found = items.find((i) => i.id === id);
              if (found) setScannedQty(String(found.quantity));
            }}
            className="wru-input"
          >
            {items.map((i) => (
              <option key={i.id} value={i.id}>
                {i.itemCode} — {i.itemName} (System: {i.quantity})
              </option>
            ))}
          </select>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Expected Qty</label>
            <input disabled value={expected} className="wru-input font-mono opacity-75" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Scanned / Physical Qty *</label>
            <input type="number" min="0" value={scannedQty} onChange={(e) => setScannedQty(e.target.value)} className="wru-input font-mono" />
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/50 p-3 flex items-center justify-between font-mono text-[11px]">
          <span>Missing: <strong className="text-red-600">{missing}</strong></span>
          <span>Extra: <strong className="text-emerald-600">{extra}</strong></span>
          <span>Status: <strong>{missing === 0 && extra === 0 ? 'Matched' : 'Variance'}</strong></span>
        </div>

        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Audit Date</label>
          <input type="date" value={auditDate} onChange={(e) => setAuditDate(e.target.value)} className="wru-input" />
        </div>

        <label className="flex items-center gap-2 text-xs text-slate-700 dark:text-slate-300 cursor-pointer">
          <input
            type="checkbox"
            checked={reconcileStock}
            onChange={(e) => setReconcileStock(e.target.checked)}
            className="rounded border-slate-300"
          />
          Adjust system stock balance to match scanned physical count
        </label>

        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Audit Remarks</label>
          <textarea rows={2} value={notes} onChange={(e) => setNotes(e.target.value)} placeholder="Shelf verification & discrepancy explanation" className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-red-700">{err}</div>}
        <button type="submit" className="w-full rounded-xl bg-[#021d6b] hover:bg-[#052a8f] py-2.5 font-semibold text-white cursor-pointer">
          Record Physical Audit
        </button>
      </form>

      <BarcodeScannerModal
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        items={items}
        title="Scan Item Barcode for Audit"
        onDetected={(detected) => {
          setItemId(detected.id);
          setScannedQty(String(detected.quantity));
        }}
      />
      <span className="hidden"><FileSpreadsheet /></span>
    </div>
  );
};
