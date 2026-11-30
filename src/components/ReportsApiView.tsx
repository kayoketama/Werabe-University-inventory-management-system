import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, BarChart3, Download, FileSpreadsheet, Printer, RefreshCw } from 'lucide-react';
import {
  REPORT_LABELS,
  REPORT_SLUGS,
  getReport,
  getReportDashboard,
  type ReportSlug,
} from '../api/reports';
import { describeApiError, isApiError } from '../api/client';
import { hasPermission } from '../api/session';
import type { DashboardResponse, ReportResponse } from '../types/api';

type Selection = 'dashboard' | ReportSlug;

const SELECTIONS: Selection[] = ['dashboard', ...REPORT_SLUGS];

const SELECTION_LABELS: Record<Selection, string> = {
  dashboard: 'Report Dashboard (Summary)',
  ...REPORT_LABELS,
};

/** Maps the dashboard DTO into the same tabular shape used by other reports. */
function dashboardToTable(dto: DashboardResponse): ReportResponse {
  return {
    reportType: 'Report Dashboard',
    headers: ['Metric', 'Value'],
    rows: [
      ['Total Items', String(dto.totalItems)],
      ['Available Items', String(dto.availableItems)],
      ['Issued Items', String(dto.issuedItems)],
      ['Low Stock Items', String(dto.lowStockItems)],
      ['Damaged Items', String(dto.damagedItems)],
      ['Total Departments', String(dto.totalDepartments)],
      ['Total Suppliers', String(dto.totalSuppliers)],
      ['Total Inventory Value', String(dto.totalInventoryValue)],
    ],
    rowCount: 8,
  };
}

export const ReportsApiView: React.FC = () => {
  const [selected, setSelected] = useState<Selection>('dashboard');
  const [report, setReport] = useState<ReportResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [forbidden, setForbidden] = useState(false);

  const mayExport = useMemo(() => hasPermission('REPORTS_EXPORT'), []);

  const load = useCallback(async (selection: Selection) => {
    setLoading(true);
    setError(null);
    setForbidden(false);
    setReport(null);
    try {
      const result = selection === 'dashboard'
        ? dashboardToTable(await getReportDashboard())
        : await getReport(selection);
      setReport(result);
    } catch (caught) {
      if (isApiError(caught, 403)) {
        setForbidden(true);
        setError('Access denied: you do not have permission to export reports.');
      } else if (isApiError(caught, 401)) {
        setError('Your session has expired. Please sign in again.');
      } else {
        setError(describeApiError(caught));
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load(selected);
  }, [selected, load]);

  const exportCsv = () => {
    if (!report) return;
    const csv = [report.headers, ...report.rows]
      .map((row) => row.map((cell) => `"${cell.replace(/"/g, '""')}"`).join(','))
      .join('\n');
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8;' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `${selected}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const exportExcel = () => {
    if (!report) return;
    const esc = (value: string) =>
      value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    const row = (cells: string[]) =>
      `<Row>${cells.map((cell) => `<Cell><Data ss:Type="String">${esc(cell)}</Data></Cell>`).join('')}</Row>`;
    const xml = `<?xml version="1.0"?><?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
<Worksheet ss:Name="WerabeReport"><Table>${row(report.headers)}${report.rows.map(row).join('')}</Table></Worksheet></Workbook>`;
    const url = URL.createObjectURL(new Blob([xml], { type: 'application/vnd.ms-excel;charset=utf-8;' }));
    const link = document.createElement('a');
    link.href = url;
    link.download = `${selected}.xls`;
    link.click();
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
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
              Enterprise Inventory &amp; Procurement Reports
            </h1>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              Reports are produced by the inventory server from live database records
            </p>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2 no-print">
          <button onClick={exportCsv} disabled={!report} className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 px-3.5 py-2.5 text-xs font-semibold text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/80 disabled:opacity-50 whitespace-nowrap shrink-0 cursor-pointer">
            <Download className="h-3.5 w-3.5" /> Export CSV
          </button>
          <button onClick={exportExcel} disabled={!report} className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-200 dark:border-emerald-800 bg-emerald-50 dark:bg-emerald-950/40 px-3.5 py-2.5 text-xs font-semibold text-emerald-700 dark:text-emerald-300 hover:bg-emerald-100 disabled:opacity-50 whitespace-nowrap shrink-0 cursor-pointer">
            <FileSpreadsheet className="h-3.5 w-3.5" /> Export Excel
          </button>
          <button onClick={() => window.print()} disabled={!report} className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 px-4 py-2.5 text-xs font-semibold text-white shadow-sm disabled:opacity-50 whitespace-nowrap shrink-0 cursor-pointer">
            <Printer className="h-3.5 w-3.5" /> Print / Save PDF
          </button>
        </div>
      </div>

      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 sm:p-5 grid grid-cols-1 gap-3 text-xs no-print">
        <div className="lg:col-span-2">
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Report Template</label>
          <select value={selected} onChange={(e) => setSelected(e.target.value as Selection)} className="wru-input font-medium">
            {SELECTIONS.map((slug) => <option key={slug} value={slug}>{SELECTION_LABELS[slug]}</option>)}
          </select>
        </div>
        <p className="text-[11px] text-slate-500 dark:text-slate-400">
          The server API does not support date, department, category, supplier or status filters, so no
          filter values are sent. Only reports returned by the server are shown.
        </p>
      </div>

      {!mayExport && !forbidden && (
        <div className="rounded-xl border border-amber-200 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/40 px-4 py-3 text-xs font-medium text-amber-800 dark:text-amber-300">
          Your account may not be authorised to export reports. The server will still decide access.
        </div>
      )}

      <div className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 dark:border-slate-800 pb-3 text-xs text-slate-500 dark:text-slate-400">
          <div className="flex items-center gap-2.5">
            <span className="font-bold text-slate-900 dark:text-white">
              WERABE UNIVERSITY — {SELECTION_LABELS[selected]}
            </span>
          </div>
          <div className="flex items-center gap-3">
            {report && <span className="font-mono tabular-nums font-semibold text-sky-700 dark:text-cyan-300">{report.rowCount} record(s)</span>}
            <button onClick={() => void load(selected)} className="inline-flex items-center gap-1 font-semibold text-sky-700 dark:text-cyan-400 hover:underline cursor-pointer">
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </button>
          </div>
        </div>

        {loading && (
          <div className="py-10 text-center text-sm font-semibold text-slate-600 dark:text-slate-300">Loading...</div>
        )}

        {!loading && error && (
          <div className={`rounded-xl border px-4 py-3 text-xs font-medium ${forbidden ? 'border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 text-red-700 dark:text-red-300' : 'border-amber-200 dark:border-amber-800 bg-amber-50 dark:bg-amber-950/40 text-amber-800 dark:text-amber-300'}`}>
            <div className="flex items-center gap-2">
              <AlertTriangle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          </div>
        )}

        {!loading && !error && report && report.rows.length === 0 && (
          <div className="py-10 text-center text-sm text-slate-500">No data available.</div>
        )}

        {!loading && !error && report && report.rows.length > 0 && (
          <div className="overflow-x-auto wru-scroll">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
                <tr>
                  {report.headers.map((heading) => (
                    <th key={heading} className="py-3 px-3 font-semibold whitespace-nowrap">{heading}</th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
                {report.rows.map((cells, rowIndex) => (
                  <tr key={rowIndex} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    {cells.map((cell, cellIndex) => (
                      <td key={cellIndex} className="py-3 px-3 text-slate-700 dark:text-slate-300 font-mono tabular-nums">{cell}</td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
