import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Download,
  Edit3,
  Eye,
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

const PAGE_SIZE = 7;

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

    if (!itemCode.trim() || !itemName.trim() || !unit.trim() || !location.trim()) {
      setFormError('Please complete all required fields.');
      return;
    }
    if (Number.isNaN(qtyNum) || qtyNum < 0 || Number.isNaN(minNum) || minNum < 0 || Number.isNaN(maxNum) || maxNum < 0) {
      setFormError('Quantities and thresholds cannot be negative.');
      return;
    }
    if (Number.isNaN(priceNum) || priceNum < 0) {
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
        <span className="inline-flex items-center gap-1.5 font-semibold text-red-600 dark:text-red-400">
          <XCircle className="h-3.5 w-3.5 shrink-0" />
          <span>OUT OF STOCK</span>
        </span>
      );
    }
    if (qty <= min || status === 'Low Stock') {
      return (
        <span className="inline-flex items-center gap-1.5 font-semibold text-amber-600 dark:text-amber-400">
          <AlertTriangle className="h-3.5 w-3.5 shrink-0" />
          <span>LOW STOCK</span>
        </span>
      );
    }
    if (status === 'Damaged') {
      return (
        <span className="inline-flex items-center gap-1.5 font-semibold text-red-600 dark:text-red-400">
          <ShieldAlert className="h-3.5 w-3.5 shrink-0" />
          <span>Damaged</span>
        </span>
      );
    }
    if (status === 'Issued') {
      return (
        <span className="inline-flex items-center gap-1.5 font-semibold text-sky-600 dark:text-cyan-400">
          <Send className="h-3.5 w-3.5 shrink-0" />
          <span>Issued</span>
        </span>
      );
    }
    return (
      <span className="inline-flex items-center gap-1.5 font-semibold text-emerald-600 dark:text-emerald-400">
        <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
        <span>Available</span>
      </span>
    );
  };

  const liveModalTotal = Math.max(0, Number(quantity) || 0) * Math.max(0, Number(unitPrice) || 0);

  return (
    <div className="space-y-6 animate-page-in">
      {/* Header Bar */}
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 sm:p-7 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-5">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
            University Inventory Registry
          </h1>
          <p className="mt-1.5 text-sm text-slate-500 dark:text-slate-400">
            Search, barcode-scan, inspect, update, and export Werabe University assets &amp; supplies
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5 no-print">
          <button
            type="button"
            onClick={() => setScannerOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-xl border border-sky-200 dark:border-sky-800 bg-sky-50 dark:bg-sky-950/40 px-3.5 py-2.5 text-xs font-semibold text-sky-800 dark:text-cyan-300 hover:bg-sky-100 dark:hover:bg-sky-900/50 transition-colors cursor-pointer"
          >
            <ScanBarcode className="h-3.5 w-3.5" /> Scan Barcode
          </button>
          <button
            onClick={exportCsv}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-3.5 py-2.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/80 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Download className="h-3.5 w-3.5" /> Export CSV
          </button>
          <button
            onClick={() => window.print()}
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-3.5 py-2.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/80 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Printer className="h-3.5 w-3.5" /> Print / PDF
          </button>
          {canEdit && (
            <button
              onClick={openAdd}
              className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 px-4 py-2.5 text-xs font-semibold text-white shadow-sm transition-all whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5" /> Add Item
            </button>
          )}
        </div>
      </div>

      {/* Filter Toolbar + Summary Metrics */}
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4 no-print">
        <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-12 gap-3 items-center">
          <div className="relative xl:col-span-4">
            <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={search}
              onChange={(e) => { setSearch(e.target.value); setPage(1); }}
              placeholder="Search code, barcode, item name, or location..."
              className="wru-input pl-10"
            />
          </div>
          <div className="xl:col-span-2">
            <select
              value={categoryFilter}
              onChange={(e) => { setCategoryFilter(e.target.value); setPage(1); }}
              className="wru-input"
              aria-label="Filter by category"
            >
              <option value="ALL">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </div>
          <div className="xl:col-span-2">
            <select
              value={departmentFilter}
              onChange={(e) => { setDepartmentFilter(e.target.value); setPage(1); }}
              className="wru-input"
              aria-label="Filter by department"
            >
              <option value="ALL">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.name}</option>
              ))}
            </select>
          </div>
          <div className="xl:col-span-2">
            <select
              value={statusFilter}
              onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }}
              className="wru-input"
              aria-label="Filter by status"
            >
              <option value="ALL">All Statuses</option>
              <option value="Available">Available</option>
              <option value="Low Stock">Low Stock</option>
              <option value="Out of Stock">Out of Stock</option>
              <option value="Issued">Issued</option>
              <option value="Damaged">Damaged</option>
            </select>
          </div>
          <div className="xl:col-span-2">
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as 'code' | 'name' | 'qty' | 'value')}
              className="wru-input"
              aria-label="Sort inventory items"
            >
              <option value="code">Sort: Item Code</option>
              <option value="name">Sort: Item Name</option>
              <option value="qty">Sort: Highest Quantity</option>
              <option value="value">Sort: Highest Valuation</option>
            </select>
          </div>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 dark:border-slate-800 pt-3 text-xs text-slate-600 dark:text-slate-400">
          <div className="flex flex-wrap items-center gap-4 font-mono tabular-nums">
            <span>
              Matching Items: <strong className="text-slate-900 dark:text-white">{filtered.length}</strong>
            </span>
            <span aria-hidden="true" className="text-slate-300 dark:text-slate-700">|</span>
            <span>
              Units: <strong className="text-slate-900 dark:text-white">{filteredUnits.toLocaleString()}</strong>
            </span>
            <span aria-hidden="true" className="text-slate-300 dark:text-slate-700">|</span>
            <span>
              Valuation: <strong className="text-sky-700 dark:text-cyan-300">ETB {filteredValuation.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</strong>
            </span>
          </div>
          {hasActiveFilters && (
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center gap-1.5 font-semibold text-sky-700 dark:text-cyan-400 hover:underline cursor-pointer"
            >
              <RotateCcw className="h-3.5 w-3.5" /> Reset Filters
            </button>
          )}
        </div>
      </div>

      {/* Data Table */}
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden">
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-[13px]">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-xs text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-4 px-4 font-semibold whitespace-nowrap">Code &amp; Barcode</th>
                <th className="py-4 px-4 font-semibold">Item &amp; Location</th>
                <th className="py-4 px-4 font-semibold">Category</th>
                <th className="py-4 px-4 font-semibold">Department</th>
                <th className="py-4 px-4 font-semibold text-right whitespace-nowrap">Qty</th>
                <th className="py-4 px-4 font-semibold text-right whitespace-nowrap">Unit Price</th>
                <th className="py-4 px-4 font-semibold text-right whitespace-nowrap">Total Value</th>
                <th className="py-4 px-4 font-semibold">Condition</th>
                <th className="py-4 px-4 font-semibold">Status</th>
                <th className="py-4 px-4 font-semibold text-right no-print">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {paged.length === 0 ? (
                <tr>
                  <td colSpan={10} className="py-12 text-center text-slate-500">
                    No inventory items match the selected criteria.
                  </td>
                </tr>
              ) : (
                paged.map((item) => (
                  <tr
                    key={item.id}
                    className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors"
                  >
                    <td className="py-3.5 px-4 whitespace-nowrap">
                      <button
                        type="button"
                        onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                        className="text-left group cursor-pointer"
                      >
                        <div className="font-mono text-xs font-semibold text-sky-800 dark:text-cyan-300 group-hover:underline">
                          {item.itemCode}
                        </div>
                        <div className="mt-1">
                          <BarcodeGraphic code={item.barcode || item.itemCode} compact showLabel={false} />
                        </div>
                      </button>
                    </td>
                    <td className="py-4 px-4">
                      <div className="flex items-center gap-3.5">
                        <ItemVisual itemName={item.itemName} categoryName={catName(item.categoryId)} size="md" />
                        <div className="min-w-0">
                          <button
                            type="button"
                            onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                            className="font-semibold text-slate-900 dark:text-white hover:text-sky-700 dark:hover:text-cyan-300 text-left cursor-pointer"
                          >
                            {item.itemName}
                          </button>
                          <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">{item.location}</div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-4 text-slate-700 dark:text-slate-300 whitespace-nowrap">{catName(item.categoryId)}</td>
                    <td className="py-3.5 px-4 text-slate-700 dark:text-slate-300 whitespace-nowrap">{deptName(item.departmentId)}</td>
                    <td className="py-3.5 px-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      {item.quantity} <span className="text-[11px] font-normal text-slate-400">{item.unit}</span>
                    </td>
                    <td className="py-3.5 px-4 text-right font-mono tabular-nums text-slate-700 dark:text-slate-300 whitespace-nowrap">
                      {item.unitPrice.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3.5 px-4 text-right font-mono tabular-nums font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                      {(item.quantity * item.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3.5 px-4 text-slate-600 dark:text-slate-300 whitespace-nowrap">{item.condition}</td>
                    <td className="py-3.5 px-4 whitespace-nowrap">{renderStatus(item.status, item.quantity, item.minStockLevel)}</td>
                    <td className="py-3.5 px-4 text-right whitespace-nowrap no-print">
                      <button
                        onClick={() => (onViewDetail ? onViewDetail(item) : setViewing(item))}
                        title="Open Inventory Detail Page"
                        className="inline-flex items-center justify-center rounded-lg p-1.5 text-sky-700 dark:text-cyan-400 hover:bg-sky-50 dark:hover:bg-sky-950/60 mr-1 transition-colors cursor-pointer"
                      >
                        <Eye className="h-3.5 w-3.5" />
                      </button>
                      {canEdit && (
                        <>
                          <button
                            onClick={() => openEdit(item)}
                            title="Edit Item"
                            className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 mr-1 transition-colors cursor-pointer"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                          </button>
                          <button
                            onClick={() => setConfirmDelete(item)}
                            title="Delete Item"
                            className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/50 transition-colors cursor-pointer"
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

        {/* Pagination Footer */}
        <div className="border-t border-slate-200 dark:border-slate-800 px-4 py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs text-slate-500 dark:text-slate-400 no-print">
          <span className="font-mono tabular-nums">
            Showing {paged.length} of {filtered.length} item(s) · Page {currentPage} of {totalPages}
          </span>
          <div className="flex items-center gap-1.5">
            <button
              disabled={currentPage <= 1}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              className="rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 font-medium text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-40 cursor-pointer"
            >
              Previous
            </button>
            {Array.from({ length: totalPages }, (_, idx) => idx + 1).map((pg) => (
              <button
                key={pg}
                onClick={() => setPage(pg)}
                className={`rounded-lg px-3 py-1.5 font-mono tabular-nums font-semibold transition-colors cursor-pointer ${
                  pg === currentPage
                    ? 'bg-sky-700 text-white'
                    : 'border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800'
                }`}
              >
                {pg}
              </button>
            ))}
            <button
              disabled={currentPage >= totalPages}
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
              className="rounded-lg border border-slate-200 dark:border-slate-700 px-3 py-1.5 font-medium text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 disabled:opacity-40 cursor-pointer"
            >
              Next
            </button>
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
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-lg rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl space-y-4">
            <div className="flex items-start justify-between border-b border-slate-200 dark:border-slate-800 pb-4">
              <div className="flex items-center gap-4">
                <ItemVisual itemName={viewing.itemName} categoryName={catName(viewing.categoryId)} size="xl" />
                <div>
                  <div className="text-xs font-mono font-semibold text-sky-700 dark:text-cyan-400">
                    {viewing.itemCode}
                  </div>
                  <h3 className="mt-0.5 text-lg font-bold text-slate-900 dark:text-white">
                    {viewing.itemName}
                  </h3>
                </div>
              </div>
              <button
                onClick={() => setViewing(null)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-slate-600 cursor-pointer"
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
                <div className="mt-0.5 font-mono tabular-nums font-bold text-sky-700 dark:text-cyan-300">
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
                  className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
                >
                  Edit Item
                </button>
              )}
              <button
                onClick={() => setViewing(null)}
                className="rounded-xl bg-sky-700 hover:bg-sky-600 px-5 py-2 font-semibold text-white cursor-pointer"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Add/Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs overflow-y-auto">
          <div className="animate-modal-in w-full max-w-2xl rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl my-auto">
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-3.5 mb-5">
              <div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white">
                  {editing ? `Edit Item · ${editing.itemCode}` : 'Add University Inventory Item'}
                </h3>
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  Complete asset specifications, stock thresholds, and departmental assignment
                </p>
              </div>
              <button
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-slate-600 cursor-pointer"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 text-xs">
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
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Condition</label>
                <select value={condition} onChange={(e) => setCondition(e.target.value as ItemCondition)} className="wru-input">
                  {['New', 'Excellent', 'Good', 'Fair', 'Damaged', 'Lost'].map((c) => <option key={c} value={c}>{c}</option>)}
                </select>
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Quantity *</label>
                <input type="number" min="0" value={quantity} onChange={(e) => setQuantity(e.target.value)} className="wru-input font-mono tabular-nums" />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Unit *</label>
                <input value={unit} onChange={(e) => setUnit(e.target.value)} placeholder="Unit / Box / Set" className="wru-input" />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Unit Price (ETB) *</label>
                <input type="number" min="0" step="0.01" value={unitPrice} onChange={(e) => setUnitPrice(e.target.value)} className="wru-input font-mono tabular-nums" />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Campus Location *</label>
                <input value={location} onChange={(e) => setLocation(e.target.value)} className="wru-input" />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Min Stock Level *</label>
                <input type="number" min="0" value={minStock} onChange={(e) => setMinStock(e.target.value)} className="wru-input font-mono tabular-nums" />
              </div>
              <div>
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Max Stock Level *</label>
                <input type="number" min="0" value={maxStock} onChange={(e) => setMaxStock(e.target.value)} className="wru-input font-mono tabular-nums" />
              </div>
              <div className="sm:col-span-2 rounded-xl border border-sky-200/80 dark:border-sky-800/70 bg-sky-50/80 dark:bg-sky-950/35 px-4 py-2.5 flex items-center justify-between">
                <span className="font-medium text-sky-900 dark:text-sky-200">Calculated Total Asset Value</span>
                <span className="font-mono tabular-nums font-bold text-sky-800 dark:text-cyan-300">
                  ETB {liveModalTotal.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </span>
              </div>
              <div className="sm:col-span-2">
                <label className="block font-semibold text-slate-700 dark:text-slate-300 mb-1.5">Description</label>
                <textarea rows={2} value={description} onChange={(e) => setDescription(e.target.value)} className="wru-input" />
              </div>

              {formError && (
                <div className="sm:col-span-2 rounded-xl bg-red-50 dark:bg-red-950/60 border border-red-200 dark:border-red-800 px-3.5 py-2.5 font-medium text-red-700 dark:text-red-300">
                  {formError}
                </div>
              )}

              <div className="sm:col-span-2 flex justify-end gap-2.5 pt-2 border-t border-slate-100 dark:border-slate-800">
                <button type="button" onClick={() => setModalOpen(false)} className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer">
                  Cancel
                </button>
                <button type="submit" className="rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 px-5 py-2 font-semibold text-white shadow-sm cursor-pointer">
                  Save Item
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {confirmDelete && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="animate-modal-in w-full max-w-md rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900 dark:text-white">Confirm Item Deletion</h3>
            <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
              Delete <span className="font-semibold text-slate-900 dark:text-white">{confirmDelete.itemCode} — {confirmDelete.itemName}</span> from the inventory catalog?
            </p>
            <div className="mt-5 flex justify-end gap-2.5 text-xs">
              <button onClick={() => setConfirmDelete(null)} className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer">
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
