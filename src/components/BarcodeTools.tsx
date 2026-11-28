import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Camera, CheckCircle2, Printer, QrCode, ScanBarcode, Search, X } from 'lucide-react';
import { InventoryItem } from '../types/inventory';

function encodeCodeToBars(code: string): number[] {
  const clean = (code || 'WRU-000').toUpperCase();
  const bars: number[] = [2, 1, 2, 1, 1, 2]; // start guard
  for (let i = 0; i < clean.length; i += 1) {
    const ch = clean.charCodeAt(i);
    bars.push(((ch >> 0) & 1) + 1);
    bars.push(((ch >> 1) & 1) + 1);
    bars.push(((ch >> 2) & 2) + 1);
    bars.push(((ch >> 3) & 1) + 1);
    bars.push(((ch >> 4) & 2) + 1);
    bars.push(((ch >> 5) & 1) + 1);
  }
  bars.push(2, 1, 1, 2, 1, 2); // stop guard
  return bars;
}

export const BarcodeGraphic: React.FC<{
  code: string;
  compact?: boolean;
  showLabel?: boolean;
}> = ({ code, compact = false, showLabel = true }) => {
  const bars = useMemo(() => encodeCodeToBars(code), [code]);
  const totalUnits = bars.reduce((a, b) => a + b, 0);
  const height = compact ? 28 : 48;

  let cursor = 4;
  const rects: { x: number; w: number }[] = [];
  bars.forEach((w, idx) => {
    if (idx % 2 === 0) {
      rects.push({ x: cursor, w });
    }
    cursor += w;
  });

  return (
    <div className="inline-flex flex-col items-center rounded-lg border border-slate-200 dark:border-slate-700 bg-white px-2.5 py-1.5 shadow-2xs">
      <svg
        viewBox={`0 0 ${totalUnits + 8} ${height}`}
        className={compact ? 'h-6 w-28' : 'h-11 w-48'}
        role="img"
        aria-label={`Barcode ${code}`}
      >
        <rect x="0" y="0" width={totalUnits + 8} height={height} fill="#ffffff" />
        {rects.map((r, i) => (
          <rect key={i} x={r.x} y={2} width={r.w} height={height - 4} fill="#0f172a" />
        ))}
      </svg>
      {showLabel && (
        <span className="mt-1 font-mono text-[10px] font-semibold tracking-widest text-slate-800">
          {code}
        </span>
      )}
    </div>
  );
};

export const QrMatrixGraphic: React.FC<{ code: string; size?: number }> = ({ code, size = 64 }) => {
  const cells = useMemo(() => {
    const dim = 11;
    const grid: boolean[][] = Array.from({ length: dim }, () => Array(dim).fill(false));
    const drawFinder = (r0: number, c0: number) => {
      for (let r = 0; r < 3; r += 1) {
        for (let c = 0; c < 3; c += 1) {
          grid[r0 + r][c0 + c] = !(r === 1 && c === 1);
        }
      }
    };
    drawFinder(0, 0);
    drawFinder(0, dim - 3);
    drawFinder(dim - 3, 0);

    let hash = 7;
    for (let i = 0; i < code.length; i += 1) {
      hash = (hash * 31 + code.charCodeAt(i)) >>> 0;
    }
    for (let r = 0; r < dim; r += 1) {
      for (let c = 0; c < dim; c += 1) {
        const inFinder = (r < 4 && c < 4) || (r < 4 && c >= dim - 4) || (r >= dim - 4 && c < 4);
        if (!inFinder) {
          hash = (hash * 1664525 + 1013904223) >>> 0;
          grid[r][c] = ((hash >> 24) & 1) === 1;
        }
      }
    }
    return grid;
  }, [code]);

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 13 13"
      className="rounded-md border border-slate-200 bg-white p-1"
      role="img"
      aria-label={`QR Code ${code}`}
    >
      <rect x="0" y="0" width="13" height="13" fill="#ffffff" />
      {cells.map((row, r) =>
        row.map((on, c) =>
          on ? <rect key={`${r}-${c}`} x={c + 1} y={r + 1} width="1" height="1" fill="#021d6b" /> : null
        )
      )}
    </svg>
  );
};

