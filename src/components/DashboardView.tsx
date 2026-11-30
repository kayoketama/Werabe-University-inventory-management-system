import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowDownLeft,
  ArrowUpRight,
  BarChart3,
  Building2,
  CheckCircle2,
  ChevronRight,
  CreditCard,
  Eye,
  Package,
  Plus,
  Receipt,
  Send,
  ShieldAlert,
  ShoppingCart,
  Truck,
  Wallet,
  X,
  XCircle,
} from 'lucide-react';
import type { DashboardResponse } from '../types/api';
import {
  Category,
  DamagedAsset,
  Department,
  InventoryItem,
  InventoryRequest,
  IssuedAsset,
  LostAsset,
  NavSection,
  PurchaseRecord,
  StockTransaction,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
} from '../types/inventory';
import {
  ActivityAreaChart,
  AssetHealthComparisonChart,
  CategoryDonutChart,
  CategoryValueBarChart,
  DepartmentBarChart,
  StockFlowLineChart,
} from './Charts';
import { getTransactionSymbol, ItemVisual, SymbolTile } from './AssetSymbols';

interface DashboardViewProps {
  items: InventoryItem[];
  categories: Category[];
  departments: Department[];
  suppliers: Supplier[];
  transactions: StockTransaction[];
  purchases: PurchaseRecord[];
  invoices?: SupplierInvoice[];
  payments?: SupplierPayment[];
  issued: IssuedAsset[];
  damaged: DamagedAsset[];
  lostAssets?: LostAsset[];
  requests?: InventoryRequest[];
  /** Real metrics from GET /api/dashboard; overrides local derivations when present. */
  dashboard?: DashboardResponse | null;
  selectedDepartmentId?: number | null;
  onSelectDepartment?: (deptId: number | null) => void;
  onNavigate: (section: NavSection) => void;
  onViewItemDetail?: (item: InventoryItem) => void;
}

function formatTwoDigits(n: number): string {
  return n < 10 ? `0${n}` : n.toLocaleString();
}

