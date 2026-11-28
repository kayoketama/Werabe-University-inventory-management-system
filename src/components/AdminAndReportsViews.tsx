import React, { useMemo, useState } from 'react';
import {
  BarChart3,
  CheckCircle2,
  Download,
  FileCode2,
  FileSpreadsheet,
  Moon,
  Printer,
  RotateCcw,
  Shield,
  Sun,
  Users,
  XCircle,
} from 'lucide-react';
import {
  AppUser,
  AuditLogEntry,
  Category,
  DamagedAsset,
  Department,
  Employee,
  InventoryAuditRecord,
  InventoryItem,
  IssuedAsset,
  LostAsset,
  PurchaseRecord,
  ReturnedAsset,
  StockTransaction,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
  UserRole,
} from '../types/inventory';
import { JAVA_PROJECT_MANIFEST } from '../data/seedData';
import { getReportSymbol, getUserRoleSymbol, SymbolTile } from './AssetSymbols';

const REPORT_TYPES = [
  'Complete Inventory Report',
  'Inventory by Department',
  'Inventory by Category',
  'Low Stock Report',
  'Out of Stock Report',
  'Stock In Report',
  'Stock Out Report',
  'Purchase Report',
  'Supplier Report',
  'Supplier Invoice Report',
  'Payment Report',
  'Outstanding Payables Report',
  'Issued Items Report',
  'Returned Items Report',
  'Damaged Items Report',
  'Lost Assets Report',
  'Inventory Valuation Report',
  'Department Inventory Report',
  'Employee Asset Assignment Report',
  'Audit Log Report',
] as const;

/* ============================================================================
 * 1. REPORTS VIEW (All 20 Institutional Reports + Multi-Filter + CSV/Excel/PDF)
 * ============================================================================ */