export const PrintableAssetLabel: React.FC<{
  item: InventoryItem;
  departmentName: string;
}> = ({ item, departmentName }) => {
  const code = item.barcode || item.itemCode;
  return (
    <div className="rounded-xl border border-dashed border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900 p-4">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="min-w-0">
          <p className="text-[10px] font-bold uppercase tracking-widest text-[#9e6612] dark:text-amber-400">
            Werabe University Property Tag
          </p>
          <p className="mt-0.5 text-sm font-bold text-slate-900 dark:text-white truncate">{item.itemName}</p>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            {departmentName} · {item.location}
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-3">
            <BarcodeGraphic code={code} />
            <QrMatrixGraphic code={code} size={68} />
          </div>
        </div>
        <button
          type="button"
          onClick={() => window.print()}
          className="inline-flex items-center gap-1.5 rounded-xl bg-[#021d6b] hover:bg-[#052a8f] px-3.5 py-2 text-xs font-semibold text-white shadow-xs transition"
        >
          <Printer className="h-3.5 w-3.5" />
          Print Asset Label
        </button>
      </div>
    </div>
  );
};

interface BarcodeScannerModalProps {
  open: boolean;
  onClose: () => void;
  items: InventoryItem[];
  onDetected: (item: InventoryItem, rawCode: string) => void;
  title?: string;
}