export const DashboardView: React.FC<DashboardViewProps> = ({
  items,
  categories,
  departments,
  suppliers,
  transactions,
  purchases,
  invoices = [],
  payments = [],
  issued,
  damaged,
  lostAssets = [],
  requests = [],
  dashboard = null,
  selectedDepartmentId = null,
  onSelectDepartment,
  onNavigate,
  onViewItemDetail,
}) => {
  const [inspectItem, setInspectItem] = useState<InventoryItem | null>(null);
  const [inspectPurchase, setInspectPurchase] = useState<PurchaseRecord | null>(null);

  const scopedItems = useMemo(
    () =>
      selectedDepartmentId
        ? items.filter((i) => i.departmentId === selectedDepartmentId)
        : items,
    [items, selectedDepartmentId]
  );

  const scopedIssued = useMemo(
    () =>
      selectedDepartmentId
        ? issued.filter((i) => i.departmentId === selectedDepartmentId)
        : issued,
    [issued, selectedDepartmentId]
  );

  // 14 Real Operational Metrics
  const totalUniqueItems = scopedItems.length;
  const totalUnits = scopedItems.reduce((acc, i) => acc + i.quantity, 0);
  const availableItems = scopedItems.filter((i) => i.quantity > i.minStockLevel).length;
  const outOfStockCount = scopedItems.filter((i) => i.quantity === 0).length;
  const lowStockOnlyCount = scopedItems.filter((i) => i.quantity > 0 && i.quantity <= i.minStockLevel).length;
  const lowStockList = scopedItems.filter((i) => i.quantity <= i.minStockLevel);
  const activeIssuedList = scopedIssued.filter((i) => i.status === 'Active' || i.status === 'Overdue');
  const activeIssuedUnits = activeIssuedList.reduce((acc, i) => acc + i.quantity, 0);
  const damagedUnits = damaged.filter((d) => d.status !== 'Resolved').reduce((acc, d) => acc + d.quantity, 0);
  const lostUnits = lostAssets.filter((l) => l.investigationStatus !== 'Recovered').reduce((acc, l) => acc + l.quantity, 0);
  const activeSuppliersCount = suppliers.filter((s) => s.status === 'Active').length;
  const totalValue = scopedItems.reduce((acc, i) => acc + i.quantity * i.unitPrice, 0);
  const pendingRequestsCount = requests.filter(
    (r) => r.approvalStatus === 'Pending' || r.approvalStatus === 'Manager Approved'
  ).length;
  const pendingPurchasesCount = purchases.filter(
    (p) => (p.workflowStatus ?? 'Received') === 'Pending' || (p.workflowStatus ?? 'Received') === 'Approved' || (p.workflowStatus ?? 'Received') === 'Ordered'
  ).length;
  const unpaidInvoicesCount = invoices.filter(
    (inv) => inv.remainingAmount > 0 && inv.paymentStatus !== 'CANCELLED'
  ).length;

  // Financial Summary (ETB)
  const totalPurchaseValue = purchases
    .filter((p) => p.workflowStatus !== 'Cancelled')
    .reduce((sum, p) => sum + p.totalAmount, 0);
  const totalPaidToSuppliers =
    invoices.length > 0
      ? invoices.filter((i) => i.paymentStatus !== 'CANCELLED').reduce((s, i) => s + i.paidAmount, 0)
      : payments.reduce((s, p) => s + p.amount, 0);
  const totalOutstandingPayments = invoices
    .filter((i) => i.paymentStatus !== 'CANCELLED')
    .reduce((s, i) => s + i.remainingAmount, 0);
  const totalDamagedValue = damaged.reduce((sum, d) => sum + d.estimatedLoss, 0);
  const totalLostValue = lostAssets
    .filter((l) => l.investigationStatus !== 'Recovered')
    .reduce((sum, l) => sum + l.estimatedValue, 0);

  const activeDept = departments.find((d) => d.id === selectedDepartmentId) ?? null;

  // Prefer the server-computed metric from /api/dashboard when it is available.
  const apiValue = (local: number, value: number | undefined): number =>
    value === undefined ? local : value;
  const apiInventoryValue = dashboard ? Number(dashboard.totalInventoryValue) : undefined;

  const deptData = departments.map((d) => ({
    label: d.name,
    value: items
      .filter((i) => i.departmentId === d.id)
      .reduce((acc, i) => acc + i.quantity, 0),
  }));

  const catData = categories
    .map((c) => ({
      label: c.name,
      value: scopedItems
        .filter((i) => i.categoryId === c.id)
        .reduce((acc, i) => acc + i.quantity, 0),
    }))
    .filter((c) => c.value > 0);

  const catValueData = categories
    .map((c) => ({
      label: c.name,
      value: scopedItems
        .filter((i) => i.categoryId === c.id)
        .reduce((acc, i) => acc + i.quantity * i.unitPrice, 0),
    }))
    .filter((c) => c.value > 0)
    .sort((a, b) => b.value - a.value);

  const monthlyMap = new Map<string, { stockIn: number; stockOut: number }>();
  ['2026-08', '2026-09', '2026-10', '2026-11'].forEach((m) =>
    monthlyMap.set(m, { stockIn: 0, stockOut: 0 })
  );
  transactions.forEach((tx) => {
    const key = tx.date.slice(0, 7);
    const cur = monthlyMap.get(key) ?? { stockIn: 0, stockOut: 0 };
    if (tx.type === 'STOCK_IN' || tx.type === 'RETURN') {
      cur.stockIn += tx.quantity;
    } else {
      cur.stockOut += tx.quantity;
    }
    monthlyMap.set(key, cur);
  });
  const monthlyData = Array.from(monthlyMap.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([month, v]) => ({ month, ...v }));

  const itemNameById = (id: number) => items.find((i) => i.id === id)?.itemName ?? `Item #${id}`;
  const itemCategoryById = (id: number) => {
    const found = items.find((i) => i.id === id);
    return categories.find((c) => c.id === found?.categoryId)?.name ?? '';
  };
  const supplierNameById = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? 'Supplier';
  const deptNameById = (id: number) => departments.find((d) => d.id === id)?.name ?? 'Department';

  const statusBreakdown = [
    { label: 'Available', count: availableItems, color: 'bg-emerald-600', textColor: 'text-emerald-700 dark:text-emerald-400' },
    { label: 'Low Stock', count: lowStockOnlyCount, color: 'bg-amber-500', textColor: 'text-amber-700 dark:text-amber-400' },
    { label: 'Out of Stock', count: outOfStockCount, color: 'bg-red-600', textColor: 'text-red-700 dark:text-red-400' },
    {
      label: 'Issued / Damaged',
      count: scopedItems.filter((i) => i.status === 'Issued' || i.status === 'Damaged').length,
      color: 'bg-[#021d6b] dark:bg-sky-500',
      textColor: 'text-[#021d6b] dark:text-cyan-400',
    },
  ];

  // Top 3 signature warm-sandstone Hero Cards
  const heroCards: { value: string; label: string; target: NavSection }[] = [
    { value: formatTwoDigits(purchases.length), label: 'Purchase Orders (LPOs)', target: 'purchases' },
    {
      value: formatTwoDigits(apiValue(totalUniqueItems, dashboard?.totalItems)),
      label: activeDept ? `${activeDept.code} Unique Items` : 'Total Unique Items',
      target: 'inventory',
    },
    { value: formatTwoDigits(apiValue(activeIssuedList.length, dashboard?.issuedItems)), label: 'Active Issued Assets', target: 'issued-items' },
  ];

  // All 14 Real Operational Metrics Grid
  const operationalMetrics: {
    label: string;
    value: string;
    icon: React.ComponentType<{ className?: string }>;
    tone: string;
    target: NavSection;
  }[] = [
    { label: 'Total Unique Items', value: apiValue(totalUniqueItems, dashboard?.totalItems).toLocaleString(), icon: Package, tone: 'text-[#021d6b] dark:text-cyan-300', target: 'inventory' },
    { label: 'Total Inventory Units', value: totalUnits.toLocaleString(), icon: ArrowDownLeft, tone: 'text-slate-900 dark:text-white', target: 'inventory' },
    { label: 'Available Items', value: apiValue(availableItems, dashboard?.availableItems).toLocaleString(), icon: CheckCircle2, tone: 'text-emerald-700 dark:text-emerald-400', target: 'inventory' },
    { label: 'Issued Units', value: apiValue(activeIssuedUnits, dashboard?.issuedItems).toLocaleString(), icon: Send, tone: 'text-sky-700 dark:text-cyan-300', target: 'issued-items' },
    { label: 'Low Stock Items', value: apiValue(lowStockOnlyCount, dashboard?.lowStockItems).toLocaleString(), icon: AlertTriangle, tone: 'text-amber-700 dark:text-amber-400', target: 'inventory' },
    { label: 'Out of Stock Items', value: outOfStockCount.toLocaleString(), icon: XCircle, tone: 'text-red-600 dark:text-red-400', target: 'inventory' },
    { label: 'Damaged Units', value: apiValue(damagedUnits, dashboard?.damagedItems).toLocaleString(), icon: ShieldAlert, tone: 'text-amber-700 dark:text-amber-400', target: 'damaged-items' },
    { label: 'Lost Assets', value: lostUnits.toLocaleString(), icon: AlertTriangle, tone: 'text-rose-600 dark:text-rose-400', target: 'lost-assets' },
    { label: 'Total Departments', value: apiValue(departments.length, dashboard?.totalDepartments).toLocaleString(), icon: Building2, tone: 'text-[#021d6b] dark:text-cyan-300', target: 'department-inventory' },
    { label: 'Active Suppliers', value: apiValue(activeSuppliersCount, dashboard?.totalSuppliers).toLocaleString(), icon: Truck, tone: 'text-teal-700 dark:text-teal-300', target: 'suppliers' },
    { label: 'Pending Requests', value: pendingRequestsCount.toLocaleString(), icon: Building2, tone: 'text-sky-700 dark:text-cyan-300', target: 'requests' },
    { label: 'Pending Purchases', value: pendingPurchasesCount.toLocaleString(), icon: ShoppingCart, tone: 'text-[#9e6612] dark:text-amber-300', target: 'purchases' },
    { label: 'Unpaid Invoices', value: unpaidInvoicesCount.toLocaleString(), icon: Receipt, tone: 'text-red-600 dark:text-red-400', target: 'invoices' },
    {
      label: 'Inventory Value (ETB)',
      value: apiValue(totalValue, apiInventoryValue).toLocaleString('en-US', { minimumFractionDigits: 0, maximumFractionDigits: 0 }),
      icon: Wallet,
      tone: 'text-[#9e6612] dark:text-amber-300',
      target: 'reports',
    },
  ];

  const subNavLinks: { label: string; section: NavSection }[] = [
    { label: 'Stores & Inventory', section: 'inventory' },
    { label: 'Department Inventory', section: 'department-inventory' },
    { label: 'Physical Audit', section: 'inventory-audit' },
    { label: 'Procurement & LPOs', section: 'purchases' },
    { label: 'Supplier Invoices', section: 'invoices' },
    { label: 'Supplier Payments', section: 'payments' },
    { label: 'Issued & Returned', section: 'issued-items' },
    { label: 'Lost & Damaged', section: 'lost-assets' },
    { label: 'Department Requests', section: 'requests' },
    { label: '20 Institutional Reports', section: 'reports' },
  ];

  return (
    <div className="space-y-7 animate-page-in">
      {/* Main ERP Workspace Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-[248px_1fr] gap-6 items-start">
        <aside className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 space-y-6">
          <div>
            <div className="font-display text-[11px] font-bold uppercase tracking-wider text-[#9e6612] dark:text-amber-400 pb-2.5">
              Inventory &amp; Procurement
            </div>
            <nav className="divide-y divide-[#c9a87c]/45 dark:divide-slate-800">
              {subNavLinks.map((link) => (
                <button
                  key={link.section}
                  onClick={() => onNavigate(link.section)}
                  className="w-full text-left py-2.5 text-[13px] font-semibold text-[#021d6b] dark:text-slate-200 hover:text-[#9e6612] dark:hover:text-amber-300 transition-colors flex items-center justify-between gap-2 cursor-pointer"
                >
                  <span className="truncate">{link.label}</span>
                  <ChevronRight className="h-3.5 w-3.5 text-[#9e6612]/70 dark:text-slate-500 shrink-0" />
                </button>
              ))}
            </nav>
          </div>

          {onSelectDepartment && (
            <div className="pt-1 border-t border-slate-100 dark:border-slate-800">
              <div className="text-[11px] font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400 pb-2">
                Department Scope
              </div>
              <div className="space-y-1">
                <button
                  onClick={() => onSelectDepartment(null)}
                  className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs transition-colors cursor-pointer ${
                    selectedDepartmentId === null
                      ? 'bg-[#021d6b] text-white font-semibold'
                      : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                  }`}
                >
                  All Departments
                </button>
                {departments.map((d) => (
                  <button
                    key={d.id}
                    onClick={() => onSelectDepartment(d.id)}
                    className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs transition-colors truncate cursor-pointer ${
                      selectedDepartmentId === d.id
                        ? 'bg-[#021d6b] text-white font-semibold'
                        : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800'
                    }`}
                  >
                    {d.name}
                  </button>
                ))}
              </div>
            </div>
          )}

          <div className="pt-2 border-t border-slate-100 dark:border-slate-800 space-y-2">
            <button
              onClick={() => onNavigate('inventory')}
              className="w-full inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#021d6b] hover:bg-[#062a91] px-3 py-2 text-xs font-semibold text-white shadow-xs transition-colors cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" /> Add Item
            </button>
            <button
              onClick={() => onNavigate('stock-in')}
              className="w-full inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#9e6612] hover:bg-[#b57617] px-3 py-2 text-xs font-semibold text-white shadow-xs transition-colors cursor-pointer"
            >
              <ArrowDownLeft className="h-3.5 w-3.5" /> Stock In
            </button>
          </div>
        </aside>

        <div className="space-y-6 min-w-0">
          {/* Top 3 Warm-Sandstone Hero Stat Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
            {heroCards.map((card) => (
              <div
                key={card.label}
                onClick={() => onNavigate(card.target)}
                className="group rounded-2xl bg-[#e3dad0] dark:bg-slate-800/90 border border-[#d6c9ba] dark:border-slate-700/80 px-6 py-5 shadow-sm flex items-center justify-between gap-4 hover:shadow-md transition-all cursor-pointer"
              >
                <div className="min-w-0">
                  <div className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-slate-900 dark:text-white tabular-nums">
                    {card.value}
                  </div>
                  <div className="mt-2 text-[13px] font-semibold text-[#9e6612] dark:text-amber-400 truncate">
                    {card.label}
                  </div>
                </div>
                <button
                  type="button"
                  aria-label={`Open ${card.label}`}
                  onClick={(e) => {
                    e.stopPropagation();
                    onNavigate(card.target);
                  }}
                  className="h-20 w-10 rounded-full bg-[#021d6b] group-hover:bg-[#05298f] text-white flex items-center justify-center shrink-0 shadow-sm transition-transform duration-150 group-hover:scale-105 cursor-pointer"
                >
                  <ChevronRight className="h-5 w-5" />
                </button>
              </div>
            ))}
          </div>

          {/* Complete 14 Operational KPIs Grid */}
          <div className="grid grid-cols-2 sm:grid-cols-4 xl:grid-cols-7 gap-3.5">
            {operationalMetrics.map((m) => {
              const Icon = m.icon;
              return (
                <button
                  key={m.label}
                  type="button"
                  onClick={() => onNavigate(m.target)}
                  className="text-left rounded-xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 px-3.5 py-3 shadow-xs hover:border-sky-300 dark:hover:border-sky-700 transition cursor-pointer"
                >
                  <div className="flex items-center justify-between gap-1.5 text-[11px] font-medium text-slate-500 dark:text-slate-400">
                    <span className="truncate">{m.label}</span>
                    <Icon className={`h-3.5 w-3.5 shrink-0 ${m.tone}`} />
                  </div>
                  <div className={`mt-1.5 font-display text-base font-bold tabular-nums truncate ${m.tone}`}>
                    {m.value}
                  </div>
                </button>
              );
            })}
          </div>

          {/* Financial Summary Strip (§22) */}
          <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 shadow-sm">
            <div className="flex items-center justify-between mb-3.5">
              <h2 className="font-display text-sm font-bold uppercase tracking-wider text-[#021d6b] dark:text-cyan-300 flex items-center gap-2">
                <CreditCard className="h-4 w-4 text-[#9e6612]" />
                University Financial &amp; Procurement Summary (ETB)
              </h2>
              <button
                type="button"
                onClick={() => onNavigate('invoices')}
                className="text-xs font-semibold text-[#9e6612] dark:text-amber-400 hover:underline cursor-pointer"
              >
                Open Invoices &amp; Payments →
              </button>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3 text-xs">
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Inventory Value</div>
                <div className="mt-1 font-mono font-bold text-slate-900 dark:text-white">
                  ETB {totalValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Purchase Value</div>
                <div className="mt-1 font-mono font-bold text-[#021d6b] dark:text-cyan-300">
                  ETB {totalPurchaseValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Paid to Suppliers</div>
                <div className="mt-1 font-mono font-bold text-emerald-700 dark:text-emerald-400">
                  ETB {totalPaidToSuppliers.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Outstanding Payables</div>
                <div className="mt-1 font-mono font-bold text-red-600 dark:text-red-400">
                  ETB {totalOutstandingPayments.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Damaged Loss Value</div>
                <div className="mt-1 font-mono font-bold text-amber-700 dark:text-amber-400">
                  ETB {totalDamagedValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 dark:bg-slate-950/60 p-3">
                <div className="text-slate-500">Lost Asset Value</div>
                <div className="mt-1 font-mono font-bold text-rose-600 dark:text-rose-400">
                  ETB {totalLostValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>
          </div>

          {/* Table Card 1: Local Purchase Orders */}
          <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 sm:p-7">
            <div className="flex items-start justify-between gap-4 mb-5">
              <div>
                <h2 className="font-display text-xl font-bold text-slate-900 dark:text-white">
                  Local Purchase Orders
                </h2>
                <p className="mt-0.5 text-[11px] font-bold uppercase tracking-wider text-[#9e6612] dark:text-amber-400">
                  ALL LPOs · {purchases.length} RECORDS
                </p>
              </div>
              <button
                onClick={() => onNavigate('purchases')}
                className="text-xs font-bold uppercase tracking-wide text-[#9e6612] dark:text-amber-400 hover:underline whitespace-nowrap shrink-0 cursor-pointer"
              >
                VIEW ALL
              </button>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-[13px]">
                <thead>
                  <tr className="text-xs text-[#021d6b] dark:text-cyan-300 border-b border-[#c9a87c]/60 dark:border-slate-800">
                    <th className="py-3 pr-5 font-bold">Invoice No.</th>
                    <th className="py-3 pr-5 font-bold">Supplier &amp; Item</th>
                    <th className="py-3 pr-5 font-bold">Date</th>
                    <th className="py-3 pr-5 font-bold">Amount</th>
                    <th className="py-3 pr-5 font-bold">Workflow / Payment</th>
                    <th className="py-3 font-bold text-center">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#c9a87c]/45 dark:divide-slate-800">
                  {purchases.slice(0, 5).map((p) => (
                    <tr key={p.id} className="hover:bg-[#f7f4ef] dark:hover:bg-slate-800/40 transition-colors">
                      <td className="py-3.5 pr-5 font-mono text-xs font-semibold text-slate-800 dark:text-slate-200 whitespace-nowrap">
                        #{p.invoiceNumber}
                      </td>
                      <td className="py-3 pr-4 text-slate-800 dark:text-slate-100">
                        <div className="font-semibold">{supplierNameById(p.supplierId)}</div>
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">
                          {itemNameById(p.itemId)} ({p.quantity} units)
                        </div>
                      </td>
                      <td className="py-3 pr-4 font-mono text-slate-600 dark:text-slate-300 whitespace-nowrap">
                        {p.purchaseDate}
                      </td>
                      <td className="py-3 pr-4 font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                        ETB {p.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                      </td>
                      <td className="py-3 pr-4 font-semibold whitespace-nowrap">
                        <span className="text-xs text-slate-600 dark:text-slate-300 mr-2">
                          {p.workflowStatus || 'Received'} ·
                        </span>
                        <span
                          className={
                            p.paymentStatus === 'Paid'
                              ? 'text-emerald-700 dark:text-emerald-400'
                              : p.paymentStatus === 'Partial'
                              ? 'text-[#9e6612] dark:text-amber-400'
                              : 'text-red-600 dark:text-red-400'
                          }
                        >
                          {p.paymentStatus}
                        </span>
                      </td>
                      <td className="py-3 text-center">
                        <button
                          type="button"
                          onClick={() => setInspectPurchase(p)}
                          title="Inspect Purchase Order"
                          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[#9e6612] dark:text-amber-400 hover:bg-[#e3dad0]/70 dark:hover:bg-slate-800 transition-colors cursor-pointer"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Table Card 2: Stock Management */}
          <div className="rounded-2xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 shadow-sm p-6 sm:p-7">
            <div className="flex items-start justify-between gap-4 mb-5">
              <div>
                <h2 className="font-display text-xl font-bold text-slate-900 dark:text-white">
                  Stock Management
                </h2>
                <p className="mt-0.5 text-[11px] font-bold uppercase tracking-wider text-[#9e6612] dark:text-amber-400">
                  CURRENT STOCK LIST · {totalUnits.toLocaleString()} TOTAL UNITS
                </p>
              </div>
              <button
                onClick={() => onNavigate('inventory')}
                className="text-xs font-bold uppercase tracking-wide text-[#9e6612] dark:text-amber-400 hover:underline whitespace-nowrap shrink-0 cursor-pointer"
              >
                VIEW ALL
              </button>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-[13px]">
                <thead>
                  <tr className="text-xs text-[#021d6b] dark:text-cyan-300 border-b border-[#c9a87c]/60 dark:border-slate-800">
                    <th className="py-3 pr-5 font-bold">Item Code</th>
                    <th className="py-3 pr-5 font-bold">Item Name</th>
                    <th className="py-3 pr-5 font-bold">Updated</th>
                    <th className="py-3 pr-5 font-bold">Total Value</th>
                    <th className="py-3 pr-5 font-bold">Status</th>
                    <th className="py-3 font-bold text-center">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#c9a87c]/45 dark:divide-slate-800">
                  {scopedItems.slice(0, 6).map((item) => (
                    <tr key={item.id} className="hover:bg-[#f7f4ef] dark:hover:bg-slate-800/40 transition-colors">
                      <td className="py-3.5 pr-5 font-mono text-xs font-semibold text-slate-800 dark:text-slate-200 whitespace-nowrap">
                        #{item.itemCode}
                      </td>
                      <td className="py-3 pr-4 text-slate-900 dark:text-white">
                        <div className="flex items-center gap-3">
                          <ItemVisual itemName={item.itemName} categoryName={itemCategoryById(item.id)} size="md" />
                          <div>
                            <div className="font-semibold">{item.itemName}</div>
                            <div className="text-[11px] text-slate-500 dark:text-slate-400">
                              {deptNameById(item.departmentId)} · Qty {item.quantity} {item.unit}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 pr-4 font-mono text-slate-600 dark:text-slate-300 whitespace-nowrap">
                        {item.lastUpdated}
                      </td>
                      <td className="py-3 pr-4 font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                        ETB {(item.quantity * item.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                      </td>
                      <td className="py-3 pr-4 font-semibold whitespace-nowrap">
                        <span
                          className={
                            item.quantity === 0
                              ? 'text-red-600 dark:text-red-400'
                              : item.quantity <= item.minStockLevel
                              ? 'text-[#9e6612] dark:text-amber-400'
                              : 'text-emerald-700 dark:text-emerald-400'
                          }
                        >
                          {item.quantity === 0 ? 'OUT OF STOCK' : item.quantity <= item.minStockLevel ? 'LOW STOCK' : item.status}
                        </span>
                      </td>
                      <td className="py-3 text-center">
                        <button
                          type="button"
                          onClick={() => (onViewItemDetail ? onViewItemDetail(item) : setInspectItem(item))}
                          title="Inspect Inventory Item Detail"
                          className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-[#9e6612] dark:text-amber-400 hover:bg-[#e3dad0]/70 dark:hover:bg-slate-800 transition-colors cursor-pointer"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>

      {/* Campus Stock Health Overview */}
      <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 mb-5">
          <div>
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Campus Stock Health Overview
            </h2>
            <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
              Proportional availability across {totalUniqueItems} catalog records ({activeIssuedUnits} active issued units)
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2.5">
            <button
              onClick={() => onNavigate('issued-items')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2 text-xs font-semibold text-[#021d6b] dark:text-cyan-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              <Send className="h-3.5 w-3.5" /> Issue Asset
            </button>
            <button
              onClick={() => onNavigate('reports')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2 text-xs font-semibold text-[#9e6612] dark:text-amber-400 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              <BarChart3 className="h-3.5 w-3.5" /> Reports
            </button>
          </div>
        </div>
        <div className="h-3 w-full overflow-hidden rounded-lg bg-slate-100 dark:bg-slate-800 flex">
          {statusBreakdown.map((seg) => {
            const pct = totalUniqueItems > 0 ? (seg.count / totalUniqueItems) * 100 : 0;
            if (pct <= 0) return null;
            return (
              <div
                key={seg.label}
                style={{ width: `${pct}%` }}
                className={`${seg.color} transition-all duration-300`}
                title={`${seg.label}: ${seg.count} items`}
              />
            );
          })}
        </div>
        <div className="mt-4 grid grid-cols-2 sm:grid-cols-4 gap-4 text-xs">
          {statusBreakdown.map((seg) => (
            <div key={seg.label} className="flex items-center justify-between border-t border-slate-100 dark:border-slate-800 pt-2.5">
              <span className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
                <span className={`h-2.5 w-2.5 rounded-xs ${seg.color}`} />
                {seg.label}
              </span>
              <span className={`font-mono tabular-nums font-bold ${seg.textColor}`}>
                {seg.count}
              </span>
            </div>
          ))}
        </div>
      </div>

      {/* All 6 Real-Data Analytics Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Inventory by Department
            </h2>
            <span className="text-xs font-mono text-slate-400">{departments.length} depts</span>
          </div>
          <DepartmentBarChart data={deptData} />
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Inventory by Category
            </h2>
            <span className="text-xs font-mono text-slate-400">{catData.length} active</span>
          </div>
          <CategoryDonutChart data={catData} />
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Stock In vs Stock Out
            </h2>
            <span className="text-xs font-mono text-slate-400">Monthly flow</span>
          </div>
          <StockFlowLineChart data={monthlyData} />
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Monthly Inventory Movement
            </h2>
            <span className="text-xs font-mono text-slate-400">Total volume</span>
          </div>
          <ActivityAreaChart data={monthlyData} />
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Inventory Value by Category (ETB)
            </h2>
            <span className="text-xs font-mono text-slate-400">Real valuation</span>
          </div>
          <CategoryValueBarChart data={catValueData} />
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-5">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Damaged &amp; Lost vs Available Items
            </h2>
            <span className="text-xs font-mono text-slate-400">Condition split</span>
          </div>
          <AssetHealthComparisonChart
            available={totalUnits}
            issued={activeIssuedUnits}
            damaged={damagedUnits}
            lost={lostUnits}
          />
        </div>
      </div>

      {/* Low Stock Alerts (§2) + Recent Transactions */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <AlertTriangle className="h-4 w-4 text-amber-600 dark:text-amber-400" />
              LOW STOCK ALERTS
            </h2>
            <button
              onClick={() => onNavigate('inventory')}
              className="rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold text-[#021d6b] dark:text-cyan-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              View Inventory
            </button>
          </div>
          {lowStockList.length === 0 ? (
            <div className="py-8 text-center text-xs text-slate-500 flex flex-col items-center gap-2">
              <CheckCircle2 className="h-5 w-5 text-emerald-600" />
              <span>All university inventory levels are above minimum thresholds.</span>
            </div>
          ) : (
            <div className="space-y-2.5">
              {lowStockList.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-100 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-950/50 px-3.5 py-2.5 text-xs"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <ItemVisual itemName={item.itemName} categoryName={itemCategoryById(item.id)} size="sm" />
                    <div className="min-w-0">
                      <div className="font-semibold text-slate-900 dark:text-white truncate">{item.itemName}</div>
                      <div className="font-mono text-[11px] text-slate-500">
                        {item.itemCode} · <strong className={item.quantity === 0 ? 'text-red-600' : 'text-amber-700 dark:text-amber-400'}>{item.quantity} remaining</strong> (Min {item.minStockLevel})
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <span
                      className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-bold ${
                        item.quantity === 0
                          ? 'bg-red-100 text-red-700 dark:bg-red-950/60 dark:text-red-300'
                          : 'bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300'
                      }`}
                    >
                      {item.quantity === 0 ? 'OUT OF STOCK' : 'LOW STOCK'}
                    </span>
                    <button
                      type="button"
                      onClick={() => (onViewItemDetail ? onViewItemDetail(item) : setInspectItem(item))}
                      className="rounded-lg bg-[#021d6b] hover:bg-[#052a8f] px-2.5 py-1 text-[11px] font-semibold text-white cursor-pointer"
                    >
                      View Item
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-slate-200/80 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <ArrowUpRight className="h-4 w-4 text-[#021d6b] dark:text-cyan-400" />
              Recent Stock Transactions
            </h2>
            <button
              onClick={() => onNavigate('stock-in')}
              className="text-xs font-semibold text-[#9e6612] dark:text-amber-400 hover:underline cursor-pointer"
            >
              View Ledger
            </button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-[#c9a87c]/50 dark:border-slate-800 text-[#021d6b] dark:text-cyan-300">
                <tr>
                  <th className="py-2.5 pr-3 font-bold">Type</th>
                  <th className="py-2.5 pr-3 font-bold">Item</th>
                  <th className="py-2.5 pr-3 font-bold text-right">Qty</th>
                  <th className="py-2.5 font-bold text-right">Reference</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#c9a87c]/35 dark:divide-slate-800/70">
                {transactions.slice(0, 6).map((tx) => (
                  <tr key={tx.id} className="hover:bg-[#f7f4ef] dark:hover:bg-slate-800/40 transition-colors">
                    <td className="py-2.5 pr-3 font-mono font-semibold text-slate-700 dark:text-slate-300">
                      <div className="flex items-center gap-2">
                        <SymbolTile spec={getTransactionSymbol(tx.type)} size="sm" />
                        <span>{tx.type}</span>
                      </div>
                    </td>
                    <td className="py-2.5 pr-3 text-slate-900 dark:text-slate-100">
                      {itemNameById(tx.itemId)}
                    </td>
                    <td className="py-2.5 pr-3 text-right font-mono tabular-nums text-slate-700 dark:text-slate-300">
                      {tx.quantity}
                    </td>
                    <td className="py-2.5 text-right font-mono text-slate-500 dark:text-slate-400">
                      {tx.referenceNumber}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Quick Inspect Modals */}
      {inspectItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 dark:border-slate-800 pb-4">
              <div className="flex items-center gap-3.5">
                <ItemVisual itemName={inspectItem.itemName} categoryName={itemCategoryById(inspectItem.id)} size="xl" />
                <div>
                  <div className="text-xs font-mono text-[#9e6612] dark:text-amber-400 font-semibold">
                    #{inspectItem.itemCode}
                  </div>
                  <h3 className="text-base font-bold text-slate-900 dark:text-white">{inspectItem.itemName}</h3>
                </div>
              </div>
              <button onClick={() => setInspectItem(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <div>
                <span className="text-slate-500">Department</span>
                <div className="font-semibold text-slate-900 dark:text-white mt-0.5">{deptNameById(inspectItem.departmentId)}</div>
              </div>
              <div>
                <span className="text-slate-500">Quantity On Hand</span>
                <div className="font-mono font-bold text-slate-900 dark:text-white mt-0.5">
                  {inspectItem.quantity} {inspectItem.unit} (Min {inspectItem.minStockLevel})
                </div>
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2 text-xs">
              <button onClick={() => setInspectItem(null)} className="rounded-xl border border-slate-200 px-4 py-2 font-semibold text-slate-700 cursor-pointer">Close</button>
              <button
                onClick={() => {
                  const target = inspectItem;
                  setInspectItem(null);
                  if (onViewItemDetail) onViewItemDetail(target);
                  else onNavigate('inventory');
                }}
                className="rounded-xl bg-[#021d6b] hover:bg-[#05298f] px-4 py-2 font-semibold text-white cursor-pointer"
              >
                View Item Detail
              </button>
            </div>
          </div>
        </div>
      )}

      {inspectPurchase && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 dark:border-slate-800 pb-4">
              <div>
                <div className="text-xs font-mono text-[#9e6612] dark:text-amber-400 font-semibold">
                  #{inspectPurchase.invoiceNumber}
                </div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  {supplierNameById(inspectPurchase.supplierId)}
                </h3>
              </div>
              <button onClick={() => setInspectPurchase(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <div>
                <span className="text-slate-500">Item Procured</span>
                <div className="font-semibold text-slate-900 dark:text-white mt-0.5">{itemNameById(inspectPurchase.itemId)}</div>
              </div>
              <div>
                <span className="text-slate-500">Total Amount</span>
                <div className="font-mono font-bold text-[#9e6612] mt-0.5">
                  ETB {inspectPurchase.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2 text-xs">
              <button onClick={() => setInspectPurchase(null)} className="rounded-xl border border-slate-200 px-4 py-2 font-semibold text-slate-700 cursor-pointer">Close</button>
              <button
                onClick={() => {
                  setInspectPurchase(null);
                  onNavigate('purchases');
                }}
                className="rounded-xl bg-[#021d6b] hover:bg-[#05298f] px-4 py-2 font-semibold text-white cursor-pointer"
              >
                Open Purchases
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
