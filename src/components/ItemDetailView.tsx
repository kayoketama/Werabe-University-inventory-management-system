import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowDownToLine,
  ArrowLeft,
  ArrowUpFromLine,
  Edit3,
  History,
  MapPin,
  Package,
  Send,
  ShieldAlert,
  Truck,
  XCircle,
} from 'lucide-react';
import {
  Category,
  DamagedAsset,
  Department,
  InventoryItem,
  IssuedAsset,
  LostAsset,
  NavSection,
  StockTransaction,
  Supplier,
} from '../types/inventory';
import { getTransactionSymbol, ItemVisual, SymbolTile } from './AssetSymbols';
import { PrintableAssetLabel } from './BarcodeTools';

interface ItemDetailViewProps {
  item: InventoryItem;
  categories: Category[];
  departments: Department[];
  suppliers: Supplier[];
  transactions: StockTransaction[];
  issued: IssuedAsset[];
  damaged: DamagedAsset[];
  lostAssets: LostAsset[];
  canEdit: boolean;
  onBack: () => void;
  onEditItem: (item: InventoryItem) => void;
  onNavigateWithItem: (section: NavSection, itemId: number) => void;
}

export const ItemDetailView: React.FC<ItemDetailViewProps> = ({
  item,
  categories,
  departments,
  suppliers,
  transactions,
  issued,
  damaged,
  lostAssets,
  canEdit,
  onBack,
  onEditItem,
  onNavigateWithItem,
}) => {
  const [historyFilter, setHistoryFilter] = useState<string>('ALL');

  const categoryName = categories.find((c) => c.id === item.categoryId)?.name ?? 'Uncategorized';
  const departmentName = departments.find((d) => d.id === item.departmentId)?.name ?? 'Central Store';
  const supplier = suppliers.find((s) => s.id === item.supplierId);

  const issuedQty = useMemo(
    () =>
      issued
        .filter((a) => a.itemId === item.id && (a.status === 'Active' || a.status === 'Overdue'))
        .reduce((sum, a) => sum + a.quantity, 0),
    [issued, item.id]
  );

  const damagedQty = useMemo(
    () =>
      damaged
        .filter((d) => d.itemId === item.id && d.status !== 'Resolved')
        .reduce((sum, d) => sum + d.quantity, 0),
    [damaged, item.id]
  );

  const lostQty = useMemo(
    () =>
      lostAssets
        .filter((l) => l.itemId === item.id && l.investigationStatus !== 'Recovered')
        .reduce((sum, l) => sum + l.quantity, 0),
    [lostAssets, item.id]
  );

  const itemTransactions = useMemo(
    () =>
      transactions
        .filter((t) => t.itemId === item.id && (historyFilter === 'ALL' || t.type === historyFilter))
        .sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id),
    [transactions, item.id, historyFilter]
  );

  const totalValue = item.quantity * item.unitPrice;
  const isLow = item.quantity > 0 && item.quantity <= item.minStockLevel;
  const isOut = item.quantity === 0;

  return (
    <div className="space-y-6 animate-page-in">
      {/* Top Action Bar */}
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div className="flex items-start gap-4">
          <button
            type="button"
            onClick={onBack}
            className="mt-1 inline-flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer shrink-0"
            title="Back to Inventory"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
          <ItemVisual itemName={item.itemName} categoryName={categoryName} size="xl" />
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <span className="font-mono text-xs font-bold text-sky-800 dark:text-cyan-300">
                {item.itemCode}
              </span>
              <span
                className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                  isOut
                    ? 'bg-red-100 text-red-700 dark:bg-red-950/60 dark:text-red-300'
                    : isLow
                    ? 'bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300'
                    : 'bg-emerald-100 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
                }`}
              >
                {isOut ? (
                  <>
                    <XCircle className="h-3 w-3" /> OUT OF STOCK
                  </>
                ) : isLow ? (
                  <>
                    <AlertTriangle className="h-3 w-3" /> LOW STOCK
                  </>
                ) : (
                  item.status
                )}
              </span>
            </div>
            <h1 className="mt-1 font-display text-2xl font-bold text-slate-900 dark:text-white">
              {item.itemName}
            </h1>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
              {categoryName} · {departmentName} · <MapPin className="inline h-3 w-3" /> {item.location}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 no-print">
          {canEdit && (
            <>
              <button
                type="button"
                onClick={() => onEditItem(item)}
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
              >
                <Edit3 className="h-3.5 w-3.5" /> Edit Item
              </button>
              <button
                type="button"
                onClick={() => onNavigateWithItem('stock-in', item.id)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
              >
                <ArrowDownToLine className="h-3.5 w-3.5" /> Stock In
              </button>
              <button
                type="button"
                onClick={() => onNavigateWithItem('stock-out', item.id)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-amber-600 hover:bg-amber-500 px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
              >
                <ArrowUpFromLine className="h-3.5 w-3.5" /> Stock Out
              </button>
              <button
                type="button"
                onClick={() => onNavigateWithItem('issued-items', item.id)}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#021d6b] hover:bg-[#052a8f] px-3.5 py-2 text-xs font-semibold text-white cursor-pointer"
              >
                <Send className="h-3.5 w-3.5" /> Issue Asset
              </button>
            </>
          )}
        </div>
      </div>

      {/* Quantity & Valuation Summary Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4">
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Available Qty</div>
          <div className="mt-1 text-xl font-bold font-mono text-emerald-700 dark:text-emerald-400">
            {item.quantity} <span className="text-xs font-normal text-slate-400">{item.unit}</span>
          </div>
          <div className="mt-1 text-[11px] font-mono text-slate-400">
            Min {item.minStockLevel} / Max {item.maxStockLevel}
          </div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Issued Qty</div>
          <div className="mt-1 text-xl font-bold font-mono text-sky-700 dark:text-cyan-300">{issuedQty}</div>
          <div className="mt-1 text-[11px] text-slate-400">Active assignments</div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Damaged Qty</div>
          <div className="mt-1 text-xl font-bold font-mono text-amber-600 dark:text-amber-400">{damagedQty}</div>
          <div className="mt-1 text-[11px] text-slate-400">Unresolved incidents</div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Lost Qty</div>
          <div className="mt-1 text-xl font-bold font-mono text-red-600 dark:text-red-400">{lostQty}</div>
          <div className="mt-1 text-[11px] text-slate-400">Unrecovered assets</div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Unit Price</div>
          <div className="mt-1 text-lg font-bold font-mono text-slate-900 dark:text-white">
            ETB {item.unitPrice.toLocaleString('en-US', { minimumFractionDigits: 2 })}
          </div>
          <div className="mt-1 text-[11px] text-slate-400">Condition: {item.condition}</div>
        </div>
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4">
          <div className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Total Value</div>
          <div className="mt-1 text-lg font-bold font-mono text-[#9e6612] dark:text-amber-300">
            ETB {totalValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
          </div>
          <div className="mt-1 text-[11px] font-mono text-slate-400">Updated {item.lastUpdated}</div>
        </div>
      </div>

      {/* Specification + Barcode & Label */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-4">
          <h2 className="font-display text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
            <Package className="h-4 w-4 text-sky-700 dark:text-cyan-400" /> Asset Specifications &amp; Metadata
          </h2>
          <p className="text-xs leading-relaxed text-slate-600 dark:text-slate-300">
            {item.description || 'No technical specification recorded.'}
          </p>
          <div className="grid grid-cols-2 gap-3 border-t border-slate-100 dark:border-slate-800 pt-4 text-xs">
            <div>
              <span className="text-slate-500 dark:text-slate-400">Supplier</span>
              <div className="mt-0.5 font-semibold text-slate-900 dark:text-white flex items-center gap-1.5">
                <Truck className="h-3.5 w-3.5 text-slate-400" />
                {supplier ? supplier.companyName : 'Direct / Unassigned'}
              </div>
            </div>
            <div>
              <span className="text-slate-500 dark:text-slate-400">Department Owner</span>
              <div className="mt-0.5 font-semibold text-slate-900 dark:text-white">{departmentName}</div>
            </div>
            <div>
              <span className="text-slate-500 dark:text-slate-400">Created Date</span>
              <div className="mt-0.5 font-mono text-slate-800 dark:text-slate-200">{item.dateAdded}</div>
            </div>
            <div>
              <span className="text-slate-500 dark:text-slate-400">Last Updated</span>
              <div className="mt-0.5 font-mono text-slate-800 dark:text-slate-200">{item.lastUpdated}</div>
            </div>
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-3">
          <h2 className="font-display text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
            <ShieldAlert className="h-4 w-4 text-[#9e6612] dark:text-amber-400" /> Barcode &amp; Printable Property Label
          </h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            Scan this code during Stock In, Stock Out, Asset Assignment, Return, and Physical Inventory Audits.
          </p>
          <PrintableAssetLabel item={item} departmentName={departmentName} />
        </div>
      </div>

      {/* Stock History Timeline */}
      <div className="rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <History className="h-4 w-4 text-sky-700 dark:text-cyan-400" /> Stock &amp; Asset Movement History
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Complete ledger derived from live transactions for {item.itemCode}
            </p>
          </div>
          <select
            value={historyFilter}
            onChange={(e) => setHistoryFilter(e.target.value)}
            className="wru-input w-44"
          >
            <option value="ALL">All Movement Types</option>
            <option value="STOCK_IN">Stock In</option>
            <option value="STOCK_OUT">Stock Out</option>
            <option value="ISSUE">Issue Asset</option>
            <option value="RETURN">Return Asset</option>
            <option value="DAMAGE">Damage Report</option>
            <option value="LOST">Lost Asset</option>
            <option value="AUDIT_ADJUST">Audit Adjustment</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 pr-4 font-semibold">Date</th>
                <th className="py-3 pr-4 font-semibold">Movement</th>
                <th className="py-3 pr-4 font-semibold">Reference</th>
                <th className="py-3 pr-4 font-semibold text-right">Quantity</th>
                <th className="py-3 pr-4 font-semibold">Performed By</th>
                <th className="py-3 font-semibold">Notes</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {itemTransactions.length === 0 ? (
                <tr>
                  <td colSpan={6} className="py-8 text-center text-slate-500">
                    No stock history records match this filter.
                  </td>
                </tr>
              ) : (
                itemTransactions.map((tx) => (
                  <tr key={tx.id} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                    <td className="py-3 pr-4 font-mono text-slate-600 dark:text-slate-300 whitespace-nowrap">{tx.date}</td>
                    <td className="py-3 pr-4 whitespace-nowrap">
                      <div className="inline-flex items-center gap-2 font-mono font-semibold text-slate-800 dark:text-slate-200">
                        <SymbolTile spec={getTransactionSymbol(tx.type)} size="sm" />
                        <span>{tx.type}</span>
                      </div>
                    </td>
                    <td className="py-3 pr-4 font-mono text-sky-700 dark:text-cyan-300">{tx.referenceNumber}</td>
                    <td className="py-3 pr-4 text-right font-mono font-bold text-slate-900 dark:text-white">{tx.quantity}</td>
                    <td className="py-3 pr-4 text-slate-700 dark:text-slate-300">{tx.performedBy}</td>
                    <td className="py-3 text-slate-600 dark:text-slate-400">{tx.notes || tx.purpose || '—'}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