export const ReportsView: React.FC<{
  items: InventoryItem[];
  categories: Category[];
  departments: Department[];
  suppliers: Supplier[];
  employees: Employee[];
  purchases: PurchaseRecord[];
  invoices?: SupplierInvoice[];
  payments?: SupplierPayment[];
  transactions: StockTransaction[];
  issued: IssuedAsset[];
  returned: ReturnedAsset[];
  damaged: DamagedAsset[];
  lostAssets?: LostAsset[];
  audits?: InventoryAuditRecord[];
  auditLogs: AuditLogEntry[];
}> = ({
  items,
  categories,
  departments,
  suppliers,
  employees,
  purchases,
  invoices = [],
  payments = [],
  transactions,
  issued,
  returned,
  damaged,
  lostAssets = [],
  auditLogs,
}) => {
  const [selectedReport, setSelectedReport] = useState<string>(REPORT_TYPES[0]);
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [deptFilter, setDeptFilter] = useState<string>('ALL');
  const [catFilter, setCatFilter] = useState<string>('ALL');
  const [supFilter, setSupFilter] = useState<string>('ALL');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');

  const inRange = (d: string) => {
    if (startDate && d < startDate) return false;
    if (endDate && d > endDate) return false;
    return true;
  };

  const catName = (id: number) => categories.find((c) => c.id === id)?.name ?? '—';
  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';
  const supName = (id: number) => suppliers.find((s) => s.id === id)?.companyName ?? '—';
  const itemName = (id: number) => items.find((i) => i.id === id)?.itemName ?? '—';
  const empName = (id: number) => employees.find((e) => e.id === id)?.fullName ?? '—';

  const matchesItemFilters = (it: InventoryItem) => {
    if (deptFilter !== 'ALL' && it.departmentId !== Number(deptFilter)) return false;
    if (catFilter !== 'ALL' && it.categoryId !== Number(catFilter)) return false;
    if (supFilter !== 'ALL' && it.supplierId !== Number(supFilter)) return false;
    if (statusFilter !== 'ALL' && it.status.toLowerCase() !== statusFilter.toLowerCase()) return false;
    return true;
  };

  const { headers, rows } = useMemo(() => {
    switch (selectedReport) {
      case 'Complete Inventory Report':
        return {
          headers: ['Code', 'Item Name', 'Category', 'Department', 'Qty', 'Unit Price', 'Total Value', 'Status'],
          rows: items
            .filter((i) => inRange(i.dateAdded) && matchesItemFilters(i))
            .map((i) => [
              i.itemCode, i.itemName, catName(i.categoryId), deptName(i.departmentId),
              String(i.quantity), i.unitPrice.toFixed(2), (i.quantity * i.unitPrice).toFixed(2), i.status,
            ]),
        };
      case 'Inventory by Department':
      case 'Department Inventory Report':
        return {
          headers: ['Code', 'Department', 'Faculty', 'Item Count', 'Total Units', 'Total Value (ETB)'],
          rows: departments
            .filter((d) => deptFilter === 'ALL' || d.id === Number(deptFilter))
            .map((d) => {
              const deptItems = items.filter((i) => i.departmentId === d.id && matchesItemFilters(i));
              const units = deptItems.reduce((a, b) => a + b.quantity, 0);
              const val = deptItems.reduce((a, b) => a + b.quantity * b.unitPrice, 0);
              return [d.code, d.name, d.faculty, String(deptItems.length), String(units), val.toFixed(2)];
            }),
        };
      case 'Inventory by Category':
        return {
          headers: ['Category', 'Catalog Items', 'Total Units', 'Total Valuation (ETB)'],
          rows: categories
            .filter((c) => catFilter === 'ALL' || c.id === Number(catFilter))
            .map((c) => {
              const cItems = items.filter((i) => i.categoryId === c.id && matchesItemFilters(i));
              const units = cItems.reduce((a, b) => a + b.quantity, 0);
              const val = cItems.reduce((a, b) => a + b.quantity * b.unitPrice, 0);
              return [c.name, String(cItems.length), String(units), val.toFixed(2)];
            }),
        };
      case 'Low Stock Report':
        return {
          headers: ['Code', 'Item Name', 'Department', 'Qty', 'Min Level', 'Status'],
          rows: items
            .filter((i) => i.quantity <= i.minStockLevel && matchesItemFilters(i))
            .map((i) => [
              i.itemCode, i.itemName, deptName(i.departmentId), String(i.quantity), String(i.minStockLevel),
              i.quantity === 0 ? 'OUT OF STOCK' : 'LOW STOCK',
            ]),
        };
      case 'Out of Stock Report':
        return {
          headers: ['Code', 'Item Name', 'Category', 'Department', 'Last Updated'],
          rows: items
            .filter((i) => i.quantity === 0 && matchesItemFilters(i))
            .map((i) => [
              i.itemCode, i.itemName, catName(i.categoryId), deptName(i.departmentId), i.lastUpdated,
            ]),
        };
      case 'Stock In Report':
        return {
          headers: ['Date', 'Item', 'Qty', 'Reference', 'Performed By', 'Notes'],
          rows: transactions
            .filter((t) => t.type === 'STOCK_IN' && inRange(t.date))
            .map((t) => [t.date, itemName(t.itemId), String(t.quantity), t.referenceNumber, t.performedBy, t.notes]),
        };
      case 'Stock Out Report':
        return {
          headers: ['Date', 'Item', 'Qty', 'Reference', 'Purpose', 'Performed By'],
          rows: transactions
            .filter((t) => t.type === 'STOCK_OUT' && inRange(t.date))
            .map((t) => [t.date, itemName(t.itemId), String(t.quantity), t.referenceNumber, t.purpose ?? '—', t.performedBy]),
        };
      case 'Purchase Report':
        return {
          headers: ['PO #', 'Invoice #', 'Date', 'Supplier', 'Item', 'Qty', 'Total (ETB)', 'Workflow', 'Payment'],
          rows: purchases
            .filter((p) => inRange(p.purchaseDate) && (supFilter === 'ALL' || p.supplierId === Number(supFilter)))
            .map((p) => [
              p.poNumber || `PO-${p.id}`, p.invoiceNumber, p.purchaseDate, supName(p.supplierId), itemName(p.itemId),
              String(p.quantity), p.totalAmount.toFixed(2), p.workflowStatus || 'Received', p.paymentStatus,
            ]),
        };
      case 'Supplier Report':
        return {
          headers: ['Company Name', 'TIN', 'Contact', 'Bank & Account', 'Invoices', 'Total Purchased', 'Paid', 'Remaining', 'Status'],
          rows: suppliers
            .filter((s) => supFilter === 'ALL' || s.id === Number(supFilter))
            .map((s) => {
              const sInvs = invoices.filter((i) => i.supplierId === s.id && i.paymentStatus !== 'CANCELLED');
              const tot = sInvs.reduce((a, b) => a + b.totalAmount, 0);
              const pd = sInvs.reduce((a, b) => a + b.paidAmount, 0);
              const rem = sInvs.reduce((a, b) => a + b.remainingAmount, 0);
              return [
                s.companyName, s.tin, `${s.contactPerson} (${s.phone})`,
                s.bankName ? `${s.bankName} ${s.bankAccount || ''}` : '—',
                String(sInvs.length), tot.toFixed(2), pd.toFixed(2), rem.toFixed(2), s.status,
              ];
            }),
        };
      case 'Supplier Invoice Report':
        return {
          headers: ['Invoice #', 'Supplier', 'Invoice Date', 'Due Date', 'Total (ETB)', 'Paid (ETB)', 'Remaining (ETB)', 'Status'],
          rows: invoices
            .filter((i) => inRange(i.invoiceDate) && (supFilter === 'ALL' || i.supplierId === Number(supFilter)) && (statusFilter === 'ALL' || i.paymentStatus === statusFilter))
            .map((i) => [
              i.invoiceNumber, supName(i.supplierId), i.invoiceDate, i.dueDate,
              i.totalAmount.toFixed(2), i.paidAmount.toFixed(2), i.remainingAmount.toFixed(2), i.paymentStatus,
            ]),
        };
      case 'Payment Report':
        return {
          headers: ['Payment ID', 'Invoice #', 'Supplier', 'Date', 'Method', 'Reference', 'Amount (ETB)', 'Recorded By'],
          rows: payments
            .filter((p) => inRange(p.paymentDate) && (supFilter === 'ALL' || p.supplierId === Number(supFilter)))
            .map((p) => {
              const invNo = invoices.find((i) => i.id === p.invoiceId)?.invoiceNumber ?? `#${p.invoiceId}`;
              return [p.paymentNumber, invNo, supName(p.supplierId), p.paymentDate, p.paymentMethod, p.referenceNumber, p.amount.toFixed(2), p.recordedBy];
            }),
        };
      case 'Outstanding Payables Report':
        return {
          headers: ['Invoice #', 'Supplier', 'Due Date', 'Total (ETB)', 'Paid (ETB)', 'Outstanding (ETB)', 'Status'],
          rows: invoices
            .filter((i) => i.remainingAmount > 0 && i.paymentStatus !== 'CANCELLED' && (supFilter === 'ALL' || i.supplierId === Number(supFilter)))
            .map((i) => [
              i.invoiceNumber, supName(i.supplierId), i.dueDate,
              i.totalAmount.toFixed(2), i.paidAmount.toFixed(2), i.remainingAmount.toFixed(2), i.paymentStatus,
            ]),
        };
      case 'Issued Items Report':
        return {
          headers: ['Asset Code', 'Item', 'Employee', 'Department', 'Qty', 'Issue Date', 'Due Date', 'Status'],
          rows: issued
            .filter((i) => inRange(i.issueDate) && (deptFilter === 'ALL' || i.departmentId === Number(deptFilter)) && (statusFilter === 'ALL' || i.status === statusFilter))
            .map((i) => [
              i.assetCode || `AST-WRU-${String(i.id).padStart(4, '0')}`, itemName(i.itemId), empName(i.employeeId),
              deptName(i.departmentId), String(i.quantity), i.issueDate, i.expectedReturnDate, i.status,
            ]),
        };
      case 'Employee Asset Assignment Report':
        return {
          headers: ['Employee', 'Department', 'Asset Code', 'Item', 'Qty', 'Issue Date', 'Due Date', 'Status'],
          rows: employees.flatMap((emp) =>
            issued
              .filter((a) => a.employeeId === emp.id && (deptFilter === 'ALL' || emp.departmentId === Number(deptFilter)))
              .map((a) => [
                emp.fullName, deptName(emp.departmentId), a.assetCode || `#${a.id}`,
                itemName(a.itemId), String(a.quantity), a.issueDate, a.expectedReturnDate, a.status,
              ])
          ),
        };
      case 'Returned Items Report':
        return {
          headers: ['Return ID', 'Issue #', 'Item', 'Returned By', 'Date', 'Before', 'After', 'Remarks'],
          rows: returned
            .filter((r) => inRange(r.returnDate))
            .map((r) => [`#${r.id}`, `#${r.issueId}`, itemName(r.itemId), empName(r.returnedByEmployeeId), r.returnDate, r.conditionBefore, r.conditionAfter, r.remarks]),
        };
      case 'Damaged Items Report':
        return {
          headers: ['Asset Code', 'Item', 'Qty', 'Type', 'Action', 'Status', 'Date', 'Est. Loss (ETB)'],
          rows: damaged
            .filter((d) => inRange(d.date))
            .map((d) => [
              d.assetCode || `DMG-${d.id}`, itemName(d.itemId), String(d.quantity), d.damageType,
              d.actionTaken, d.status || 'Reported', d.date, d.estimatedLoss.toFixed(2),
            ]),
        };
      case 'Lost Assets Report':
        return {
          headers: ['Lost Code', 'Asset Code', 'Item', 'Qty', 'Assigned To', 'Department', 'Date', 'Value (ETB)', 'Investigation Status'],
          rows: lostAssets
            .filter((l) => inRange(l.reportedDate))
            .map((l) => [
              l.lostCode, l.assetCode, itemName(l.itemId), String(l.quantity),
              l.employeeId ? empName(l.employeeId) : 'Store',
              l.departmentId ? deptName(l.departmentId) : 'Central Store',
              l.reportedDate, l.estimatedValue.toFixed(2), l.investigationStatus,
            ]),
        };
      case 'Inventory Valuation Report':
        return {
          headers: ['Code', 'Item Name', 'Department', 'Qty', 'Unit Price (ETB)', 'Total Valuation (ETB)'],
          rows: [...items]
            .filter(matchesItemFilters)
            .sort((a, b) => b.quantity * b.unitPrice - a.quantity * a.unitPrice)
            .map((i) => [
              i.itemCode, i.itemName, deptName(i.departmentId), String(i.quantity),
              i.unitPrice.toFixed(2), (i.quantity * i.unitPrice).toFixed(2),
            ]),
        };
      default:
        return {
          headers: ['Date', 'Time', 'User', 'Action', 'Record', 'Description', 'Device / Workstation'],
          rows: auditLogs
            .filter((l) => inRange(l.date))
            .map((l) => [l.date, l.time, l.username, l.action, l.record || '—', l.description, l.deviceInfo || 'Web Console']),
        };
    }
  }, [selectedReport, startDate, endDate, deptFilter, catFilter, supFilter, statusFilter, items, categories, departments, suppliers, employees, purchases, invoices, payments, transactions, issued, returned, damaged, lostAssets, auditLogs]);

  const exportCsv = () => {
    const csv = [headers, ...rows]
      .map((r) => r.map((c) => `"${c.replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${selectedReport.toLowerCase().replace(/\s+/g, '_')}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const exportExcel = () => {
    const escXml = (s: string) =>
      s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    const headerRow = `<Row>${headers.map((h) => `<Cell><Data ss:Type="String">${escXml(h)}</Data></Cell>`).join('')}</Row>`;
    const dataRows = rows
      .map((r) => `<Row>${r.map((c) => `<Cell><Data ss:Type="String">${escXml(c)}</Data></Cell>`).join('')}</Row>`)
      .join('');
    const xml = `<?xml version="1.0"?><?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
<Worksheet ss:Name="WerabeReport"><Table>${headerRow}${dataRows}</Table></Worksheet></Workbook>`;
    const blob = new Blob([xml], { type: 'application/vnd.ms-excel;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${selectedReport.toLowerCase().replace(/\s+/g, '_')}.xls`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="space-y-5 animate-page-in">
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
            <BarChart3 className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">Enterprise Inventory &amp; Procurement Reports</h1>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              20 real-time institutional reports with multi-dimensional filtering, CSV, Excel, and PDF export
            </p>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2 no-print">
          <button onClick={exportCsv} className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-3.5 py-2.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/80 whitespace-nowrap shrink-0 cursor-pointer">
            <Download className="h-3.5 w-3.5" /> Export CSV
          </button>
          <button onClick={exportExcel} className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-200 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/40 px-3.5 py-2.5 text-xs font-semibold text-emerald-700 dark:text-emerald-300 hover:bg-emerald-100 whitespace-nowrap shrink-0 cursor-pointer">
            <FileSpreadsheet className="h-3.5 w-3.5" /> Export Excel
          </button>
          <button onClick={() => window.print()} className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 px-4 py-2.5 text-xs font-semibold text-white shadow-sm whitespace-nowrap shrink-0 cursor-pointer">
            <Printer className="h-3.5 w-3.5" /> Print / Save PDF
          </button>
        </div>
      </div>

      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3 text-xs no-print">
        <div className="lg:col-span-2">
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Report Template (20 Available)</label>
          <select value={selectedReport} onChange={(e) => setSelectedReport(e.target.value)} className="wru-input font-medium">
            {REPORT_TYPES.map((r) => <option key={r} value={r}>{r}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Department</label>
          <select value={deptFilter} onChange={(e) => setDeptFilter(e.target.value)} className="wru-input">
            <option value="ALL">All Departments</option>
            {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Category</label>
          <select value={catFilter} onChange={(e) => setCatFilter(e.target.value)} className="wru-input">
            <option value="ALL">All Categories</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Supplier</label>
          <select value={supFilter} onChange={(e) => setSupFilter(e.target.value)} className="wru-input">
            <option value="ALL">All Suppliers</option>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.companyName}</option>)}
          </select>
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Status</label>
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)} className="wru-input">
            <option value="ALL">All Statuses</option>
            <option value="Available">Available</option>
            <option value="Low Stock">Low Stock</option>
            <option value="Out of Stock">Out of Stock</option>
            <option value="PAID">PAID</option>
            <option value="UNPAID">UNPAID</option>
            <option value="OVERDUE">OVERDUE</option>
            <option value="Active">Active</option>
            <option value="Overdue">Overdue</option>
          </select>
        </div>
        <div className="lg:col-span-2">
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">From Date</label>
          <input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} className="wru-input" />
        </div>
        <div className="lg:col-span-2">
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">To Date</label>
          <input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} className="wru-input" />
        </div>
        <div className="lg:col-span-2 flex items-end">
          {(startDate || endDate || deptFilter !== 'ALL' || catFilter !== 'ALL' || supFilter !== 'ALL' || statusFilter !== 'ALL') && (
            <button
              onClick={() => {
                setStartDate('');
                setEndDate('');
                setDeptFilter('ALL');
                setCatFilter('ALL');
                setSupFilter('ALL');
                setStatusFilter('ALL');
              }}
              className="inline-flex items-center gap-1 rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-sky-700 dark:text-cyan-400 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
            >
              <RotateCcw className="h-3.5 w-3.5" /> Reset Filters
            </button>
          )}
        </div>
      </div>

      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 dark:border-slate-800 pb-3 text-xs text-slate-500 dark:text-slate-400">
          <div className="flex items-center gap-2.5">
            <SymbolTile spec={getReportSymbol(selectedReport)} size="sm" />
            <span className="font-bold text-slate-900 dark:text-white">WERABE UNIVERSITY — {selectedReport}</span>
          </div>
          <span className="font-mono tabular-nums font-semibold text-sky-700 dark:text-cyan-300">{rows.length} record(s)</span>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                {headers.map((h) => <th key={h} className="py-3 px-3 font-semibold whitespace-nowrap">{h}</th>)}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {rows.length === 0 ? (
                <tr><td colSpan={headers.length} className="py-10 text-center text-slate-500">No matching records for this report filter.</td></tr>
              ) : (
                rows.map((r, i) => (
                  <tr key={i} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    {r.map((cell, j) => <td key={j} className="py-3 px-3 text-slate-700 dark:text-slate-300 font-mono tabular-nums">{cell}</td>)}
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

/* ============================================================================
 * 2. USERS & RBAC VIEW
 * ============================================================================ */
export const UsersView: React.FC<{
  users: AppUser[];
  departments: Department[];
  onSaveUser: (u: Omit<AppUser, 'id'> & { id?: number }) => string | null;
}> = ({ users, departments, onSaveUser }) => {
  const [editingId, setEditingId] = useState<number | null>(null);
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [departmentId, setDepartmentId] = useState<string>(departments[0] ? String(departments[0].id) : '');
  const [role, setRole] = useState<UserRole>('STAFF');
  const [status, setStatus] = useState<AppUser['status']>('Active');
  const [err, setErr] = useState('');

  const deptName = (id: number | null) => departments.find((d) => d.id === id)?.name ?? 'All / Central';

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!username.trim() || !fullName.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setErr('Please enter username, full name, and a valid email address.');
      return;
    }
    const res = onSaveUser({
      id: editingId ?? undefined,
      username: username.trim(),
      fullName: fullName.trim(),
      email: email.trim(),
      phone: phone.trim(),
      departmentId: departmentId ? Number(departmentId) : null,
      role,
      status,
    });
    if (res) { setErr(res); return; }
    setEditingId(null); setUsername(''); setFullName(''); setEmail(''); setPhone('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
            <Users className="h-4 w-4" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-white">System Users &amp; Role-Based Access</h2>
            <p className="text-xs text-slate-500 dark:text-slate-400">Manage institutional credentials and RBAC role assignments</p>
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Username</th>
                <th className="py-3 px-3 font-semibold">Full Name &amp; Email</th>
                <th className="py-3 px-3 font-semibold">Role</th>
                <th className="py-3 px-3 font-semibold">Department</th>
                <th className="py-3 px-3 font-semibold">Status</th>
                <th className="py-3 px-3 font-semibold text-right">Edit</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {users.map((u) => (
                <tr key={u.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3 font-mono font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                    <div className="flex items-center gap-2.5">
                      <SymbolTile spec={getUserRoleSymbol(u.role)} size="sm" />
                      <span>{u.username}</span>
                    </div>
                  </td>
                  <td className="py-3 px-3">
                    <div className="font-semibold text-slate-900 dark:text-white">{u.fullName}</div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">{u.email}</div>
                  </td>
                  <td className="py-3 px-3 font-mono text-sky-700 dark:text-cyan-400 whitespace-nowrap">{u.role}</td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{deptName(u.departmentId)}</td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    <span className={`inline-flex items-center gap-1 font-semibold ${u.status === 'Active' ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-600 dark:text-red-400'}`}>
                      {u.status === 'Active' ? <CheckCircle2 className="h-3.5 w-3.5" /> : <XCircle className="h-3.5 w-3.5" />}
                      {u.status}
                    </span>
                  </td>
                  <td className="py-3 px-3 text-right">
                    <button onClick={() => { setEditingId(u.id); setUsername(u.username); setFullName(u.fullName); setEmail(u.email); setPhone(u.phone); setDepartmentId(u.departmentId ? String(u.departmentId) : ''); setRole(u.role); setStatus(u.status); setErr(''); }} className="font-semibold text-sky-700 dark:text-cyan-400 hover:underline cursor-pointer">
                      Select
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">{editingId ? 'Update User Role & Status' : 'Create User Account'}</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Assign permissions and departmental scope</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Username *</label>
          <input value={username} disabled={Boolean(editingId)} onChange={(e) => setUsername(e.target.value)} placeholder="e.g. store_officer" className="wru-input font-mono disabled:opacity-60" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Full Name *</label>
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Full Name" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Email (@wru.edu.et) *</label>
          <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="user@wru.edu.et" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Phone</label>
          <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+251-..." className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">System Role *</label>
          <select value={role} onChange={(e) => setRole(e.target.value as UserRole)} className="wru-input font-mono">
            <option value="ADMIN">ADMIN</option>
            <option value="INVENTORY_MANAGER">INVENTORY_MANAGER</option>
            <option value="DEPARTMENT_MANAGER">DEPARTMENT_MANAGER</option>
            <option value="STAFF">STAFF</option>
          </select>
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department</label>
            <select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} className="wru-input">
              <option value="">Central Administration</option>
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Status</label>
            <select value={status} onChange={(e) => setStatus(e.target.value as AppUser['status'])} className="wru-input">
              <option value="Active">Active</option><option value="Inactive">Inactive</option><option value="Locked">Locked</option>
            </select>
          </div>
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <div className="flex gap-2 pt-1">
          <button type="submit" className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">Save User</button>
          {editingId && <button type="button" onClick={() => { setEditingId(null); setUsername(''); setFullName(''); setEmail(''); setPhone(''); setErr(''); }} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">Clear</button>}
        </div>
      </form>
    </div>
  );
};

/* ============================================================================
 * 3. SETTINGS & AUDIT LOGS VIEW
 * ============================================================================ */
export const SettingsView: React.FC<{
  currentUser: AppUser;
  darkMode: boolean;
  onToggleDarkMode: () => void;
  auditLogs: AuditLogEntry[];
  onResetDemoData: () => void;
}> = ({ currentUser, darkMode, onToggleDarkMode, auditLogs, onResetDemoData }) => {
  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4 h-fit text-xs">
        <div className="flex items-center gap-2.5 border-b border-slate-100 dark:border-slate-800 pb-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
            <Shield className="h-4 w-4" />
          </div>
          <div>
            <h3 className="text-sm font-bold text-slate-900 dark:text-white">Workspace Preferences</h3>
            <p className="text-[11px] text-slate-500 dark:text-slate-400">Session identity &amp; appearance</p>
          </div>
        </div>
        <div className="rounded-xl border border-slate-200/80 dark:border-slate-800 bg-slate-50/80 dark:bg-slate-950/60 p-3.5 space-y-1.5 text-slate-600 dark:text-slate-300">
          <div>Signed in as <span className="font-bold text-slate-900 dark:text-white">{currentUser.fullName}</span></div>
          <div>Username: <span className="font-mono text-slate-800 dark:text-slate-200">{currentUser.username}</span></div>
          <div>Role: <span className="font-mono font-semibold text-sky-700 dark:text-cyan-400">{currentUser.role}</span></div>
        </div>
        <button onClick={onToggleDarkMode} className="w-full inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 dark:border-slate-700 py-2.5 font-semibold text-slate-800 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors cursor-pointer">
          {darkMode ? <Sun className="h-4 w-4 text-amber-400" /> : <Moon className="h-4 w-4 text-sky-700" />}
          Switch to {darkMode ? 'Light' : 'Dark'} Theme
        </button>
        <button onClick={onResetDemoData} className="w-full inline-flex items-center justify-center gap-2 rounded-xl border border-red-200 dark:border-red-900/60 py-2.5 font-semibold text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/40 transition-colors cursor-pointer">
          <RotateCcw className="h-4 w-4" />
          Reset Preview Dataset to Seed State
        </button>
      </div>

      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div>
          <h2 className="text-lg font-bold text-slate-900 dark:text-white">Security &amp; Activity Audit Log</h2>
          <p className="text-xs text-slate-500 dark:text-slate-400">Immutable operational audit trail for authentication, inventory, procurement, and payment actions</p>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Date &amp; Time</th>
                <th className="py-3 px-3 font-semibold">User</th>
                <th className="py-3 px-3 font-semibold">Action &amp; Record</th>
                <th className="py-3 px-3 font-semibold">Description &amp; Device</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {auditLogs.map((l) => (
                <tr key={l.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3 font-mono text-slate-500 dark:text-slate-400 whitespace-nowrap">{l.date} {l.time}</td>
                  <td className="py-3 px-3 font-mono font-semibold text-slate-800 dark:text-slate-200 whitespace-nowrap">{l.username}</td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    <div className="font-mono font-semibold text-sky-700 dark:text-cyan-400">{l.action}</div>
                    {l.record && <div className="font-mono text-[10px] text-slate-500">{l.record}</div>}
                  </td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300">
                    <div>{l.description}</div>
                    {l.deviceInfo && <div className="text-[10px] font-mono text-slate-400 mt-0.5">{l.deviceInfo}</div>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

/* ============================================================================
 * 4. JAVA 21 / JAVAFX / MYSQL ARCHITECTURE & FILE MANIFEST VIEW
 * ============================================================================ */
export const JavaArchitectureView: React.FC = () => (
  <div className="space-y-5 animate-page-in">
    <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
        Java 21, JavaFX &amp; MySQL Codebase Manifest
      </h1>
      <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
        Complete Maven MVC project generated in the workspace repository ready for JDK 21 &amp; MySQL 8 execution
      </p>
    </div>

    <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 dark:border-slate-800 pb-3 text-xs">
        <div className="flex items-center gap-2 font-bold text-slate-900 dark:text-white">
          <FileCode2 className="h-4 w-4 text-sky-600 dark:text-cyan-400" />
          Quick Launch Commands (Local Machine with JDK 21 + MySQL 8)
        </div>
        <span className="font-mono font-semibold text-sky-700 dark:text-cyan-400">mvn clean javafx:run</span>
      </div>
      <pre className="rounded-xl bg-slate-950 p-4 text-xs font-mono text-cyan-200 overflow-x-auto leading-relaxed">
{`# 1. Import normalized MySQL 8 schema & Werabe University seed data
mysql -u root -p < database/werabe_inventory.sql

# 2. Configure JDBC credentials
cp src/main/resources/config/db.properties.example src/main/resources/config/db.properties

# 3. Compile, run JUnit 5 tests, and launch the JavaFX desktop application
mvn test
mvn clean javafx:run`}
      </pre>

      <div className="overflow-x-auto wru-scroll">
        <table className="w-full text-left text-xs">
          <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
            <tr>
              <th className="py-3 px-3 font-semibold">Workspace Path</th>
              <th className="py-3 px-3 font-semibold">Architecture Layer</th>
              <th className="py-3 px-3 font-semibold">Contents &amp; Responsibilities</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
            {JAVA_PROJECT_MANIFEST.map((entry) => (
              <tr key={entry.path} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                <td className="py-3 px-3 font-mono font-semibold text-sky-700 dark:text-cyan-400 whitespace-nowrap">{entry.path}</td>
                <td className="py-3 px-3 font-semibold text-slate-900 dark:text-white whitespace-nowrap">{entry.layer}</td>
                <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{entry.summary}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  </div>
);
