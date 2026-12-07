import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowDownLeft,
  ArrowUpRight,
  BarChart3,
  Building2,
  CheckCircle2,
  CreditCard,
  Eye,
  Package,
  Plus,
  Receipt,
  Search,
  Send,
  ShieldAlert,
  ShoppingCart,
  TrendingUp,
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
  SparklineAreaChart,
  StockFlowLineChart,
  VerticalGradientBarChart,
} from './Charts';
import { getDepartmentSymbol, getTransactionSymbol, ItemVisual, SymbolTile } from './AssetSymbols';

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
  const [stockSearch, setStockSearch] = useState('');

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

  // Prefer server-computed metric from /api/dashboard when available
  const apiValue = (local: number, value: number | undefined): number =>
    value === undefined ? local : value;
  const apiInventoryValue = dashboard ? Number(dashboard.totalInventoryValue) : undefined;

  const deptData = useMemo(
    () =>
      departments.map((d) => ({
        id: d.id,
        code: d.code,
        label: d.name,
        value: items
          .filter((i) => i.departmentId === d.id)
          .reduce((acc, i) => acc + i.quantity, 0),
      })),
    [departments, items]
  );

  const catData = useMemo(
    () =>
      categories
        .map((c) => ({
          label: c.name,
          value: scopedItems
            .filter((i) => i.categoryId === c.id)
            .reduce((acc, i) => acc + i.quantity, 0),
        }))
        .filter((c) => c.value > 0)
        .sort((a, b) => b.value - a.value),
    [categories, scopedItems]
  );

  const catValueData = useMemo(
    () =>
      categories
        .map((c) => ({
          label: c.name,
          value: scopedItems
            .filter((i) => i.categoryId === c.id)
            .reduce((acc, i) => acc + i.quantity * i.unitPrice, 0),
        }))
        .filter((c) => c.value > 0)
        .sort((a, b) => b.value - a.value),
    [categories, scopedItems]
  );

  const monthlyData = useMemo(() => {
    const monthlyMap = new Map<string, { stockIn: number; stockOut: number }>();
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
    if (monthlyMap.size === 0) {
      return [
        { month: '2026-08', stockIn: 0, stockOut: 0 },
        { month: '2026-09', stockIn: 0, stockOut: 0 },
        { month: '2026-10', stockIn: 0, stockOut: 0 },
        { month: '2026-11', stockIn: 0, stockOut: 0 },
      ];
    }
    return Array.from(monthlyMap.entries())
      .sort(([a], [b]) => a.localeCompare(b))
      .slice(-7)
      .map(([month, v]) => ({ month, ...v }));
  }, [transactions]);

  // Real data series for Overview sparkline KPI cards
  const uniqueItemsResolved = apiValue(totalUniqueItems, dashboard?.totalItems);
  const availableResolved = apiValue(availableItems, dashboard?.availableItems);
  const lowResolved = apiValue(lowStockOnlyCount, dashboard?.lowStockItems);
  const issuedResolved = apiValue(activeIssuedUnits, dashboard?.issuedItems);
  const alertTotal = lowResolved + outOfStockCount;

  const healthySharePct =
    uniqueItemsResolved > 0 ? Math.round((availableResolved / uniqueItemsResolved) * 100) : 0;
  const alertSharePct =
    uniqueItemsResolved > 0 ? Math.round((alertTotal / uniqueItemsResolved) * 100) : 0;
  const issuedSharePct =
    totalUnits + issuedResolved > 0
      ? Math.round((issuedResolved / (totalUnits + issuedResolved)) * 100)
      : 0;

  const stockInSeries = monthlyData.map((m) => m.stockIn);
  const stockOutSeries = monthlyData.map((m) => m.stockOut);
  const unitSeries = scopedItems.slice(0, 8).map((i) => i.quantity);
  const issuedSeries = monthlyData.map((m) => Math.max(1, m.stockOut));

  const verticalBarData = monthlyData.map((m) => ({
    label: m.month.slice(5) ? `${m.month.slice(2, 4)}/${m.month.slice(5)}` : m.month,
    value: m.stockIn + m.stockOut,
  }));

  const itemNameById = (id: number) => items.find((i) => i.id === id)?.itemName ?? `Item #${id}`;
  const itemCategoryById = (id: number) => {
    const found = items.find((i) => i.id === id);
    return categories.find((c) => c.id === found?.categoryId)?.name ?? '';
  };
  const supplierNameById = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? 'Supplier';
  const deptNameById = (id: number) => departments.find((d) => d.id === id)?.name ?? 'Department';

  const filteredStockRows = useMemo(() => {
    const q = stockSearch.trim().toLowerCase();
    const list = q
      ? scopedItems.filter(
          (i) =>
            i.itemCode.toLowerCase().includes(q) ||
            i.itemName.toLowerCase().includes(q) ||
            deptNameById(i.departmentId).toLowerCase().includes(q)
        )
      : scopedItems;
    return list.slice(0, 7);
  }, [scopedItems, stockSearch, departments]);

  // All 14 Real Operational Metrics Grid
  const operationalMetrics: {
    label: string;
    value: string;
    icon: React.ComponentType<{ className?: string }>;
    tone: string;
    target: NavSection;
  }[] = [
    { label: 'Total Unique Items', value: uniqueItemsResolved.toLocaleString(), icon: Package, tone: 'text-[#4B56FF] dark:text-[#8E96FF]', target: 'inventory' },
    { label: 'Total Units', value: totalUnits.toLocaleString(), icon: ArrowDownLeft, tone: 'text-slate-900 dark:text-white', target: 'inventory' },
    { label: 'Available Items', value: availableResolved.toLocaleString(), icon: CheckCircle2, tone: 'text-emerald-600 dark:text-emerald-400', target: 'inventory' },
    { label: 'Issued Units', value: issuedResolved.toLocaleString(), icon: Send, tone: 'text-sky-600 dark:text-cyan-400', target: 'issued-items' },
    { label: 'Low Stock Items', value: lowResolved.toLocaleString(), icon: AlertTriangle, tone: 'text-amber-600 dark:text-amber-400', target: 'inventory' },
    { label: 'Out of Stock', value: outOfStockCount.toLocaleString(), icon: XCircle, tone: 'text-red-600 dark:text-red-400', target: 'inventory' },
    { label: 'Damaged Units', value: apiValue(damagedUnits, dashboard?.damagedItems).toLocaleString(), icon: ShieldAlert, tone: 'text-amber-600 dark:text-amber-400', target: 'damaged-items' },
    { label: 'Lost Assets', value: lostUnits.toLocaleString(), icon: AlertTriangle, tone: 'text-rose-600 dark:text-rose-400', target: 'lost-assets' },
    { label: 'Departments', value: apiValue(departments.length, dashboard?.totalDepartments).toLocaleString(), icon: Building2, tone: 'text-[#4B56FF] dark:text-[#8E96FF]', target: 'department-inventory' },
    { label: 'Active Suppliers', value: apiValue(activeSuppliersCount, dashboard?.totalSuppliers).toLocaleString(), icon: Truck, tone: 'text-teal-600 dark:text-teal-400', target: 'suppliers' },
    { label: 'Pending Requests', value: pendingRequestsCount.toLocaleString(), icon: Building2, tone: 'text-sky-600 dark:text-cyan-400', target: 'requests' },
    { label: 'Pending Purchases', value: pendingPurchasesCount.toLocaleString(), icon: ShoppingCart, tone: 'text-amber-600 dark:text-amber-400', target: 'purchases' },
    { label: 'Unpaid Invoices', value: unpaidInvoicesCount.toLocaleString(), icon: Receipt, tone: 'text-red-600 dark:text-red-400', target: 'invoices' },
    {
      label: 'Value (ETB)',
      value: apiValue(totalValue, apiInventoryValue).toLocaleString('en-US', { minimumFractionDigits: 0, maximumFractionDigits: 0 }),
      icon: Wallet,
      tone: 'text-emerald-600 dark:text-emerald-400',
      target: 'reports',
    },
  ];

  const overviewCards = [
    {
      title: activeDept ? `${activeDept.code} Catalog Items` : 'Total Unique Items',
      value: uniqueItemsResolved.toLocaleString(),
      badge: `${healthySharePct}% healthy`,
      positive: true,
      color: '#22C55E',
      badgeTone: 'text-emerald-600 dark:text-emerald-400 bg-emerald-500/12',
      series: stockInSeries,
      target: 'inventory' as NavSection,
    },
    {
      title: 'Low & Out of Stock',
      value: alertTotal.toLocaleString(),
      badge: `${alertSharePct}% alert`,
      positive: alertTotal === 0,
      color: '#EF4444',
      badgeTone: 'text-red-600 dark:text-red-400 bg-red-500/12',
      series: stockOutSeries,
      target: 'inventory' as NavSection,
    },
    {
      title: 'Total Units On Hand',
      value: totalUnits.toLocaleString(),
      badge: `${departments.length} depts`,
      positive: true,
      color: '#F59E0B',
      badgeTone: 'text-amber-600 dark:text-amber-400 bg-amber-500/12',
      series: unitSeries,
      target: 'department-inventory' as NavSection,
    },
    {
      title: 'Active Issued Units',
      value: issuedResolved.toLocaleString(),
      badge: `${issuedSharePct}% issued`,
      positive: true,
      color: '#14B8A6',
      badgeTone: 'text-teal-600 dark:text-teal-400 bg-teal-500/12',
      series: issuedSeries,
      target: 'issued-items' as NavSection,
    },
  ];

  return (
    <div className="space-y-5 animate-page-in">
      {/* Row 1: Overview (2x2 Sparklines) + Monthly Stock Flow Vertical Bar Chart */}
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
        <section className="xl:col-span-7 surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h1 className="font-display text-lg font-bold text-slate-900 dark:text-white">
                Overview
              </h1>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                {activeDept ? `Department Scope: ${activeDept.name}` : 'All Werabe University Stores & Departments'}
              </p>
            </div>
            <div className="flex items-center gap-2">
              {onSelectDepartment && (
                <select
                  value={selectedDepartmentId ?? ''}
                  onChange={(e) => onSelectDepartment(e.target.value ? Number(e.target.value) : null)}
                  aria-label="Filter dashboard by department"
                  className="wru-input w-40 py-1.5 text-xs"
                >
                  <option value="">All Departments</option>
                  {departments.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name}
                    </option>
                  ))}
                </select>
              )}
              <button
                type="button"
                onClick={() => onNavigate('inventory')}
                className="wru-btn-primary inline-flex items-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Plus className="h-3.5 w-3.5" /> Add Item
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            {overviewCards.map((card) => (
              <div
                key={card.title}
                onClick={() => onNavigate(card.target)}
                className="group rounded-2xl border border-slate-200/80 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0D1017] p-4 hover:border-[#4B56FF]/60 transition-all cursor-pointer"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-medium text-slate-500 dark:text-slate-400 truncate">
                    {card.title}
                  </span>
                  <span className={`inline-flex items-center gap-1 rounded-md px-2 py-0.5 text-[10px] font-mono font-bold whitespace-nowrap shrink-0 ${card.badgeTone}`}>
                    <TrendingUp className="h-2.5 w-2.5" />
                    {card.badge}
                  </span>
                </div>
                <div className="mt-3 flex items-end justify-between gap-3">
                  <div className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-white tabular-nums">
                    {card.value}
                  </div>
                  <div className="w-28 sm:w-32 shrink-0">
                    <SparklineAreaChart values={card.series} color={card.color} />
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>

        <section className="xl:col-span-5 surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between gap-3 mb-2">
            <div>
              <h2 className="font-display text-lg font-bold text-slate-900 dark:text-white">
                Monthly Stock Flow
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Total unit receipts &amp; dispatches per month
              </p>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('stock-in')}
              className="rounded-xl border border-slate-200 dark:border-[#23293A] bg-slate-50 dark:bg-[#141822] px-3 py-1.5 text-[11px] font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] whitespace-nowrap shrink-0 cursor-pointer"
            >
              Stock In
            </button>
          </div>
          <VerticalGradientBarChart data={verticalBarData} unitLabel="units" />
        </section>
      </div>

      {/* Row 2: Complete 14 Real Operational Metrics Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 xl:grid-cols-7 gap-3">
        {operationalMetrics.map((m) => {
          const Icon = m.icon;
          return (
            <button
              key={m.label}
              type="button"
              onClick={() => onNavigate(m.target)}
              className="surface-3d text-left rounded-xl bg-white border border-slate-200/85 px-3.5 py-3 hover:border-[#4B56FF]/60 transition cursor-pointer"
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

      {/* Row 3: Department Hub + Category Store Donut */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <section className="lg:col-span-6 surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6 space-y-5">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
                Campus Department Hub
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Live stock distribution across {departments.length} university departments
              </p>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('department-inventory')}
              className="text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline whitespace-nowrap shrink-0 cursor-pointer"
            >
              View All →
            </button>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 items-start">
            <div className="space-y-2.5">
              <div className="flex items-baseline gap-2.5">
                <span className="font-display text-2xl font-bold text-slate-900 dark:text-white tabular-nums">
                  {totalUnits.toLocaleString()}
                </span>
                <span className="text-[11px] font-mono font-semibold text-emerald-600 dark:text-emerald-400">
                  total units
                </span>
              </div>
              <div className="divide-y divide-slate-100 dark:divide-[#1A1F2B]">
                {deptData.slice(0, 5).map((d) => (
                  <button
                    key={d.id}
                    type="button"
                    onClick={() => onSelectDepartment?.(selectedDepartmentId === d.id ? null : d.id)}
                    className="w-full py-2 flex items-center justify-between gap-2 text-xs hover:bg-slate-50 dark:hover:bg-[#151A25] px-1.5 -mx-1.5 rounded-lg transition-colors cursor-pointer"
                  >
                    <span className="flex items-center gap-2 min-w-0">
                      <SymbolTile spec={getDepartmentSymbol(d.code)} size="sm" />
                      <span className="truncate font-medium text-slate-700 dark:text-slate-200">{d.label}</span>
                    </span>
                    <span className="font-mono font-semibold text-slate-900 dark:text-white tabular-nums shrink-0">
                      {d.value.toLocaleString()}
                    </span>
                  </button>
                ))}
              </div>
            </div>

            <div className="rounded-xl border border-slate-200/80 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-4">
              <DepartmentBarChart data={deptData.slice(0, 5)} />
            </div>
          </div>
        </section>

        <section className="lg:col-span-6 surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6 space-y-5">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
                Category Stock Distribution
              </h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Active unit share across {catData.length} inventory categories
              </p>
            </div>
            <button
              type="button"
              onClick={() => onNavigate('categories')}
              className="rounded-xl border border-slate-200 dark:border-[#23293A] bg-slate-50 dark:bg-[#141822] px-3 py-1.5 text-[11px] font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] whitespace-nowrap shrink-0 cursor-pointer"
            >
              Categories
            </button>
          </div>
          <CategoryDonutChart data={catData} />
        </section>
      </div>

      {/* Row 4: Financial & Procurement Summary (ETB) */}
      <section className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <h2 className="font-display text-sm font-bold uppercase tracking-wider text-slate-800 dark:text-slate-100 flex items-center gap-2">
            <CreditCard className="h-4 w-4 text-[#4B56FF]" />
            University Financial &amp; Procurement Summary (ETB)
          </h2>
          <button
            type="button"
            onClick={() => onNavigate('invoices')}
            className="text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline cursor-pointer"
          >
            Open Invoices &amp; Payments →
          </button>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3 text-xs">
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Inventory Value</div>
            <div className="mt-1 font-mono font-bold text-slate-900 dark:text-white tabular-nums">
              ETB {totalValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Purchase Value</div>
            <div className="mt-1 font-mono font-bold text-[#4B56FF] dark:text-[#8E96FF] tabular-nums">
              ETB {totalPurchaseValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Paid to Suppliers</div>
            <div className="mt-1 font-mono font-bold text-emerald-600 dark:text-emerald-400 tabular-nums">
              ETB {totalPaidToSuppliers.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Outstanding Payables</div>
            <div className="mt-1 font-mono font-bold text-red-600 dark:text-red-400 tabular-nums">
              ETB {totalOutstandingPayments.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Damaged Loss Value</div>
            <div className="mt-1 font-mono font-bold text-amber-600 dark:text-amber-400 tabular-nums">
              ETB {totalDamagedValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
          <div className="rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3.5">
            <div className="text-slate-500 dark:text-slate-400">Lost Asset Value</div>
            <div className="mt-1 font-mono font-bold text-rose-600 dark:text-rose-400 tabular-nums">
              ETB {totalLostValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
          </div>
        </div>
      </section>

      {/* Row 5: Stock Management Table (Matches Recent Orders card in UI Kit) */}
      <section className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5">
          <div>
            <h2 className="font-display text-lg font-bold text-slate-900 dark:text-white">
              Stock Management
            </h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Current Stock List · {totalUnits.toLocaleString()} total units across {totalUniqueItems} catalog items
            </p>
          </div>
          <div className="flex items-center gap-3">
            <div className="relative w-56">
              <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={stockSearch}
                onChange={(e) => setStockSearch(e.target.value)}
                placeholder="Search now..."
                className="wru-input pl-8 py-1.5 text-xs"
              />
            </div>
            <button
              type="button"
              onClick={() => onNavigate('inventory')}
              className="rounded-xl bg-[#4B56FF]/12 hover:bg-[#4B56FF]/20 px-3 py-1.5 text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] whitespace-nowrap shrink-0 cursor-pointer"
            >
              View All
            </button>
          </div>
        </div>

        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-[13px]">
            <thead>
              <tr className="border-b border-slate-200 dark:border-[#1E2330] text-xs text-slate-500 dark:text-slate-400">
                <th className="py-3 pr-4 font-semibold">Item Code</th>
                <th className="py-3 pr-4 font-semibold">Item Name</th>
                <th className="py-3 pr-4 font-semibold">Department</th>
                <th className="py-3 pr-4 font-semibold">Updated</th>
                <th className="py-3 pr-4 font-semibold text-right">Stock</th>
                <th className="py-3 pr-4 font-semibold text-right">Total Value</th>
                <th className="py-3 pr-4 font-semibold">Status</th>
                <th className="py-3 font-semibold text-center">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-[#191E2A]">
              {filteredStockRows.length === 0 ? (
                <tr>
                  <td colSpan={8} className="py-8 text-center text-xs text-slate-500">
                    No inventory records match &ldquo;{stockSearch}&rdquo;.
                  </td>
                </tr>
              ) : (
                filteredStockRows.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-50 dark:hover:bg-[#151A25] transition-colors">
                    <td className="py-3.5 pr-4 font-mono text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] whitespace-nowrap">
                      #{item.itemCode}
                    </td>
                    <td className="py-3 pr-4 text-slate-900 dark:text-white">
                      <div className="flex items-center gap-3">
                        <ItemVisual itemName={item.itemName} categoryName={itemCategoryById(item.id)} size="sm" />
                        <div className="min-w-0">
                          <div className="font-semibold truncate">{item.itemName}</div>
                          <div className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                            {item.location}
                          </div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 pr-4 text-xs text-slate-600 dark:text-slate-300 whitespace-nowrap">
                      {deptNameById(item.departmentId)}
                    </td>
                    <td className="py-3 pr-4 font-mono text-xs text-slate-500 dark:text-slate-400 whitespace-nowrap">
                      {item.lastUpdated}
                    </td>
                    <td className="py-3 pr-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      {item.quantity} <span className="text-[11px] font-normal text-slate-400">{item.unit}</span>
                    </td>
                    <td className="py-3 pr-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      ETB {(item.quantity * item.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 pr-4 whitespace-nowrap">
                      <span
                        className={`inline-flex items-center rounded-md px-2 py-0.5 text-[11px] font-semibold ${
                          item.quantity === 0
                            ? 'bg-red-500/15 text-red-600 dark:text-red-400'
                            : item.quantity <= item.minStockLevel
                            ? 'bg-amber-500/15 text-amber-700 dark:text-amber-400'
                            : 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-400'
                        }`}
                      >
                        {item.quantity === 0 ? 'Out of Stock' : item.quantity <= item.minStockLevel ? 'Low Stock' : item.status}
                      </span>
                    </td>
                    <td className="py-3 text-center">
                      <button
                        type="button"
                        onClick={() => (onViewItemDetail ? onViewItemDetail(item) : setInspectItem(item))}
                        title="Inspect Inventory Item Detail"
                        className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-500 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#1E2433] hover:text-[#4B56FF] dark:hover:text-[#8E96FF] transition-colors cursor-pointer"
                      >
                        <Eye className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {/* Row 6: Low Stock Alerts + Local Purchase Orders */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <AlertTriangle className="h-4 w-4 text-amber-500" />
              LOW STOCK ALERTS
            </h2>
            <button
              onClick={() => onNavigate('inventory')}
              className="rounded-lg border border-slate-200 dark:border-[#23293A] px-3 py-1.5 text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer"
            >
              View Inventory
            </button>
          </div>
          {lowStockList.length === 0 ? (
            <div className="py-8 text-center text-xs text-slate-500 flex flex-col items-center gap-2">
              <CheckCircle2 className="h-5 w-5 text-emerald-500" />
              <span>All university inventory levels are above minimum thresholds.</span>
            </div>
          ) : (
            <div className="space-y-2.5">
              {lowStockList.map((item) => (
                <div
                  key={item.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-slate-200/70 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] px-3.5 py-2.5 text-xs"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <ItemVisual itemName={item.itemName} categoryName={itemCategoryById(item.id)} size="sm" />
                    <div className="min-w-0">
                      <div className="font-semibold text-slate-900 dark:text-white truncate">{item.itemName}</div>
                      <div className="font-mono text-[11px] text-slate-500 dark:text-slate-400">
                        {item.itemCode} · <strong className={item.quantity === 0 ? 'text-red-500' : 'text-amber-500'}>{item.quantity} remaining</strong> (Min {item.minStockLevel})
                      </div>
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <span
                      className={`inline-flex items-center rounded-md px-2 py-0.5 text-[10px] font-bold ${
                        item.quantity === 0
                          ? 'bg-red-500/15 text-red-600 dark:text-red-400'
                          : 'bg-amber-500/15 text-amber-700 dark:text-amber-400'
                      }`}
                    >
                      {item.quantity === 0 ? 'OUT OF STOCK' : 'LOW STOCK'}
                    </span>
                    <button
                      type="button"
                      onClick={() => (onViewItemDetail ? onViewItemDetail(item) : setInspectItem(item))}
                      className="wru-btn-primary rounded-lg px-2.5 py-1 text-[11px] font-semibold cursor-pointer"
                    >
                      View Item
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-sm font-bold text-slate-900 dark:text-white">
                Local Purchase Orders
              </h2>
              <p className="text-[11px] text-slate-500 dark:text-slate-400">
                {purchases.length} procurement records
              </p>
            </div>
            <button
              onClick={() => onNavigate('purchases')}
              className="text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline whitespace-nowrap shrink-0 cursor-pointer"
            >
              View All →
            </button>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 dark:border-[#1E2330] text-slate-500 dark:text-slate-400">
                  <th className="py-2.5 pr-3 font-semibold">Invoice #</th>
                  <th className="py-2.5 pr-3 font-semibold">Supplier &amp; Item</th>
                  <th className="py-2.5 pr-3 font-semibold text-right">Amount</th>
                  <th className="py-2.5 pr-3 font-semibold">Status</th>
                  <th className="py-2.5 font-semibold text-center">View</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-[#191E2A]">
                {purchases.slice(0, 5).map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50 dark:hover:bg-[#151A25] transition-colors">
                    <td className="py-3 pr-3 font-mono font-semibold text-[#4B56FF] dark:text-[#8E96FF] whitespace-nowrap">
                      #{p.invoiceNumber}
                    </td>
                    <td className="py-3 pr-3 text-slate-800 dark:text-slate-100">
                      <div className="font-semibold">{supplierNameById(p.supplierId)}</div>
                      <div className="text-[11px] text-slate-500 dark:text-slate-400">
                        {itemNameById(p.itemId)} ({p.quantity})
                      </div>
                    </td>
                    <td className="py-3 pr-3 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      ETB {p.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 pr-3 whitespace-nowrap">
                      <span
                        className={`inline-flex rounded-md px-2 py-0.5 text-[10px] font-semibold ${
                          p.paymentStatus === 'Paid'
                            ? 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-400'
                            : p.paymentStatus === 'Partial'
                            ? 'bg-amber-500/15 text-amber-700 dark:text-amber-400'
                            : 'bg-red-500/15 text-red-600 dark:text-red-400'
                        }`}
                      >
                        {p.paymentStatus}
                      </span>
                    </td>
                    <td className="py-3 text-center">
                      <button
                        type="button"
                        onClick={() => setInspectPurchase(p)}
                        title="Inspect Purchase Order"
                        className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-slate-500 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#1E2433] hover:text-[#4B56FF] cursor-pointer"
                      >
                        <Eye className="h-3.5 w-3.5" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Row 7: Remaining Real-Data Analytics Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Stock In vs Stock Out
            </h2>
            <span className="text-xs font-mono text-slate-400">Monthly flow</span>
          </div>
          <StockFlowLineChart data={monthlyData} />
        </div>

        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Monthly Inventory Movement
            </h2>
            <span className="text-xs font-mono text-slate-400">Total volume</span>
          </div>
          <ActivityAreaChart data={monthlyData} />
        </div>

        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="font-display text-base font-bold text-slate-900 dark:text-white">
              Inventory Value by Category (ETB)
            </h2>
            <span className="text-xs font-mono text-slate-400">Real valuation</span>
          </div>
          <CategoryValueBarChart data={catValueData} />
        </div>

        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
          <div className="flex items-center justify-between mb-4">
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

      {/* Row 8: Recent Stock Transactions + Quick Action Footer */}
      <section className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <h2 className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
            <ArrowUpRight className="h-4 w-4 text-[#4B56FF]" />
            Recent Stock Transactions
          </h2>
          <div className="flex items-center gap-2.5">
            <button
              onClick={() => onNavigate('issued-items')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-[#23293A] px-3 py-1.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] cursor-pointer"
            >
              <Send className="h-3.5 w-3.5" /> Issue Asset
            </button>
            <button
              onClick={() => onNavigate('reports')}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-[#23293A] px-3 py-1.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] cursor-pointer"
            >
              <BarChart3 className="h-3.5 w-3.5" /> Reports
            </button>
            <button
              onClick={() => onNavigate('stock-in')}
              className="text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline cursor-pointer"
            >
              View Ledger →
            </button>
          </div>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-[#1E2330] text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-2.5 pr-3 font-semibold">Movement</th>
                <th className="py-2.5 pr-3 font-semibold">Item</th>
                <th className="py-2.5 pr-3 font-semibold">Date</th>
                <th className="py-2.5 pr-3 font-semibold text-right">Qty</th>
                <th className="py-2.5 font-semibold text-right">Reference</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-[#191E2A]">
              {transactions.slice(0, 6).map((tx) => (
                <tr key={tx.id} className="hover:bg-slate-50 dark:hover:bg-[#151A25] transition-colors">
                  <td className="py-2.5 pr-3 font-mono font-semibold text-slate-700 dark:text-slate-300">
                    <div className="flex items-center gap-2">
                      <SymbolTile spec={getTransactionSymbol(tx.type)} size="sm" />
                      <span>{tx.type}</span>
                    </div>
                  </td>
                  <td className="py-2.5 pr-3 font-medium text-slate-900 dark:text-slate-100">
                    {itemNameById(tx.itemId)}
                  </td>
                  <td className="py-2.5 pr-3 font-mono text-slate-500 dark:text-slate-400">
                    {tx.date}
                  </td>
                  <td className="py-2.5 pr-3 text-right font-mono tabular-nums font-bold text-slate-800 dark:text-slate-200">
                    {tx.quantity}
                  </td>
                  <td className="py-2.5 text-right font-mono text-[#4B56FF] dark:text-[#8E96FF]">
                    {tx.referenceNumber}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {/* Quick Inspect Modals */}
      {inspectItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 dark:border-[#1E2330] pb-4">
              <div className="flex items-center gap-3.5">
                <ItemVisual itemName={inspectItem.itemName} categoryName={itemCategoryById(inspectItem.id)} size="xl" />
                <div>
                  <div className="text-xs font-mono text-[#4B56FF] dark:text-[#8E96FF] font-semibold">
                    #{inspectItem.itemCode}
                  </div>
                  <h3 className="text-base font-bold text-slate-900 dark:text-white">{inspectItem.itemName}</h3>
                </div>
              </div>
              <button onClick={() => setInspectItem(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 dark:hover:text-white cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <div>
                <span className="text-slate-500 dark:text-slate-400">Department</span>
                <div className="font-semibold text-slate-900 dark:text-white mt-0.5">{deptNameById(inspectItem.departmentId)}</div>
              </div>
              <div>
                <span className="text-slate-500 dark:text-slate-400">Quantity On Hand</span>
                <div className="font-mono font-bold text-slate-900 dark:text-white mt-0.5">
                  {inspectItem.quantity} {inspectItem.unit} (Min {inspectItem.minStockLevel})
                </div>
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2 text-xs">
              <button onClick={() => setInspectItem(null)} className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">Close</button>
              <button
                onClick={() => {
                  const target = inspectItem;
                  setInspectItem(null);
                  if (onViewItemDetail) onViewItemDetail(target);
                  else onNavigate('inventory');
                }}
                className="wru-btn-primary rounded-xl px-4 py-2 font-semibold cursor-pointer"
              >
                View Item Detail
              </button>
            </div>
          </div>
        </div>
      )}

      {inspectPurchase && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl">
            <div className="flex items-start justify-between gap-3 border-b border-slate-100 dark:border-[#1E2330] pb-4">
              <div>
                <div className="text-xs font-mono text-[#4B56FF] dark:text-[#8E96FF] font-semibold">
                  #{inspectPurchase.invoiceNumber}
                </div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  {supplierNameById(inspectPurchase.supplierId)}
                </h3>
              </div>
              <button onClick={() => setInspectPurchase(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 dark:hover:text-white cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="mt-4 grid grid-cols-2 gap-3 text-xs">
              <div>
                <span className="text-slate-500 dark:text-slate-400">Item Procured</span>
                <div className="font-semibold text-slate-900 dark:text-white mt-0.5">{itemNameById(inspectPurchase.itemId)}</div>
              </div>
              <div>
                <span className="text-slate-500 dark:text-slate-400">Total Amount</span>
                <div className="font-mono font-bold text-emerald-600 dark:text-emerald-400 mt-0.5">
                  ETB {inspectPurchase.totalAmount.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2 text-xs">
              <button onClick={() => setInspectPurchase(null)} className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">Close</button>
              <button
                onClick={() => {
                  setInspectPurchase(null);
                  onNavigate('purchases');
                }}
                className="wru-btn-primary rounded-xl px-4 py-2 font-semibold cursor-pointer"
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
