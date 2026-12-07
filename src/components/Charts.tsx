import React, { useId, useState } from 'react';

interface ChartDatum {
  label: string;
  value: number;
}

export interface SparklineProps {
  values: number[];
  color: string;
  height?: number;
}

function buildSmoothPath(points: { x: number; y: number }[]): string {
  if (points.length === 0) return '';
  if (points.length === 1) return `M ${points[0].x} ${points[0].y}`;
  let d = `M ${points[0].x.toFixed(2)} ${points[0].y.toFixed(2)}`;
  for (let i = 0; i < points.length - 1; i++) {
    const p0 = points[i];
    const p1 = points[i + 1];
    const cx = (p0.x + p1.x) / 2;
    d += ` C ${cx.toFixed(2)} ${p0.y.toFixed(2)}, ${cx.toFixed(2)} ${p1.y.toFixed(2)}, ${p1.x.toFixed(2)} ${p1.y.toFixed(2)}`;
  }
  return d;
}

export const SparklineAreaChart: React.FC<SparklineProps> = ({ values, color, height = 52 }) => {
  const gradId = useId().replace(/:/g, '');
  const safeValues = values.length >= 2 ? values : [0, values[0] ?? 0, (values[0] ?? 0) * 1.05 || 1];
  const width = 156;
  const padY = 6;
  const minVal = Math.min(...safeValues);
  const maxVal = Math.max(...safeValues);
  const span = Math.max(1, maxVal - minVal);

  const pts = safeValues.map((v, i) => ({
    x: (i / Math.max(1, safeValues.length - 1)) * width,
    y: height - padY - ((v - minVal) / span) * (height - padY * 2),
  }));

  const linePath = buildSmoothPath(pts);
  const areaPath = `${linePath} L ${width} ${height} L 0 ${height} Z`;

  return (
    <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-12 overflow-visible" aria-hidden="true">
      <defs>
        <linearGradient id={gradId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.42" />
          <stop offset="100%" stopColor={color} stopOpacity="0.02" />
        </linearGradient>
      </defs>
      <path d={areaPath} fill={`url(#${gradId})`} />
      <path
        d={linePath}
        fill="none"
        stroke={color}
        strokeWidth="2.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
};

export interface VerticalBarDatum {
  label: string;
  value: number;
  secondaryValue?: number;
}

export const VerticalGradientBarChart: React.FC<{
  data: VerticalBarDatum[];
  unitLabel?: string;
}> = ({ data, unitLabel = 'units' }) => {
  const maxIdx = data.reduce(
    (best, cur, idx, arr) => (cur.value > (arr[best]?.value ?? -1) ? idx : best),
    0
  );
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);
  const activeIdx = hoveredIdx !== null ? hoveredIdx : maxIdx;
  const maxVal = Math.max(1, ...data.map((d) => d.value));
  const yTicks = [1, 0.75, 0.5, 0.25, 0];

  if (data.length === 0) {
    return <p className="py-12 text-center text-xs text-slate-500">No monthly movement data recorded yet.</p>;
  }

  return (
    <div className="flex flex-col justify-between h-full">
      <div className="relative flex gap-3 pt-7 pb-2">
        {/* Y-Axis Scale */}
        <div className="flex flex-col justify-between text-[10px] font-mono tabular-nums text-slate-400 dark:text-slate-500 py-1 shrink-0 select-none">
          {yTicks.map((t) => (
            <span key={t}>{Math.round(maxVal * t).toLocaleString()}</span>
          ))}
        </div>

        {/* Bars Stage */}
        <div className="relative flex-1 grid items-end gap-2.5 sm:gap-4 h-48 border-b border-slate-200/80 dark:border-[#1E2330] pb-1" style={{ gridTemplateColumns: `repeat(${data.length}, minmax(0, 1fr))` }}>
          {/* Horizontal dashed grid lines */}
          <div className="pointer-events-none absolute inset-0 flex flex-col justify-between">
            {yTicks.map((t) => (
              <div
                key={t}
                className="w-full border-t border-dashed border-slate-200/70 dark:border-[#1B202C]"
              />
            ))}
          </div>

          {data.map((d, idx) => {
            const pct = Math.max(10, Math.round((d.value / maxVal) * 100));
            const isActive = idx === activeIdx;
            return (
              <div
                key={d.label}
                onMouseEnter={() => setHoveredIdx(idx)}
                onMouseLeave={() => setHoveredIdx(null)}
                className="relative z-10 flex flex-col items-center justify-end h-full group cursor-pointer"
              >
                {isActive && (
                  <div className="mb-1.5 rounded-lg bg-[#22C55E] px-2 py-0.5 text-[10px] font-mono font-bold text-white shadow-[0_6px_18px_-4px_rgba(34,197,94,0.75)] whitespace-nowrap">
                    {d.value.toLocaleString()} {unitLabel}
                  </div>
                )}
                <div
                  className="w-full max-w-[34px] rounded-t-xl transition-all duration-300"
                  style={{
                    height: `${pct}%`,
                    background: isActive
                      ? 'linear-gradient(180deg, #22C55E 0%, rgba(22, 163, 74, 0.25) 100%)'
                      : 'linear-gradient(180deg, rgba(22, 163, 74, 0.72) 0%, rgba(22, 163, 74, 0.08) 100%)',
                  }}
                />
              </div>
            );
          })}
        </div>
      </div>

      {/* X-Axis Labels */}
      <div className="flex gap-3 mt-1.5">
        <div className="w-6 shrink-0" />
        <div className="flex-1 grid gap-2 text-center" style={{ gridTemplateColumns: `repeat(${data.length}, minmax(0, 1fr))` }}>
          {data.map((d, idx) => (
            <span
              key={d.label}
              className={`text-[10px] font-mono truncate ${
                idx === activeIdx
                  ? 'font-bold text-slate-900 dark:text-white'
                  : 'text-slate-400 dark:text-slate-500'
              }`}
            >
              {d.label}
            </span>
          ))}
        </div>
      </div>
    </div>
  );
};

export const DepartmentBarChart: React.FC<{ data: ChartDatum[] }> = ({ data }) => {
  const [hovered, setHovered] = useState<number | null>(null);
  const maxVal = Math.max(1, ...data.map((d) => d.value));
  const total = Math.max(1, data.reduce((acc, d) => acc + d.value, 0));

  if (data.length === 0) {
    return <p className="py-8 text-center text-xs text-slate-500">No departmental inventory records available.</p>;
  }

  return (
    <div className="space-y-3">
      {data.map((d, idx) => {
        const pct = Math.round((d.value / maxVal) * 100);
        const share = Math.round((d.value / total) * 100);
        const isActive = hovered === idx;
        return (
          <div
            key={d.label}
            onMouseEnter={() => setHovered(idx)}
            onMouseLeave={() => setHovered(null)}
            className="rounded-xl p-1.5 -mx-1.5 transition-colors hover:bg-slate-50 dark:hover:bg-[#161B26]"
          >
            <div className="mb-1.5 flex items-center justify-between gap-3 text-xs">
              <span className="truncate font-medium text-slate-700 dark:text-slate-200">
                {d.label}
              </span>
              <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400 whitespace-nowrap shrink-0">
                <strong className="font-semibold text-slate-900 dark:text-white">{d.value.toLocaleString()}</strong> units · {share}%
              </span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-[#1A202E]">
              <div
                className="h-full rounded-full transition-all duration-300"
                style={{
                  width: `${Math.max(5, pct)}%`,
                  background: isActive
                    ? 'linear-gradient(90deg, #4B56FF 0%, #38BDF8 100%)'
                    : 'linear-gradient(90deg, #3B46F6 0%, #4B56FF 100%)',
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
            className="rounded-xl p-1.5 -mx-1.5 transition-colors hover:bg-slate-50 dark:hover:bg-[#161B26]"
          >
            <div className="mb-1.5 flex items-center justify-between gap-2 text-xs">
              <span className="truncate font-medium text-slate-700 dark:text-slate-200">{d.label}</span>
              <span className="font-mono tabular-nums text-slate-500 dark:text-slate-400 shrink-0">
                <strong className="font-semibold text-slate-900 dark:text-white">
                  ETB {d.value.toLocaleString()}
                </strong>{' '}
                · {share}%
              </span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-[#1A202E]">
              <div
                className="h-full rounded-full transition-all duration-300"
                style={{
                  width: `${Math.max(5, pct)}%`,
                  background: isActive
                    ? 'linear-gradient(90deg, #F59E0B 0%, #FBBF24 100%)'
                    : 'linear-gradient(90deg, #14B8A6 0%, #22C55E 100%)',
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
    { label: 'Available in Store', value: available, color: '#22C55E', tone: 'text-emerald-600 dark:text-emerald-400' },
    { label: 'Active Issued Assets', value: issued, color: '#4B56FF', tone: 'text-[#4B56FF] dark:text-[#8E96FF]' },
    { label: 'Damaged Units', value: damaged, color: '#F59E0B', tone: 'text-amber-600 dark:text-amber-400' },
    { label: 'Lost / Missing Units', value: lost, color: '#EF4444', tone: 'text-red-600 dark:text-red-400' },
  ];
  const total = Math.max(1, rows.reduce((a, r) => a + r.value, 0));

  return (
    <div className="space-y-4">
      <div className="flex h-3.5 w-full overflow-hidden rounded-full bg-slate-100 dark:bg-[#1A202E] p-0.5">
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
              className="rounded-xl border border-slate-200/80 dark:border-[#1E2330] bg-slate-50/70 dark:bg-[#0B0D12] p-3"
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
                <span className="text-[11px] font-mono text-slate-400">{share}%</span>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

const PALETTE = ['#F59E0B', '#22C55E', '#EF4444', '#4B56FF', '#14B8A6', '#A855F7', '#38BDF8'];

export const CategoryDonutChart: React.FC<{ data: ChartDatum[] }> = ({ data }) => {
  const [hovered, setHovered] = useState<number | null>(null);
  const total = Math.max(1, data.reduce((acc, d) => acc + d.value, 0));
  const radius = 56;
  const circumference = 2 * Math.PI * radius;
  let cumulative = 0;

  if (data.length === 0) {
    return <p className="py-8 text-center text-xs text-slate-500">No category inventory data available.</p>;
  }

  return (
    <div className="flex flex-col sm:flex-row items-center gap-6">
      {/* Left: Progress Bars matching Order Store card */}
      <div className="grid w-full flex-1 grid-cols-1 gap-3">
        {data.slice(0, 5).map((d, idx) => {
          const isHovered = hovered === idx;
          const pct = Math.round((d.value / total) * 100);
          const color = PALETTE[idx % PALETTE.length];
          return (
            <div
              key={d.label}
              onMouseEnter={() => setHovered(idx)}
              onMouseLeave={() => setHovered(null)}
              className={`rounded-xl px-2 py-1 -mx-2 transition-colors cursor-default ${
                isHovered ? 'bg-slate-50 dark:bg-[#161B26]' : ''
              }`}
            >
              <div className="flex items-center justify-between gap-2 text-xs mb-1.5">
                <div className="flex items-center gap-2 min-w-0">
                  <span
                    className="h-2.5 w-2.5 shrink-0 rounded-full"
                    style={{ backgroundColor: color }}
                  />
                  <span className="truncate font-medium text-slate-700 dark:text-slate-200">{d.label}</span>
                </div>
                <span className="font-mono tabular-nums text-[11px] font-semibold text-slate-700 dark:text-slate-200 shrink-0">
                  {d.value} · {pct}%
                </span>
              </div>
              <div className="h-1.5 w-full rounded-full bg-slate-100 dark:bg-[#1A202E] overflow-hidden">
                <div
                  className="h-full rounded-full transition-all duration-300"
                  style={{ width: `${Math.max(6, pct)}%`, backgroundColor: color }}
                />
              </div>
            </div>
          );
        })}
      </div>

      {/* Right: Hollow Ring Donut */}
      <div className="relative h-40 w-40 shrink-0">
        <svg viewBox="0 0 160 160" className="h-full w-full -rotate-90">
          <circle
            cx="80"
            cy="80"
            r={radius}
            fill="none"
            stroke="currentColor"
            strokeWidth="16"
            className="text-slate-100 dark:text-[#181D2A]"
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
                strokeWidth={hovered === idx ? 20 : 16}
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
          <span className="text-lg font-bold font-mono tabular-nums text-slate-900 dark:text-white">
            {hovered !== null ? data[hovered]?.value.toLocaleString() : total.toLocaleString()}
          </span>
          <span className="text-[10px] font-medium text-slate-500 dark:text-slate-400 max-w-[84px] truncate">
            {hovered !== null ? data[hovered]?.label : 'Total Units'}
          </span>
        </div>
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
                className="text-slate-200 dark:text-[#1E2330]"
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
        <polyline fill="none" stroke="#22C55E" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={inPoints} />
        <polyline fill="none" stroke="#EF4444" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={outPoints} />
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
              className={activeIdx === i ? 'text-[#4B56FF]/40' : 'text-transparent'}
              strokeWidth="1"
            />
            <circle cx={xFor(i)} cy={yFor(d.stockIn)} r={activeIdx === i ? 6 : 4} fill="#22C55E" stroke="#ffffff" strokeWidth="1.5" />
            <circle cx={xFor(i)} cy={yFor(d.stockOut)} r={activeIdx === i ? 6 : 4} fill="#EF4444" stroke="#ffffff" strokeWidth="1.5" />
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
            <span className="h-2.5 w-4 rounded-xs bg-[#22C55E]" /> Stock In
          </span>
          <span className="flex items-center gap-1.5">
            <span className="h-2.5 w-4 rounded-xs bg-[#EF4444]" /> Stock Out &amp; Issued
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
            <stop offset="0%" stopColor="#4B56FF" stopOpacity="0.42" />
            <stop offset="100%" stopColor="#4B56FF" stopOpacity="0.02" />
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
              className="text-slate-200 dark:text-[#1E2330]"
              strokeDasharray="3 3"
            />
          );
        })}
        <polygon points={areaPts} fill="url(#wruAreaGrad)" />
        <polyline fill="none" stroke="#4B56FF" strokeWidth="2.75" strokeLinecap="round" strokeLinejoin="round" points={linePts} />
        {data.map((d, i) => (
          <g
            key={d.month}
            onMouseEnter={() => setActiveIdx(i)}
            onMouseLeave={() => setActiveIdx(null)}
            className="cursor-pointer"
          >
            <circle cx={xFor(i)} cy={yFor(totals[i])} r={activeIdx === i ? 6 : 4} fill="#4B56FF" stroke="#ffffff" strokeWidth="1.5" />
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
          <span className="font-mono text-[11px] font-semibold tabular-nums text-[#4B56FF] dark:text-[#8E96FF] shrink-0">
            {data[activeIdx].month}: {totals[activeIdx]} units
          </span>
        )}
      </div>
    </div>
  );
};
