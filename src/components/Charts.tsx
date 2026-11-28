import React, { useState } from 'react';

interface ChartDatum {
  label: string;
  value: number;
}

export const DepartmentBarChart: React.FC<{ data: ChartDatum[] }> = ({ data }) => {
  const [hovered, setHovered] = useState<number | null>(null);
  const maxVal = Math.max(1, ...data.map((d) => d.value));
  const total = Math.max(1, data.reduce((acc, d) => acc + d.value, 0));

  if (data.length === 0) {
    return <p className="py-8 text-center text-xs text-slate-500">No departmental inventory records available.</p>;
  }

  return (
    <div className="space-y-3.5">
      {data.map((d, idx) => {
        const pct = Math.round((d.value / maxVal) * 100);
        const share = Math.round((d.value / total) * 100);
        const isActive = hovered === idx;
        return (
          <div
            key={d.label}
            onMouseEnter={() => setHovered(idx)}
            onMouseLeave={() => setHovered(null)}
            className="rounded-lg p-1.5 -mx-1.5 transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/40"
          >
            <div className="mb-1.5 flex items-center justify-between gap-3 text-xs">
              <span className="truncate font-medium text-slate-700 dark:text-slate-200">
                {d.label}
              </span>
              <span className="font-mono tabular-nums text-slate-600 dark:text-slate-300 whitespace-nowrap shrink-0">
                <strong className="font-semibold text-slate-900 dark:text-white">{d.value.toLocaleString()}</strong> units · {share}%
              </span>
            </div>
            <div className="h-2.5 w-full overflow-hidden rounded-md bg-slate-100 dark:bg-slate-800/90">
              <div
                className="h-full rounded-md transition-all duration-300"
                style={{
                  width: `${Math.max(4, pct)}%`,
                  background: isActive
                    ? 'linear-gradient(90deg, #0284c7 0%, #06b6d4 100%)'
                    : 'linear-gradient(90deg, #0b2c66 0%, #0284c7 100%)',
                }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
};

export const CategoryValueBarChart: React.FC<{ data: ChartDatum[] }> = ({ data }) => {
  const [hovered, setHovered] = useState<number | null>(null);
  const maxVal = Math.max(1, ...data.map((d) => d.value));
  const total = Math.max(1, data.reduce((acc, d) => acc + d.value, 0));

  if (data.length === 0) {
    return <p className="py-8 text-center text-xs text-slate-500">No valuation data available.</p>;
  }

  return (
    <div className="space-y-3">
      {data.slice(0, 7).map((d, idx) => {
        const pct = Math.round((d.value / maxVal) * 100);
        const share = Math.round((d.value / total) * 100);
        const isActive = hovered === idx;
        return (
          <div
            key={d.label}
            onMouseEnter={() => setHovered(idx)}
            onMouseLeave={() => setHovered(null)}
            className="rounded-lg p-1.5 -mx-1.5 transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/40"
          >
            <div className="mb-1 flex items-center justify-between gap-2 text-xs">
              <span className="truncate font-medium text-slate-700 dark:text-slate-200">{d.label}</span>
              <span className="font-mono tabular-nums text-slate-600 dark:text-slate-300 shrink-0">
                <strong className="font-semibold text-slate-900 dark:text-white">
                  ETB {d.value.toLocaleString()}
                </strong>{' '}
                · {share}%
              </span>
            </div>
            <div className="h-2.5 w-full overflow-hidden rounded-md bg-slate-100 dark:bg-slate-800">
              <div
                className="h-full rounded-md transition-all duration-300"
                style={{
                  width: `${Math.max(4, pct)}%`,
                  background: isActive
                    ? 'linear-gradient(90deg, #9e6612 0%, #f59e0b 100%)'
                    : 'linear-gradient(90deg, #0d9488 0%, #14b8a6 100%)',
                }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
};

export const AssetHealthComparisonChart: React.FC<{
  available: number;
  issued: number;
  damaged: number;
  lost: number;
}> = ({ available, issued, damaged, lost }) => {
  const rows = [
    { label: 'Available in Store', value: available, color: '#16a34a', tone: 'text-emerald-700 dark:text-emerald-400' },
    { label: 'Active Issued Assets', value: issued, color: '#0284c7', tone: 'text-sky-700 dark:text-cyan-400' },
    { label: 'Damaged Units', value: damaged, color: '#d97706', tone: 'text-amber-700 dark:text-amber-400' },
    { label: 'Lost / Missing Units', value: lost, color: '#dc2626', tone: 'text-red-700 dark:text-red-400' },
  ];
  const total = Math.max(1, rows.reduce((a, r) => a + r.value, 0));

  return (
    <div className="space-y-4">
      <div className="flex h-4 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-slate-800 p-0.5">
        {rows.map((r) => {
          const pct = (r.value / total) * 100;
          if (pct <= 0) return null;
          return (
            <div
              key={r.label}
              title={`${r.label}: ${r.value}`}
              style={{ width: `${pct}%`, backgroundColor: r.color }}
              className="h-full first:rounded-l-full last:rounded-r-full transition-all duration-300"
            />
          );
        })}
      </div>

      <div className="grid grid-cols-2 gap-3">
        {rows.map((r) => {
          const share = Math.round((r.value / total) * 100);
          return (
            <div
              key={r.label}
              className="rounded-xl border border-slate-200/80 dark:border-slate-800 bg-slate-50/70 dark:bg-slate-900/60 p-3"
            >
              <div className="flex items-center gap-2">
                <span className="h-2.5 w-2.5 rounded-full shrink-0" style={{ backgroundColor: r.color }} />
                <span className="text-[11px] font-medium text-slate-600 dark:text-slate-300 truncate">
                  {r.label}
                </span>
              </div>
              <div className="mt-1.5 flex items-baseline justify-between">
                <span className={`text-lg font-bold font-mono tabular-nums ${r.tone}`}>
                  {r.value.toLocaleString()}
                </span>
                <span className="text-[11px] font-mono text-slate-500">{share}%</span>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

const PALETTE = ['#0b2c66', '#0284c7', '#06b6d4', '#16a34a', '#d97706', '#0d9488', '#4f46e5'];

export const CategoryDonutChart: React.FC<{ data: ChartDatum[] }> = ({ data }) => {
  const [hovered, setHovered] = useState<number | null>(null);
  const total = Math.max(1, data.reduce((acc, d) => acc + d.value, 0));
  const radius = 58;
  const circumference = 2 * Math.PI * radius;
  let cumulative = 0;

  if (data.length === 0) {
    return <p className="py-8 text-center text-xs text-slate-500">No category inventory data available.</p>;
  }

  return (
    <div className="flex flex-col sm:flex-row items-center gap-6">
      <div className="relative h-44 w-44 shrink-0">
        <svg viewBox="0 0 160 160" className="h-full w-full -rotate-90 drop-shadow-xs">
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="none"
            stroke="currentColor"
            strokeWidth="18"
            className="text-slate-100 dark:text-slate-800"
          />
          {data.map((d, idx) => {
            const fraction = d.value / total;
            const dash = fraction * circumference;
            const offset = cumulative * circumference;
            cumulative += fraction;
            return (
              <circle
                key={d.label}
                cx="80"
                cy="80"
                r={radius}
                fill="none"
                stroke={PALETTE[idx % PALETTE.length]}
                strokeWidth={hovered === idx ? 22 : 18}
                strokeDasharray={`${dash} ${circumference - dash}`}
                strokeDashoffset={-offset}
                className="cursor-pointer transition-all duration-200"
                onMouseEnter={() => setHovered(idx)}
                onMouseLeave={() => setHovered(null)}
              />
            );
          })}
        </svg>
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center text-center px-4">
          <span className="text-xl font-bold font-mono tabular-nums text-slate-900 dark:text-white">
            {hovered !== null ? data[hovered]?.value.toLocaleString() : total.toLocaleString()}
          </span>
          <span className="text-[11px] font-medium text-slate-500 dark:text-slate-400 max-w-[92px] truncate">
            {hovered !== null ? data[hovered]?.label : 'Total Units'}
          </span>
        </div>
      </div>

      <div className="grid w-full grid-cols-1 gap-1.5">
        {data.slice(0, 7).map((d, idx) => {
          const isHovered = hovered === idx;
          return (
            <div
              key={d.label}
              onMouseEnter={() => setHovered(idx)}
              onMouseLeave={() => setHovered(null)}
              className={`flex items-center justify-between rounded-lg px-2 py-1.5 text-xs transition-colors cursor-default ${
                isHovered ? 'bg-slate-100 dark:bg-slate-800/70' : ''
              }`}
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <span
                  className="h-2.5 w-2.5 shrink-0 rounded-xs"
                  style={{ backgroundColor: PALETTE[idx % PALETTE.length] }}
                />
                <span className="truncate font-medium text-slate-700 dark:text-slate-200">{d.label}</span>
              </div>
              <div className="flex items-center gap-2 font-mono tabular-nums text-slate-500 dark:text-slate-400 ml-2 shrink-0">
                <span className="text-slate-900 dark:text-slate-100 font-semibold">{d.value}</span>
                <span>({Math.round((d.value / total) * 100)}%)</span>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

export interface MonthlyFlowDatum {
  month: string;
  stockIn: number;
  stockOut: number;
}

export const StockFlowLineChart: React.FC<{ data: MonthlyFlowDatum[] }> = ({ data }) => {
  const [activeIdx, setActiveIdx] = useState<number | null>(null);
  const width = 460;
  const height = 188;
  const padX = 36;
  const padY = 24;
  const maxVal = Math.max(10, ...data.flatMap((d) => [d.stockIn, d.stockOut]));

  const xFor = (i: number) =>
    data.length <= 1 ? padX : padX + (i / (data.length - 1)) * (width - padX * 2);
  const yFor = (v: number) => height - padY - (v / maxVal) * (height - padY * 2);

  const inPoints = data.map((d, i) => `${xFor(i)},${yFor(d.stockIn)}`).join(' ');
  const outPoints = data.map((d, i) => `${xFor(i)},${yFor(d.stockOut)}`).join(' ');
  const activePoint = activeIdx !== null ? data[activeIdx] : null;

  return (
    <div>
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-44 overflow-visible">
        {[0, 0.5, 1].map((step) => {
          const y = height - padY - step * (height - padY * 2);
          const tickVal = Math.round(step * maxVal);
          return (
            <g key={step}>
              <line
                x1={padX}
                y1={y}
                x2={width - padX}
                y2={y}
                stroke="currentColor"
                className="text-slate-200 dark:text-slate-800"
                strokeDasharray="3 3"
              />
              <text
                x={padX - 8}
                y={y + 3}
                textAnchor="end"
                className="fill-slate-400 dark:fill-slate-500 text-[9px] font-mono"
              >
                {tickVal}
              </text>
            </g>
          );
        })}
        <polyline fill="none" stroke="#16a34a" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={inPoints} />
        <polyline fill="none" stroke="#d97706" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={outPoints} />
        {data.map((d, i) => (
          <g
            key={d.month}
            onMouseEnter={() => setActiveIdx(i)}
            onMouseLeave={() => setActiveIdx(null)}
            className="cursor-pointer"
          >
            <line
              x1={xFor(i)}
              y1={padY / 2}
              x2={xFor(i)}
              y2={height - padY}
              stroke="currentColor"
              className={activeIdx === i ? 'text-sky-300 dark:text-sky-700' : 'text-transparent'}
              strokeWidth="1"
            />
            <circle cx={xFor(i)} cy={yFor(d.stockIn)} r={activeIdx === i ? 6 : 4} fill="#16a34a" stroke="#ffffff" strokeWidth="1.5" />
            <circle cx={xFor(i)} cy={yFor(d.stockOut)} r={activeIdx === i ? 6 : 4} fill="#d97706" stroke="#ffffff" strokeWidth="1.5" />
            <text
              x={xFor(i)}
              y={height - 4}
              textAnchor="middle"
              className="fill-slate-500 dark:fill-slate-400 text-[10px] font-mono"
            >
              {d.month}
            </text>
          </g>
        ))}
      </svg>
      <div className="mt-2.5 flex flex-wrap items-center justify-between gap-3 text-xs text-slate-600 dark:text-slate-300">
        <div className="flex items-center gap-5">
          <span className="flex items-center gap-1.5">
            <span className="h-2.5 w-4 rounded-xs bg-emerald-600" /> Stock In
          </span>
          <span className="flex items-center gap-1.5">
            <span className="h-2.5 w-4 rounded-xs bg-amber-600" /> Stock Out &amp; Issued
          </span>
        </div>
        {activePoint && (
          <span className="font-mono text-[11px] tabular-nums text-slate-700 dark:text-slate-200">
            {activePoint.month}: +{activePoint.stockIn} In / -{activePoint.stockOut} Out
          </span>
        )}
      </div>
    </div>
  );
};

export const ActivityAreaChart: React.FC<{ data: MonthlyFlowDatum[] }> = ({ data }) => {
  const [activeIdx, setActiveIdx] = useState<number | null>(null);
  const width = 460;
  const height = 188;
  const padX = 36;
  const padY = 24;
  const totals = data.map((d) => d.stockIn + d.stockOut);
  const maxVal = Math.max(10, ...totals);

  const xFor = (i: number) =>
    data.length <= 1 ? padX : padX + (i / (data.length - 1)) * (width - padX * 2);
  const yFor = (v: number) => height - padY - (v / maxVal) * (height - padY * 2);

  const linePts = totals.map((v, i) => `${xFor(i)},${yFor(v)}`).join(' ');
  const areaPts = `${padX},${height - padY} ${linePts} ${xFor(Math.max(0, totals.length - 1))},${height - padY}`;

  return (
    <div>
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-44 overflow-visible">
        <defs>
          <linearGradient id="wruAreaGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#0284c7" stopOpacity="0.38" />
            <stop offset="100%" stopColor="#06b6d4" stopOpacity="0.02" />
          </linearGradient>
        </defs>
        {[0, 0.5, 1].map((step) => {
          const y = height - padY - step * (height - padY * 2);
          return (
            <line
              key={step}
              x1={padX}
              y1={y}
              x2={width - padX}
              y2={y}
              stroke="currentColor"
              className="text-slate-200 dark:text-slate-800"
              strokeDasharray="3 3"
            />
          );
        })}
        <polygon points={areaPts} fill="url(#wruAreaGrad)" />
        <polyline fill="none" stroke="#0284c7" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={linePts} />
        {data.map((d, i) => (
          <g
            key={d.month}
            onMouseEnter={() => setActiveIdx(i)}
            onMouseLeave={() => setActiveIdx(null)}
            className="cursor-pointer"
          >
            <circle cx={xFor(i)} cy={yFor(totals[i])} r={activeIdx === i ? 6 : 4} fill="#0284c7" stroke="#ffffff" strokeWidth="1.5" />
            <text
              x={xFor(i)}
              y={height - 4}
              textAnchor="middle"
              className="fill-slate-500 dark:fill-slate-400 text-[10px] font-mono"
            >
              {d.month}
            </text>
          </g>
        ))}
      </svg>
      <div className="mt-2.5 flex items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400">
        <span>Combined unit movement across receiving, dispatches, and issuance.</span>
        {activeIdx !== null && (
          <span className="font-mono text-[11px] font-semibold tabular-nums text-sky-700 dark:text-cyan-400 shrink-0">
            {data[activeIdx].month}: {totals[activeIdx]} units
          </span>
        )}
      </div>
    </div>
  );
};