export const BarcodeScannerModal: React.FC<BarcodeScannerModalProps> = ({
  open,
  onClose,
  items,
  onDetected,
  title = 'Scan or Enter Asset Barcode',
}) => {
  const [manualCode, setManualCode] = useState('');
  const [cameraActive, setCameraActive] = useState(false);
  const [cameraMessage, setCameraMessage] = useState<string | null>(null);
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);

  useEffect(() => {
    if (!open) {
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }
      setCameraActive(false);
      setCameraMessage(null);
      return;
    }
    setManualCode('');
  }, [open]);

  useEffect(() => {
    if (!open || !cameraActive) return;
    let cancelled = false;
    let timerId: number | undefined;

    const startCamera = async () => {
      try {
        if (!navigator.mediaDevices?.getUserMedia) {
          setCameraMessage('Camera API unavailable in this browser. Use USB scanner or quick code entry below.');
          setCameraActive(false);
          return;
        }
        const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
        if (cancelled) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        streamRef.current = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          await videoRef.current.play().catch(() => {});
        }
        const BarcodeDetectorCtor = (window as unknown as { BarcodeDetector?: new (opts?: { formats?: string[] }) => { detect: (source: HTMLVideoElement) => Promise<Array<{ rawValue: string }>> } }).BarcodeDetector;
        if (!BarcodeDetectorCtor) {
          setCameraMessage('Camera preview ready. Browser lacks native BarcodeDetector; type or scan code with USB reader below.');
          return;
        }
        const detector = new BarcodeDetectorCtor({
          formats: ['code_128', 'code_39', 'qr_code', 'ean_13'],
        });
        const scanTick = async () => {
          if (cancelled || !videoRef.current) return;
          try {
            const codes = await detector.detect(videoRef.current);
            if (codes.length > 0 && codes[0].rawValue) {
              const raw = codes[0].rawValue.trim();
              const matched = items.find(
                (it) =>
                  it.itemCode.toLowerCase() === raw.toLowerCase() ||
                  (it.barcode || '').toLowerCase() === raw.toLowerCase()
              );
              if (matched) {
                onDetected(matched, raw);
                onClose();
                return;
              }
              setManualCode(raw);
              setCameraMessage(`Detected "${raw}" — no matching asset code found.`);
            }
          } catch {
            // Continue scanning
          }
          timerId = window.setTimeout(scanTick, 350);
        };
        timerId = window.setTimeout(scanTick, 400);
      } catch {
        setCameraMessage('Camera permission denied or unavailable. Enter barcode manually or click an asset below.');
        setCameraActive(false);
      }
    };

    startCamera();
    return () => {
      cancelled = true;
      if (timerId) window.clearTimeout(timerId);
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }
    };
  }, [open, cameraActive, items, onDetected, onClose]);

  const filteredSuggestions = useMemo(() => {
    const q = manualCode.trim().toLowerCase();
    if (!q) return items.slice(0, 6);
    return items
      .filter(
        (it) =>
          it.itemCode.toLowerCase().includes(q) ||
          (it.barcode || '').toLowerCase().includes(q) ||
          it.itemName.toLowerCase().includes(q)
      )
      .slice(0, 6);
  }, [items, manualCode]);

  if (!open) return null;

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const q = manualCode.trim().toLowerCase();
    if (!q) return;
    const exact =
      items.find(
        (it) =>
          it.itemCode.toLowerCase() === q || (it.barcode || '').toLowerCase() === q
      ) || filteredSuggestions[0];
    if (exact) {
      onDetected(exact, manualCode.trim());
      onClose();
    } else {
      setCameraMessage(`No item matches code "${manualCode.trim()}".`);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 backdrop-blur-xs p-4">
      <div className="w-full max-w-lg rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 p-6 shadow-2xl">
        <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-3">
          <div className="flex items-center gap-2.5">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-sky-100 text-sky-700 dark:bg-sky-900/40 dark:text-cyan-300">
              <ScanBarcode className="h-5 w-5" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-slate-900 dark:text-white">{title}</h3>
              <p className="text-xs text-slate-500 dark:text-slate-400">
                Supports USB barcode wedge, camera detection, or direct code lookup
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 space-y-4">
          <form onSubmit={handleManualSubmit} className="flex gap-2">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                autoFocus
                value={manualCode}
                onChange={(e) => setManualCode(e.target.value)}
                placeholder="Scan or type item code (e.g. WRU-CMP-001)..."
                className="w-full rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 pl-9 pr-3 py-2 text-xs font-mono focus:border-sky-500 focus:outline-none"
              />
            </div>
            <button
              type="submit"
              className="rounded-xl bg-[#021d6b] hover:bg-[#052a8f] px-4 py-2 text-xs font-semibold text-white"
            >
              Match
            </button>
            <button
              type="button"
              onClick={() => setCameraActive((v) => !v)}
              className={`inline-flex items-center gap-1.5 rounded-xl border px-3 py-2 text-xs font-semibold ${
                cameraActive
                  ? 'border-rose-300 bg-rose-50 text-rose-700 dark:border-rose-800 dark:bg-rose-950/40 dark:text-rose-300'
                  : 'border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-800'
              }`}
            >
              <Camera className="h-3.5 w-3.5" />
              {cameraActive ? 'Stop Cam' : 'Camera'}
            </button>
          </form>

          {cameraActive && (
            <div className="overflow-hidden rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-950">
              <video ref={videoRef} className="h-44 w-full object-cover" muted playsInline />
            </div>
          )}

          {cameraMessage && (
            <p className="rounded-xl bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800 px-3 py-2 text-xs text-amber-800 dark:text-amber-300">
              {cameraMessage}
            </p>
          )}

          <div>
            <p className="mb-2 text-[11px] font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400">
              Quick Barcode Selection
            </p>
            <div className="max-h-52 overflow-y-auto divide-y divide-slate-100 dark:divide-slate-800 rounded-xl border border-slate-200 dark:border-slate-800">
              {filteredSuggestions.map((it) => (
                <button
                  key={it.id}
                  type="button"
                  onClick={() => {
                    onDetected(it, it.barcode || it.itemCode);
                    onClose();
                  }}
                  className="flex w-full items-center justify-between px-3 py-2.5 text-left hover:bg-sky-50/70 dark:hover:bg-slate-800/70 transition"
                >
                  <div className="min-w-0 pr-3">
                    <p className="text-xs font-semibold text-slate-900 dark:text-white truncate">{it.itemName}</p>
                    <p className="text-[11px] font-mono text-sky-700 dark:text-cyan-400">
                      {it.barcode || it.itemCode} · Qty {it.quantity} {it.unit}
                    </p>
                  </div>
                  <span className="inline-flex items-center gap-1 rounded-lg bg-slate-100 dark:bg-slate-800 px-2 py-1 text-[10px] font-semibold text-slate-700 dark:text-slate-300 shrink-0">
                    <QrCode className="h-3 w-3" /> Select
                    <CheckCircle2 className="h-3 w-3 text-emerald-600" />
                  </span>
                </button>
              ))}
              {filteredSuggestions.length === 0 && (
                <p className="py-6 text-center text-xs text-slate-500">No items match that barcode query.</p>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
