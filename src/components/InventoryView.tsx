import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Download,
  Edit3,
  Eye,
  Filter,
  Plus,
  Printer,
  RotateCcw,
  ScanBarcode,
  Search,
  Send,
  ShieldAlert,
  Trash2,
  X,
  XCircle,
} from 'lucide-react';
import {
  Category,
  Department,
  InventoryItem,
  ItemCondition,
  ItemStatus,
  Supplier,
} from '../types/inventory';
import { ItemVisual } from './AssetSymbols';
import { BarcodeGraphic, BarcodeScannerModal, PrintableAssetLabel } from './BarcodeTools';

interface InventoryViewProps {
  items: InventoryItem[];
  categories: Category[];
  departments: Department[];
  suppliers: Supplier[];
  canEdit: boolean;
  initialSearch?: string;
  onAddItem: (item: Omit<InventoryItem, 'id' | 'status' | 'lastUpdated'>) => string | null;
  onUpdateItem: (item: InventoryItem) => string | null;
  onDeleteItem: (id: number) => void;
  onViewDetail?: (item: InventoryItem) => void;
}

const PAGE_SIZE = 8;

export const InventoryView: React.FC<InventoryViewProps> = ({
  items,
  categories,
  departments,
  suppliers,
  canEdit,
  initialSearch = '',
  onAddItem,
  onUpdateItem,
  onDeleteItem,
  onViewDetail,
}) => {
  const [search, setSearch] = useState(initialSearch);
  const [categoryFilter, setCategoryFilter] = useState<string>('ALL');
  const [departmentFilter, setDepartmentFilter] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [sortBy, setSortBy] = useState<'code' | 'name' | 'qty' | 'value'>('code');
  const [page, setPage] = useState(1);

  const [modalOpen, setModalOpen] = useState(false);
  const [formStep, setFormStep] = useState<1 | 2 | 3>(1);
  const [scannerOpen, setScannerOpen] = useState(false);
  const [editing, setEditing] = useState<InventoryItem | null>(null);
  const [viewing, setViewing] = useState<InventoryItem | null>(null);
  const [confirmDelete, setConfirmDelete] = useState<InventoryItem | null>(null);
  const [formError, setFormError] = useState('');

  const [itemCode, setItemCode] = useState('');
  const [itemName, setItemName] = useState('');
  const [categoryId, setCategoryId] = useState<number>(categories[0]?.id ?? 1);
  const [departmentId, setDepartmentId] = useState<number>(departments[0]?.id ?? 1);
  const [supplierId, setSupplierId] = useState<string>(String(suppliers[0]?.id ?? ''));
  const [description, setDescription] = useState('');
  const [quantity, setQuantity] = useState('0');
  const [unit, setUnit] = useState('Unit');
  const [unitPrice, setUnitPrice] = useState('0');
  const [minStock, setMinStock] = useState('5');
  const [maxStock, setMaxStock] = useState('100');
  const [location, setLocation] = useState('Central Store A');
  const [condition, setCondition] = useState<ItemCondition>('New');

  useEffect(() => {
    if (initialSearch !== undefined) {
      setSearch(initialSearch);
      setPage(1);
    }
  }, [initialSearch]);

  const catName = (id: number) => categories.find((c) => c.id === id)?.name ?? '—';
  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';
  const supName = (id: number | null) =>
    id ? suppliers.find((s) => s.id === id)?.companyName ?? '—' : 'Direct / Unassigned';

  const categoryCounts = useMemo(() => {
    const map = new Map<number, number>();
    items.forEach((it) => {
      map.set(it.categoryId, (map.get(it.categoryId) ?? 0) + 1);
    });
    return map;
  }, [items]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return items
      .filter((i) => {
        const matchesQ =
          !q ||
          i.itemCode.toLowerCase().includes(q) ||
          (i.barcode || '').toLowerCase().includes(q) ||
          i.itemName.toLowerCase().includes(q) ||
          i.location.toLowerCase().includes(q) ||
          catName(i.categoryId).toLowerCase().includes(q) ||
          deptName(i.departmentId).toLowerCase().includes(q);
        const matchesCat = categoryFilter === 'ALL' || i.categoryId === Number(categoryFilter);
        const matchesDept = departmentFilter === 'ALL' || i.departmentId === Number(departmentFilter);
        const matchesStatus = statusFilter === 'ALL' || i.status === statusFilter;
        return matchesQ && matchesCat && matchesDept && matchesStatus;
      })
      .sort((a, b) => {
        if (sortBy === 'name') return a.itemName.localeCompare(b.itemName);
        if (sortBy === 'qty') return b.quantity - a.quantity;
        if (sortBy === 'value') return b.quantity * b.unitPrice - a.quantity * a.unitPrice;
        return a.itemCode.localeCompare(b.itemCode);
      });
  }, [items, search, categoryFilter, departmentFilter, statusFilter, sortBy, categories, departments]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const currentPage = Math.min(page, totalPages);
  const paged = filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE);

  const filteredUnits = useMemo(() => filtered.reduce((sum, i) => sum + i.quantity, 0), [filtered]);
  const filteredValuation = useMemo(
    () => filtered.reduce((sum, i) => sum + i.quantity * i.unitPrice, 0),
    [filtered]
  );

  const hasActiveFilters =
    search.trim() !== '' ||
    categoryFilter !== 'ALL' ||
    departmentFilter !== 'ALL' ||
    statusFilter !== 'ALL';

  const resetFilters = () => {
    setSearch('');
    setCategoryFilter('ALL');
    setDepartmentFilter('ALL');
    setStatusFilter('ALL');
    setPage(1);
  };

  const openAdd = () => {
    setEditing(null);
    setFormStep(1);
    setFormError('');
    setItemCode('');
    setItemName('');
    setCategoryId(categories[0]?.id ?? 1);
    setDepartmentId(departments[0]?.id ?? 1);
    setSupplierId(suppliers[0] ? String(suppliers[0].id) : '');
    setDescription('');
    setQuantity('0');
    setUnit('Unit');
    setUnitPrice('0');
    setMinStock('5');
    setMaxStock('100');
    setLocation('Central Store A');
    setCondition('New');
    setModalOpen(true);
  };

  const openEdit = (item: InventoryItem) => {
    setEditing(item);
    setFormStep(1);
    setFormError('');
    setItemCode(item.itemCode);
    setItemName(item.itemName);
    setCategoryId(item.categoryId);
    setDepartmentId(item.departmentId);
    setSupplierId(item.supplierId ? String(item.supplierId) : '');
    setDescription(item.description);
    setQuantity(String(item.quantity));
    setUnit(item.unit);
    setUnitPrice(String(item.unitPrice));
    setMinStock(String(item.minStockLevel));
    setMaxStock(String(item.maxStockLevel));
    setLocation(item.location);
    setCondition(item.condition);
    setModalOpen(true);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    const qtyNum = Number(quantity);
    const priceNum = Number(unitPrice);
    const minNum = Number(minStock);
    const maxNum = Number(maxStock);

    if (!itemCode.trim() || !itemName.trim()) {
      setFormStep(1);
      setFormError('Please enter Item Code and Item Name.');
      return;
    }
    if (!unit.trim() || !location.trim()) {
      setFormStep(2);
      setFormError('Please enter Unit and Campus Location.');
      return;
    }
    if (Number.isNaN(qtyNum) || qtyNum < 0 || Number.isNaN(minNum) || minNum < 0 || Number.isNaN(maxNum) || maxNum < 0) {
      setFormStep(3);
      setFormError('Quantities and thresholds cannot be negative.');
      return;
    }
    if (Number.isNaN(priceNum) || priceNum < 0) {
      setFormStep(3);
      setFormError('Unit price cannot be negative.');
      return;
    }

    const cleanCode = itemCode.trim().toUpperCase();
    if (editing) {
      const err = onUpdateItem({
        ...editing,
        itemCode: cleanCode,
        barcode: cleanCode,
        itemName: itemName.trim(),
        categoryId,
        departmentId,
        supplierId: supplierId ? Number(supplierId) : null,
        description: description.trim(),
        quantity: qtyNum,
        unit: unit.trim(),
        unitPrice: priceNum,
        minStockLevel: minNum,
        maxStockLevel: maxNum,
        location: location.trim(),
        condition,
      });
      if (err) {
        setFormError(err);
        return;
      }
    } else {
      const err = onAddItem({
        itemCode: cleanCode,
        barcode: cleanCode,
        itemName: itemName.trim(),
        categoryId,
        departmentId,
        supplierId: supplierId ? Number(supplierId) : null,
        description: description.trim(),
        quantity: qtyNum,
        unit: unit.trim(),
        unitPrice: priceNum,
        minStockLevel: minNum,
        maxStockLevel: maxNum,
        location: location.trim(),
        condition,
        dateAdded: new Date().toISOString().slice(0, 10),
      });
      if (err) {
        setFormError(err);
        return;
      }
    }
    setModalOpen(false);
  };

  const exportCsv = () => {
    const headers = ['Code', 'Barcode', 'Name', 'Category', 'Department', 'Qty', 'Unit Price', 'Total Value', 'Condition', 'Status'];
    const rows = filtered.map((i) => [
      i.itemCode,
      i.barcode || i.itemCode,
      i.itemName,
      catName(i.categoryId),
      deptName(i.departmentId),
      String(i.quantity),
      String(i.unitPrice),
      String(i.quantity * i.unitPrice),
      i.condition,
      i.status,
    ]);
    const csv = [headers, ...rows]
      .map((r) => r.map((c) => `"${c.replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'werabe_university_inventory.csv';
    a.click();
    URL.revokeObjectURL(url);
  };

  const renderStatus = (status: ItemStatus, qty: number, min: number) => {
    if (qty === 0 || status === 'Out of Stock') {
      return (
        <span className="inline-flex items-center gap-1.5 rounded-md bg-red-500/15 px-2 py-0.5 text-[11px] font-semibold text-red-600 dark:text-red-400">
          <XCircle className="h-3 w-3 shrink-0" />
          <span>Out of Stock</span>
        </span>
      );
    }
    if (qty <= min || status === 'Low Stock') {
      return (
        <span className="inline-flex items-center gap-1.5 rounded-md bg-amber-500/15 px-2 py-0.5 text-[11px] font-semibold text-amber-700 dark:text-amber-400">
          <AlertTriangle className="h-3 w-3 shrink-0" />
          <span>Low Stock</span>
        </span>
      );
    }
    if (status === 'Damaged') {
      return (
        <span className="inline-flex items-center gap-1.5 rounded-md bg-red-500/15 px-2 py-0.5 text-[11px] font-semibold text-red-600 dark:text-red-400">
          <ShieldAlert className="h-3 w-3 shrink-0" />
          <span>Damaged</span>
        </span>
      );
    }
    if (status === 'Issued') {
      return (
        <span className="inline-flex items-center gap-1.5 rounded-md bg-[#4B56FF]/15 px-2 py-0.5 text-[11px] font-semibold text-[#4B56FF] dark:text-[#8E96FF]">
          <Send className="h-3 w-3 shrink-0" />
          <span>Issued</span>
        </span>
      );
    }
    return (
      <span className="inline-flex items-center gap-1.5 rounded-md bg-emerald-500/15 px-2 py-0.5 text-[11px] font-semibold text-emerald-700 dark:text-emerald-400">
        <CheckCircle2 className="h-3 w-3 shrink-0" />
        <span>In Stock</span>
      </span>
    );
  };

  const liveModalTotal = Math.max(0, Number(quantity) || 0) * Math.max(0, Number(unitPrice) || 0);

  return (
    <div className="space-y-5 animate-page-in">
      {/* Top Action Bar */}
      <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 sm:p-6 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div>
          <h1 className="font-display text-xl sm:text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
            Inventory List
          </h1>
          <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
            Search, filter, barcode-scan, inspect, and export Werabe University assets &amp; supplies
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2 no-print">
          <button
            type="button"
            onClick={() => setScannerOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-[#23293A] bg-slate-50 dark:bg-[#141822] px-3.5 py-2 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] transition-colors cursor-pointer"
          >
            <ScanBarcode className="h-3.5 w-3.5 text-[#4B56FF]" /> Scan Barcode
          </button>
          <button
            onClick={exportCsv}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-[#23293A] bg-slate-50 dark:bg-[#141822] px-3.5 py-2 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Download className="h-3.5 w-3.5" /> Export CSV
          </button>
          <button
            onClick={() => window.print()}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-[#23293A] bg-slate-50 dark:bg-[#141822] px-3.5 py-2 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Printer className="h-3.5 w-3.5" /> Print / PDF
          </button>
          {canEdit && (
            <button
              onClick={openAdd}
              className="wru-btn-primary inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" /> Add Item
            </button>
          )}
        </div>
      </div>

      {/* Main Split: Faceted Left Filters + Right Data Table (Matches List Product in UI Kit) */}
      <div className="grid grid-cols-1 lg:grid-cols-[260px_1fr] gap-5 items-start">
        {/* Left Filters Panel */}
        <aside className="surface-3d rounded-2xl border border-slate-200/85 bg-white p-5 space-y-5 no-print">
          <div className="flex items-center justify-between border-b border-slate-100 dark:border-[#1E2330] pb-3">
            <h2 className="font-display text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <Filter className="h-4 w-4 text-[#4B56FF]" />
              Filters
            </h2>
            {hasActiveFilters && (
              <button
                type="button"
                onClick={resetFilters}
                className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline cursor-pointer"
              >
                <RotateCcw className="h-3 w-3" /> Reset
              </button>
            )}
          </div>

          {/* Category Facet List with real counts */}
          <div className="space-y-2">
            <div className="text-xs font-semibold text-slate-700 dark:text-slate-300">Category</div>
            <div className="space-y-1 max-h-60 overflow-y-auto wru-scroll pr-1">
              <button
                type="button"
                onClick={() => {
                  setCategoryFilter('ALL');
                  setPage(1);
                }}
                className={`w-full flex items-center justify-between rounded-lg px-2.5 py-1.5 text-xs transition-colors cursor-pointer ${
                  categoryFilter === 'ALL'
                    ? 'bg-[#4B56FF]/15 text-[#4B56FF] dark:text-[#8E96FF] font-semibold'
                    : 'text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-[#161B26]'
                }`}
              >
                <span>All Categories</span>
                <span className="font-mono tabular-nums text-[11px]">{items.length}</span>
              </button>
              {categories.map((c) => {
                const count = categoryCounts.get(c.id) ?? 0;
                const active = categoryFilter === String(c.id);
                return (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => {
                      setCategoryFilter(String(c.id));
                      setPage(1);
                    }}
                    className={`w-full flex items-center justify-between gap-2 rounded-lg px-2.5 py-1.5 text-xs transition-colors cursor-pointer ${
                      active
                        ? 'bg-[#4B56FF]/15 text-[#4B56FF] dark:text-[#8E96FF] font-semibold'
                        : 'text-slate-600 dark:text-slate-400 hover:bg-slate-50 dark:hover:bg-[#161B26]'
                    }`}
                  >
                    <span className="truncate">{c.name}</span>
                    <span className="font-mono tabular-nums text-[11px] shrink-0">{count}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="space-y-1.5 border-t border-slate-100 dark:border-[#1E2330] pt-4">
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300">Department</label>
            <select
              value={departmentFilter}
              onChange={(e) => {
                setDepartmentFilter(e.target.value);
                setPage(1);
              }}
              className="wru-input text-xs"
            >
              <option value="ALL">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.name}</option>
              ))}
            </select>
          </div>

          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300">Stock Status</label>
            <select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(1);
              }}
              className="wru-input text-xs"
            >
              <option value="ALL">All Statuses</option>
              <option value="Available">Available</option>
              <option value="Low Stock">Low Stock</option>
              <option value="Out of Stock">Out of Stock</option>
              <option value="Issued">Issued</option>
              <option value="Damaged">Damaged</option>
            </select>
          </div>

          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700 dark:text-slate-300">Sort By</label>
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as 'code' | 'name' | 'qty' | 'value')}
              className="wru-input text-xs"
            >
              <option value="code">Item Code</option>
              <option value="name">Item Name</option>
              <option value="qty">Highest Quantity</option>
              <option value="value">Highest Valuation</option>
            </select>
          </div>
        </aside>

        {/* Right Registry Table Card */}
        <div className="surface-3d rounded-2xl border border-slate-200/85 bg-white overflow-hidden min-w-0">
          {/* Table Top Metrics & Search Bar */}
          <div className="p-4 sm:p-5 border-b border-slate-200 dark:border-[#1E2330] flex flex-col md:flex-row md:items-center justify-between gap-3 no-print">
            <div className="flex flex-wrap items-center gap-4 text-xs font-mono tabular-nums text-slate-600 dark:text-slate-400">
              <span>
                Items <strong className="text-slate-900 dark:text-white ml-1">{filtered.length}</strong>
              </span>
              <span className="text-slate-300 dark:text-slate-700">|</span>
              <span>
                Units <strong className="text-slate-900 dark:text-white ml-1">{filteredUnits.toLocaleString()}</strong>
              </span>
              <span className="text-slate-300 dark:text-slate-700">|</span>
              <span>
                Valuation{' '}
                <strong className="text-[#4B56FF] dark:text-[#8E96FF] ml-1">
                  ETB {filteredValuation.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </strong>
              </span>
            </div>

            <div className="relative w-full md:w-72">
              <Search className="h-3.5 w-3.5 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(1);
                }}
                placeholder="Search code, barcode, item..."
                className="wru-input pl-9 py-2 text-xs"
              />
            </div>
          </div>

          {/* Data Table */}
          <div className="overflow-x-auto wru-scroll">
            <table className="w-full text-left text-[13px]">
              <thead className="border-b border-slate-200 dark:border-[#1E2330] bg-slate-50/90 dark:bg-[#0D1017] text-xs text-slate-500 dark:text-slate-400">
                <tr>
                  <th className="py-3.5 px-4 font-semibold whitespace-nowrap">Code &amp; Barcode</th>
                  <th className="py-3.5 px-4 font-semibold">Item &amp; Location</th>
                  <th className="py-3.5 px-4 font-semibold">Category</th>
                  <th className="py-3.5 px-4 font-semibold">Department</th>
                  <th className="py-3.5 px-4 font-semibold text-right whitespace-nowrap">Qty</th>
                  <th className="py-3.5 px-4 font-semibold text-right whitespace-nowrap">Unit Price</th>
                  <th className="py-3.5 px-4 font-semibold text-right whitespace-nowrap">Total Value</th>
                  <th className="py-3.5 px-4 font-semibold">Status</th>
                  <th className="py-3.5 px-4 font-semibold text-right no-print">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-[#191E2A]">
                {paged.length === 0 ? (
                  <tr>
                    <td colSpan={9} className="py-12 text-center text-slate-500">
                      No inventory items match the selected criteria.
                    </td>
                  </tr>
                ) : (
                  paged.map((item) => (
                    <tr
                      key={item.id}
                      className="hover:bg-slate-50 dark:hover:bg-[#151A25] transition-colors"
                    >
                      <td className="py-3 px-4 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                          className="text-left group cursor-pointer"
                        >
                          <div className="font-mono text-xs font-semibold text-[#4B56FF] dark:text-[#8E96FF] group-hover:underline">
                            {item.itemCode}
                          </div>
                          <div className="mt-1">
                            <BarcodeGraphic code={item.barcode || item.itemCode} compact showLabel={false} />
                          </div>
                        </button>
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="flex items-center gap-3">
                          <ItemVisual itemName={item.itemName} categoryName={catName(item.categoryId)} size="md" />
                          <div className="min-w-0">
                            <button
                              type="button"
                              onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                              className="font-semibold text-slate-900 dark:text-white hover:text-[#4B56FF] dark:hover:text-[#8E96FF] text-left cursor-pointer"
                            >
                              {item.itemName}
                            </button>
                            <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                              {item.location} · {item.condition}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="py-3 px-4 text-xs text-slate-700 dark:text-slate-300 whitespace-nowrap">{catName(item.categoryId)}</td>
                      <td className="py-3 px-4 text-xs text-slate-700 dark:text-slate-300 whitespace-nowrap">{deptName(item.departmentId)}</td>
                      <td className="py-3 px-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                        {item.quantity} <span className="text-[11px] font-normal text-slate-400">{item.unit}</span>
                      </td>
                      <td className="py-3 px-4 text-right font-mono tabular-nums text-slate-700 dark:text-slate-300 whitespace-nowrap">
                        {item.unitPrice.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                      </td>
                      <td className="py-3 px-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                        {(item.quantity * item.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                      </td>
                      <td className="py-3 px-4 whitespace-nowrap">{renderStatus(item.status, item.quantity, item.minStockLevel)}</td>
                      <td className="py-3 px-4 text-right whitespace-nowrap no-print">
                        <button
                          onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                          title="Open Inventory Detail Page"
                          className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-500 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#1E2433] hover:text-[#4B56FF] mr-1 transition-colors cursor-pointer"
                        >
                          <Eye className="h-3.5 w-3.5" />
                        </button>
                        {canEdit && (
                          <>
                            <button
                              onClick={() => openEdit(item)}
                              title="Edit Item"
                              className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-[#1E2433] mr-1 transition-colors cursor-pointer"
                            >
                              <Edit3 className="h-3.5 w-3.5" />
                            </button>
                            <button
                              onClick={() => setConfirmDelete(item)}
                              title="Delete Item"
                              className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/40 transition-colors cursor-pointer"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                            </button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>

          {/* Numbered Pagination Footer */}
          <div className="border-t border-slate-200 dark:border-[#1E2330] px-4 py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs text-slate-500 dark:text-slate-400 no-print">
            <span className="font-mono tabular-nums">
              Showing {paged.length} of {filtered.length} item(s) · Page {currentPage} of {totalPages}
            </span>
            <div className="flex items-center gap-1.5">
              <button
                disabled={currentPage <= 1}
                onClick={() => setPage((p) => Math.max(1, p - 1))}
                className="rounded-lg border border-slate-200 dark:border-[#23293A] px-3 py-1.5 font-medium text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] disabled:opacity-40 cursor-pointer"
              >
                Previous
              </button>
              {Array.from({ length: totalPages }, (_, idx) => idx + 1).map((pg) => (
                <button
                  key={pg}
                  onClick={() => setPage(pg)}
                  className={`rounded-lg px-3 py-1.5 font-mono tabular-nums font-semibold transition-colors cursor-pointer ${
                    pg === currentPage
                      ? 'bg-[#4B56FF] text-white shadow-sm'
                      : 'border border-slate-200 dark:border-[#23293A] text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26]'
                  }`}
                >
                  {pg}
                </button>
              ))}
              <button
                disabled={currentPage >= totalPages}
                onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
                className="rounded-lg border border-slate-200 dark:border-[#23293A] px-3 py-1.5 font-medium text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] disabled:opacity-40 cursor-pointer"
              >
                Next
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* Barcode Scanner Modal */}
      <BarcodeScannerModal
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        items={items}
        onDetected={(detected) => {
          if (onViewDetail) {
            onViewDetail(detected);
          } else {
            setViewing(detected);
          }
        }}
      />

      {/* Fallback Quick View Modal */}
      {viewing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-lg rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl space-y-4">
            <div className="flex items-start justify-between border-b border-slate-200 dark:border-[#1E2330] pb-4">
              <div className="flex items-center gap-4">
                <ItemVisual itemName={viewing.itemName} categoryName={catName(viewing.categoryId)} size="xl" />
                <div>
                  <div className="text-xs font-mono font-semibold text-[#4B56FF] dark:text-[#8E96FF]">
                    {viewing.itemCode}
                  </div>
                  <h3 className="mt-0.5 text-lg font-bold text-slate-900 dark:text-white">
                    {viewing.itemName}
                  </h3>
                </div>
              </div>
              <button
                onClick={() => setViewing(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 dark:hover:bg-[#161B26] hover:text-slate-600 cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-4 text-xs">
              <div>
                <div className="text-slate-500 dark:text-slate-400">Category</div>
                <div className="mt-0.5 font-semibold text-slate-900 dark:text-white">{catName(viewing.categoryId)}</div>
              </div>
              <div>
                <div className="text-slate-500 dark:text-slate-400">Department</div>
                <div className="mt-0.5 font-semibold text-slate-900 dark:text-white">{deptName(viewing.departmentId)}</div>
              </div>
              <div>
                <div className="text-slate-500 dark:text-slate-400">Campus Location</div>
                <div className="mt-0.5 font-semibold text-slate-900 dark:text-white">{viewing.location}</div>
              </div>
              <div>
                <div className="text-slate-500 dark:text-slate-400">Supplier</div>
                <div className="mt-0.5 font-semibold text-slate-900 dark:text-white">{supName(viewing.supplierId)}</div>
              </div>
              <div>
                <div className="text-slate-500 dark:text-slate-400">Current Stock</div>
                <div className="mt-0.5 font-mono tabular-nums font-bold text-slate-900 dark:text-white">
                  {viewing.quantity} {viewing.unit} (Min {viewing.minStockLevel} / Max {viewing.maxStockLevel})
                </div>
              </div>
              <div>
                <div className="text-slate-500 dark:text-slate-400">Total Valuation</div>
                <div className="mt-0.5 font-mono tabular-nums font-bold text-emerald-600 dark:text-emerald-400">
                  ETB {(viewing.quantity * viewing.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>

            <PrintableAssetLabel item={viewing} departmentName={deptName(viewing.departmentId)} />

            <div className="flex justify-end gap-2 text-xs">
              {canEdit && (
                <button
                  onClick={() => {
                    const target = viewing;
                    setViewing(null);
                    openEdit(target);
                  }}
                  className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer"
                >
                  Edit Item
                </button>
              )}
              <button
                onClick={() => setViewing(null)}
                className="wru-btn-primary rounded-xl px-5 py-2 font-semibold cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 3-Step Add/Edit Modal matching STEP-1 / STEP-2 / STEP-3 UI Kit */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/75 p-4 backdrop-blur-xs overflow-y-auto">
          <div className="animate-modal-in w-full max-w-2xl rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl my-auto">
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-[#1E2330] pb-4 mb-5">
              <div>
                <h3 className="font-display text-base font-bold text-slate-900 dark:text-white">
                  {editing ? `Edit Item · ${editing.itemCode}` : 'Add University Inventory Item'}
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Complete asset specifications, departmental scope, and pricing thresholds
                </p>
              </div>
              <button
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 dark:hover:bg-[#161B26] hover:text-slate-600 cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Step Tabs */}
            <div className="grid grid-cols-3 gap-3 mb-5">
              {[
                { step: 1 as const, tag: 'STEP- 1', title: 'Item Description' },
                { step: 2 as const, tag: 'STEP- 2', title: 'Stock & Department' },
                { step: 3 as const, tag: 'STEP- 3', title: 'Price Information' },
              ].map((s) => {
                const active = formStep === s.step;
                return (
                  <button
                    key={s.step}
                    type="button"
                    onClick={() => setFormStep(s.step)}
                    className={`rounded-xl border px-3.5 py-2.5 text-left transition-all cursor-pointer ${
                      active
                        ? 'border-[#4B56FF] bg-[#4B56FF]/10 text-[#4B56FF] dark:text-[#8E96FF]'
                        : 'border-slate-200 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] text-slate-500 dark:text-slate-400 hover:border-slate-300 dark:hover:border-[#2C3448]'
                    }`}
                  >
                    <div className="text-[10px] font-mono font-bold uppercase tracking-wider">{s.tag}</div>
                    <div className="mt-0.5 text-xs font-semibold truncate">{s.title}</div>
                  </button>
                );
              })}
            </div>

            <form onSubmit={handleSubmit} className="space-y-4 text-xs">
              {formStep === 1 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Item Code / Barcode *</label>
                    <input value={itemCode} onChange={(e) => setItemCode(e.target.value)} placeholder="WRU-CMP-011" className="wru-input font-mono" />
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Item Name *</label>
                    <input value={itemName} onChange={(e) => setItemName(e.target.value)} placeholder="Item name" className="wru-input" />
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Category *</label>
                    <select value={categoryId} onChange={(e) => setCategoryId(Number(e.target.value))} className="wru-input">
                      {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                    </select>
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Condition</label>
                    <select value={condition} onChange={(e) => setCondition(e.target.value as ItemCondition)} className="wru-input">
                      {['New', 'Excellent', 'Good', 'Fair', 'Damaged', 'Lost'].map((c) => <option key={c} value={c}>{c}</option>)}
                    </select>
                  </div>
                  <div className="sm:col-span-2">
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Description</label>
                    <textarea rows={3} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Technical specifications, model, or notes..." className="wru-input" />
                  </div>
                </div>
              )}

              {formStep === 2 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Department *</label>
                    <select value={departmentId} onChange={(e) => setDepartmentId(Number(e.target.value))} className="wru-input">
                      {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                    </select>
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Supplier</label>
                    <select value={supplierId} onChange={(e) => setSupplierId(e.target.value)} className="wru-input">
                      <option value="">None</option>
                      {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
                    </select>
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Campus Location *</label>
                    <input value={location} onChange={(e) => setLocation(e.target.value)} className="wru-input" />
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Unit *</label>
                    <input value={unit} onChange={(e) => setUnit(e.target.value)} placeholder="Unit / Box / Set" className="wru-input" />
                  </div>
                  <div className="sm:col-span-2">
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Current Quantity *</label>
                    <input type="number" min="0" value={quantity} onChange={(e) => setQuantity(e.target.value)} className="wru-input font-mono tabular-nums" />
                  </div>
                </div>
              )}

              {formStep === 3 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                  <div className="sm:col-span-2">
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Unit Price (ETB) *</label>
                    <input type="number" min="0" step="0.01" value={unitPrice} onChange={(e) => setUnitPrice(e.target.value)} className="wru-input font-mono tabular-nums" />
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Min Stock Level *</label>
                    <input type="number" min="0" value={minStock} onChange={(e) => setMinStock(e.target.value)} className="wru-input font-mono tabular-nums" />
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Max Stock Level *</label>
                    <input type="number" min="0" value={maxStock} onChange={(e) => setMaxStock(e.target.value)} className="wru-input font-mono tabular-nums" />
                  </div>
                  <div className="sm:col-span-2 rounded-xl border border-[#4B56FF]/30 bg-[#4B56FF]/8 px-4 py-3 flex items-center justify-between">
                    <span className="font-medium text-slate-700 dark:text-slate-200">Calculated Total Asset Value</span>
                    <span className="font-mono tabular-nums font-bold text-[#4B56FF] dark:text-[#8E96FF]">
                      ETB {liveModalTotal.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                    </span>
                  </div>
                </div>
              )}

              {formError && (
                <div className="rounded-xl bg-red-50 dark:bg-red-950/50 border border-red-200 dark:border-red-900 px-3.5 py-2.5 font-medium text-red-700 dark:text-red-300">
                  {formError}
                </div>
              )}

              <div className="flex items-center justify-between gap-2.5 pt-3 border-t border-slate-100 dark:border-[#1E2330]">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer"
                >
                  Cancel
                </button>
                <div className="flex items-center gap-2">
                  {formStep > 1 && (
                    <button
                      type="button"
                      onClick={() => setFormStep((s) => (s === 3 ? 2 : 1))}
                      className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer"
                    >
                      Back
                    </button>
                  )}
                  {formStep < 3 ? (
                    <button
                      type="button"
                      onClick={() => setFormStep((s) => (s === 1 ? 2 : 3))}
                      className="wru-btn-primary rounded-xl px-5 py-2 font-semibold cursor-pointer"
                    >
                      Next
                    </button>
                  ) : null}
                  {(formStep === 3 || editing) && (
                    <button
                      type="submit"
                      className="rounded-xl bg-emerald-600 hover:bg-emerald-500 px-5 py-2 font-semibold text-white shadow-sm cursor-pointer"
                    >
                      Save Item
                    </button>
                  )}
                </div>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {confirmDelete && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900 dark:text-white">Confirm Item Deletion</h3>
            <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
              Delete <span className="font-semibold text-slate-900 dark:text-white">{confirmDelete.itemCode} — {confirmDelete.itemName}</span> from the inventory catalog?
            </p>
            <div className="mt-5 flex justify-end gap-2.5 text-xs">
              <button onClick={() => setConfirmDelete(null)} className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer">
                Cancel
              </button>
              <button
                onClick={() => {
                  onDeleteItem(confirmDelete.id);
                  setConfirmDelete(null);
                }}
                className="rounded-xl bg-red-600 hover:bg-red-500 px-4 py-2 font-semibold text-white cursor-pointer"
              >
                Delete Item
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
