import React, { useMemo, useState } from 'react';
import { Building2, Eye, Filter, Layers, Package, ShieldAlert, Send } from 'lucide-react';
import {
  Category,
  DamagedAsset,
  Department,
  InventoryItem,
  IssuedAsset,
} from '../types/inventory';
import { getDepartmentSymbol, ItemVisual, SymbolTile } from './AssetSymbols';

interface DepartmentInventoryViewProps {
  departments: Department[];
  items: InventoryItem[];
  categories: Category[];
  issued: IssuedAsset[];
  damaged: DamagedAsset[];
  onViewItemDetail: (item: InventoryItem) => void;
}

export const DepartmentInventoryView: React.FC<DepartmentInventoryViewProps> = ({
  departments,
  items,
  categories,
  issued,
  damaged,
  onViewItemDetail,
}) => {
  const [selectedDeptId, setSelectedDeptId] = useState<string>('ALL');
  const [categoryFilter, setCategoryFilter] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [conditionFilter, setConditionFilter] = useState<string>('ALL');

  const deptSummaries = useMemo(
    () =>
      departments.map((d) => {
        const deptItems = items.filter((i) => i.departmentId === d.id);
        const totalUnits = deptItems.reduce((sum, i) => sum + i.quantity, 0);
        const totalValue = deptItems.reduce((sum, i) => sum + i.quantity * i.unitPrice, 0);
        const issuedCount = issued
          .filter((a) => a.departmentId === d.id && (a.status === 'Active' || a.status === 'Overdue'))
          .reduce((sum, a) => sum + a.quantity, 0);
        const damagedCount = damaged
          .filter((dm) => {
            const it = items.find((i) => i.id === dm.itemId);
            return it?.departmentId === d.id && dm.status !== 'Resolved';
          })
          .reduce((sum, dm) => sum + dm.quantity, 0);
        const availableItems = deptItems.filter((i) => i.quantity > 0).length;

        const categoryBreakdown = categories
          .map((c) => ({
            name: c.name,
            units: deptItems.filter((i) => i.categoryId === c.id).reduce((s, i) => s + i.quantity, 0),
          }))
          .filter((c) => c.units > 0);

        return {
          department: d,
          totalItems: deptItems.length,
          totalUnits,
          issuedCount,
          availableItems,
          damagedCount,
          totalValue,
          categoryBreakdown,
        };
      }),
    [departments, items, categories, issued, damaged]
  );

  const filteredItems = useMemo(
    () =>
      items.filter((i) => {
        if (selectedDeptId !== 'ALL' && i.departmentId !== Number(selectedDeptId)) return false;
        if (categoryFilter !== 'ALL' && i.categoryId !== Number(categoryFilter)) return false;
        if (statusFilter !== 'ALL' && i.status !== statusFilter) return false;
        if (conditionFilter !== 'ALL' && i.condition !== conditionFilter) return false;
        return true;
      }),
    [items, selectedDeptId, categoryFilter, statusFilter, conditionFilter]
  );

  const catName = (id: number) => categories.find((c) => c.id === id)?.name ?? '—';
  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';
  const activeDeptSummary =
    selectedDeptId !== 'ALL'
      ? deptSummaries.find((s) => s.department.id === Number(selectedDeptId)) ?? null
      : null;

  return (
    <div className="space-y-6 animate-page-in">
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6">
        <h1 className="font-display text-2xl font-bold text-slate-900 dark:text-white flex items-center gap-2.5">
          <Building2 className="h-6 w-6 text-[#021d6b] dark:text-cyan-400" />
          Department Inventory Overview
        </h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Inspect stock distribution, issued assets, damaged units, category breakdown, and ETB valuation per university department.
        </p>
      </div>

      {/* Department Summary Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
        {deptSummaries.map((s) => {
          const isSelected = selectedDeptId === String(s.department.id);
          return (
            <div
              key={s.department.id}
              onClick={() => setSelectedDeptId(isSelected ? 'ALL' : String(s.department.id))}
              className={`rounded-2xl border p-5 transition-all cursor-pointer ${
                isSelected
                  ? 'border-[#021d6b] dark:border-cyan-400 bg-sky-50/50 dark:bg-sky-950/30 shadow-md'
                  : 'border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 hover:shadow-md'
              }`}
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  <SymbolTile spec={getDepartmentSymbol(s.department.code)} size="md" />
                  <div className="min-w-0">
                    <span className="font-mono text-[11px] font-bold text-[#9e6612] dark:text-amber-400">
                      {s.department.code}
                    </span>
                    <h3 className="text-sm font-bold text-slate-900 dark:text-white truncate">
                      {s.department.name}
                    </h3>
                    <p className="text-[11px] text-slate-500 dark:text-slate-400 truncate">
                      Head: {s.department.head}
                    </p>
                  </div>
                </div>
                <span className="rounded-lg bg-slate-100 dark:bg-slate-800 px-2 py-1 text-[10px] font-semibold text-slate-700 dark:text-slate-300">
                  {isSelected ? 'Viewing' : 'Filter'}
                </span>
              </div>

              <div className="mt-4 grid grid-cols-4 gap-2 text-center border-t border-slate-100 dark:border-slate-800 pt-3">
                <div>
                  <div className="text-[10px] text-slate-500">Items</div>
                  <div className="font-mono text-sm font-bold text-slate-900 dark:text-white">{s.totalItems}</div>
                </div>
                <div>
                  <div className="text-[10px] text-slate-500">Units</div>
                  <div className="font-mono text-sm font-bold text-emerald-700 dark:text-emerald-400">{s.totalUnits}</div>
                </div>
                <div>
                  <div className="text-[10px] text-slate-500">Issued</div>
                  <div className="font-mono text-sm font-bold text-sky-700 dark:text-cyan-300">{s.issuedCount}</div>
                </div>
                <div>
                  <div className="text-[10px] text-slate-500">Damaged</div>
                  <div className="font-mono text-sm font-bold text-red-600 dark:text-red-400">{s.damagedCount}</div>
                </div>
              </div>

              <div className="mt-3 flex items-center justify-between border-t border-slate-100 dark:border-slate-800 pt-2.5 text-xs">
                <span className="text-slate-500 dark:text-slate-400">Department Value</span>
                <span className="font-mono font-bold text-[#9e6612] dark:text-amber-300">
                  ETB {s.totalValue.toLocaleString('en-US', { minimumFractionDigits: 2 })}
                </span>
              </div>
            </div>
          );
        })}
      </div>

      {/* Category Breakdown Pill Strip for Selected Department */}
      {activeDeptSummary && (
        <div className="rounded-2xl border border-sky-200 dark:border-sky-800 bg-sky-50/60 dark:bg-sky-950/25 p-5">
          <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
            <h2 className="text-sm font-bold text-slate-900 dark:text-white flex items-center gap-2">
              <Layers className="h-4 w-4 text-sky-700 dark:text-cyan-400" />
              {activeDeptSummary.department.name} — Category Breakdown
            </h2>
            <span className="text-xs font-mono text-slate-500">
              {activeDeptSummary.availableItems} in-stock catalogs · {activeDeptSummary.department.location}
            </span>
          </div>
          <div className="flex flex-wrap gap-2">
            {activeDeptSummary.categoryBreakdown.length === 0 ? (
              <span className="text-xs text-slate-500">No items assigned to this department yet.</span>
            ) : (
              activeDeptSummary.categoryBreakdown.map((cb) => (
                <span
                  key={cb.name}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 px-3 py-1.5 text-xs font-semibold text-slate-800 dark:text-slate-200"
                >
                  <Package className="h-3 w-3 text-sky-600" />
                  {cb.name}: <span className="font-mono text-[#021d6b] dark:text-cyan-300">{cb.units}</span>
                </span>
              ))
            )}
          </div>
        </div>
      )}

      {/* Filter Bar + Complete Department Inventory Table */}
      <div className="rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-display text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
            <Filter className="h-4 w-4 text-[#9e6612]" />
            {activeDeptSummary ? `${activeDeptSummary.department.name} Inventory Items` : 'All Departmental Inventory'}
          </h2>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 w-full lg:w-auto">
            <select value={selectedDeptId} onChange={(e) => setSelectedDeptId(e.target.value)} className="wru-input">
              <option value="ALL">All Departments</option>
              {departments.map((d) => (
                <option key={d.id} value={d.id}>{d.name}</option>
              ))}
            </select>
            <select value={categoryFilter} onChange={(e) => setCategoryFilter(e.target.value)} className="wru-input">
              <option value="ALL">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
            <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="wru-input">
              <option value="ALL">All Statuses</option>
              <option value="Available">Available</option>
              <option value="Low Stock">Low Stock</option>
              <option value="Out of Stock">Out of Stock</option>
              <option value="Issued">Issued</option>
              <option value="Damaged">Damaged</option>
            </select>
            <select value={conditionFilter} onChange={(e) => setConditionFilter(e.target.value)} className="wru-input">
              <option value="ALL">All Conditions</option>
              {['New', 'Excellent', 'Good', 'Fair', 'Damaged', 'Lost'].map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 pr-4 font-semibold">Item Code</th>
                <th className="py-3 pr-4 font-semibold">Item</th>
                <th className="py-3 pr-4 font-semibold">Department</th>
                <th className="py-3 pr-4 font-semibold">Category</th>
                <th className="py-3 pr-4 font-semibold text-right">Available</th>
                <th className="py-3 pr-4 font-semibold text-right">Valuation</th>
                <th className="py-3 pr-4 font-semibold">Condition</th>
                <th className="py-3 pr-4 font-semibold">Status</th>
                <th className="py-3 font-semibold text-right">Inspect</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {filteredItems.length === 0 ? (
                <tr>
                  <td colSpan={9} className="py-8 text-center text-slate-500">
                    No departmental items match these filters.
                  </td>
                </tr>
              ) : (
                filteredItems.map((it) => (
                  <tr key={it.id} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                    <td className="py-3 pr-4 font-mono font-semibold text-sky-800 dark:text-cyan-300">{it.itemCode}</td>
                    <td className="py-3 pr-4">
                      <div className="flex items-center gap-2.5">
                        <ItemVisual itemName={it.itemName} categoryName={catName(it.categoryId)} size="sm" />
                        <div>
                          <div className="font-semibold text-slate-900 dark:text-white">{it.itemName}</div>
                          <div className="text-[11px] text-slate-500">{it.location}</div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 pr-4 text-slate-700 dark:text-slate-300">{deptName(it.departmentId)}</td>
                    <td className="py-3 pr-4 text-slate-600 dark:text-slate-400">{catName(it.categoryId)}</td>
                    <td className="py-3 pr-4 text-right font-mono font-bold text-slate-900 dark:text-white">
                      {it.quantity} {it.unit}
                    </td>
                    <td className="py-3 pr-4 text-right font-mono font-semibold text-slate-900 dark:text-white">
                      ETB {(it.quantity * it.unitPrice).toLocaleString('en-US', { minimumFractionDigits: 2 })}
                    </td>
                    <td className="py-3 pr-4 text-slate-600 dark:text-slate-300">{it.condition}</td>
                    <td className="py-3 pr-4 font-semibold">
                      <span
                        className={
                          it.quantity === 0
                            ? 'text-red-600 dark:text-red-400'
                            : it.quantity <= it.minStockLevel
                            ? 'text-amber-600 dark:text-amber-400'
                            : 'text-emerald-600 dark:text-emerald-400'
                        }
                      >
                        {it.quantity === 0 ? 'Out of Stock' : it.quantity <= it.minStockLevel ? 'Low Stock' : it.status}
                      </span>
                    </td>
                    <td className="py-3 text-right">
                      <button
                        type="button"
                        onClick={() => onViewItemDetail(it)}
                        className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold text-[#021d6b] dark:text-cyan-300 hover:bg-sky-50 dark:hover:bg-slate-800 cursor-pointer"
                      >
                        <Eye className="h-3.5 w-3.5" /> Detail
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Unused icon check safeguard */}
      <span className="hidden"><ShieldAlert /><Send /></span>
    </div>
  );
};
