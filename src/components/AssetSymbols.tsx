import React, { useState } from 'react';
import {
  Activity,
  AlertTriangle,
  Archive,
  Armchair,
  ArrowDownToLine,
  ArrowUpFromLine,
  BookOpen,
  Briefcase,
  Building2,
  Bus,
  ClipboardList,
  Cpu,
  Dna,
  Droplets,
  FileText,
  FolderTree,
  GraduationCap,
  Hammer,
  Landmark,
  Laptop,
  Library,
  Microscope,
  Monitor,
  Network,
  Package,
  PackageCheck,
  PenTool,
  Printer,
  Projector,
  RotateCcw,
  Shield,
  ShieldAlert,
  ShieldCheck,
  ShoppingCart,
  SprayCan,
  Truck,
  UserCheck,
  Wallet,
  Wrench,
  XCircle,
  Zap,
} from 'lucide-react';
import { DamagedAsset, Employee, StockTransaction, UserRole } from '../types/inventory';
import toolWorkstationImg from '../assets/images/tool_workstation_1795887419895.jpg';
import toolNetworkSwitchImg from '../assets/images/tool_network_switch_1795887420128.jpg';
import toolMicroscopeImg from '../assets/images/tool_microscope_1795887420209.jpg';
import toolProjectorImg from '../assets/images/tool_projector_1795887420603.jpg';
import toolLectureDeskImg from '../assets/images/tool_lecture_desk_1795887420991.jpg';
import toolOscilloscopeImg from '../assets/images/tool_oscilloscope_1795887421512.jpg';

export interface SymbolSpec {
  icon: React.ComponentType<{ className?: string }>;
  toneClass: string;
}

export const SymbolTile: React.FC<{
  spec: SymbolSpec;
  size?: 'sm' | 'md' | 'lg';
}> = ({ spec, size = 'md' }) => {
  const Icon = spec.icon;
  const boxSize =
    size === 'sm'
      ? 'h-7 w-7 rounded-lg'
      : size === 'lg'
      ? 'h-11 w-11 rounded-xl'
      : 'h-8 w-8 rounded-xl';
  const iconSize =
    size === 'sm' ? 'h-3.5 w-3.5' : size === 'lg' ? 'h-5 w-5' : 'h-4 w-4';

  return (
    <span
      className={`inline-flex shrink-0 items-center justify-center border shadow-xs transition-transform duration-150 ${boxSize} ${spec.toneClass}`}
      aria-hidden="true"
    >
      <Icon className={iconSize} />
    </span>
  );
};

export function getItemPhoto(itemName: string, categoryName = ''): string | null {
  const item = itemName.toLowerCase();
  const cat = categoryName.toLowerCase();

  if (item.includes('oscilloscope')) return toolOscilloscopeImg;
  if (item.includes('microscope') || cat.includes('laboratory')) return toolMicroscopeImg;
  if (item.includes('switch') || item.includes('router') || cat.includes('network')) {
    return toolNetworkSwitchImg;
  }
  if (item.includes('projector')) return toolProjectorImg;
  if (item.includes('desk') || item.includes('chair') || cat.includes('furniture')) {
    return toolLectureDeskImg;
  }
  if (
    item.includes('workstation') ||
    item.includes('optiplex') ||
    item.includes('dell') ||
    item.includes('laptop') ||
    cat.includes('computer')
  ) {
    return toolWorkstationImg;
  }
  return null;
}

function getSecondaryProductVector(itemName: string, categoryName = ''): React.ReactNode | null {
  const item = itemName.toLowerCase();
  const cat = categoryName.toLowerCase();

  if (item.includes('toner') || item.includes('laserjet') || cat.includes('office')) {
    return (
      <svg viewBox="0 0 64 64" className="h-4/5 w-4/5" aria-hidden="true">
        <rect x="10" y="20" width="44" height="24" rx="4" fill="#1e293b" />
        <rect x="14" y="24" width="36" height="8" rx="2" fill="#475569" />
        <rect x="8" y="26" width="6" height="12" rx="2" fill="#0f172a" />
        <rect x="50" y="26" width="6" height="12" rx="2" fill="#0f172a" />
        <circle cx="20" cy="38" r="3" fill="#38bdf8" />
        <rect x="27" y="36" width="20" height="4" rx="1.5" fill="#94a3b8" />
      </svg>
    );
  }

  if (item.includes('paper') || cat.includes('stationery')) {
    return (
      <svg viewBox="0 0 64 64" className="h-4/5 w-4/5" aria-hidden="true">
        <rect x="12" y="22" width="40" height="28" rx="3" fill="#e2e8f0" stroke="#94a3b8" strokeWidth="2" />
        <rect x="14" y="16" width="36" height="26" rx="2.5" fill="#f8fafc" stroke="#cbd5e1" strokeWidth="1.5" />
        <rect x="16" y="12" width="32" height="24" rx="2" fill="#ffffff" stroke="#94a3b8" strokeWidth="1.5" />
        <rect x="22" y="19" width="20" height="3.5" rx="1.5" fill="#0284c7" />
        <rect x="22" y="25" width="14" height="2.5" rx="1" fill="#64748b" />
      </svg>
    );
  }

  if (item.includes('algorithm') || cat.includes('book')) {
    return (
      <svg viewBox="0 0 64 64" className="h-4/5 w-4/5" aria-hidden="true">
        <rect x="15" y="10" width="34" height="44" rx="4" fill="#021d6b" />
        <rect x="15" y="10" width="7" height="44" rx="2" fill="#011245" />
        <rect x="24" y="16" width="20" height="10" rx="2" fill="#e09f3e" />
        <rect x="24" y="31" width="18" height="3" rx="1" fill="#cbd5e1" />
        <rect x="24" y="37" width="14" height="3" rx="1" fill="#94a3b8" />
        <rect x="18" y="48" width="28" height="4" rx="1" fill="#f8fafc" />
      </svg>
    );
  }

  if (item.includes('toyota') || item.includes('shuttle') || item.includes('van') || cat.includes('vehicle')) {
    return (
      <svg viewBox="0 0 64 64" className="h-4/5 w-4/5" aria-hidden="true">
        <path d="M8 38 L10 22 C11 19 14 17 18 17 L44 17 C49 17 53 21 55 28 L57 38 C57 40 55 42 53 42 L11 42 C9 42 8 40 8 38 Z" fill="#f8fafc" stroke="#334155" strokeWidth="2" />
        <rect x="13" y="21" width="11" height="9" rx="1.5" fill="#0ea5e9" />
        <rect x="27" y="21" width="11" height="9" rx="1.5" fill="#0ea5e9" />
        <path d="M41 21 L48 21 L51 30 L41 30 Z" fill="#38bdf8" />
        <rect x="8" y="33" width="48" height="3" fill="#9e6612" />
        <circle cx="19" cy="43" r="5.5" fill="#1e293b" stroke="#cbd5e1" strokeWidth="1.5" />
        <circle cx="46" cy="43" r="5.5" fill="#1e293b" stroke="#cbd5e1" strokeWidth="1.5" />
      </svg>
    );
  }

  return null;
}

export const ItemVisual: React.FC<{
  itemName: string;
  categoryName?: string;
  size?: 'sm' | 'md' | 'lg' | 'xl';
}> = ({ itemName, categoryName = '', size = 'md' }) => {
  const [imgFailed, setImgFailed] = useState(false);
  const photo = getItemPhoto(itemName, categoryName);
  const secondarySvg = getSecondaryProductVector(itemName, categoryName);

  const boxClass =
    size === 'sm'
      ? 'h-8 w-8 rounded-lg'
      : size === 'lg'
      ? 'h-14 w-14 rounded-xl'
      : size === 'xl'
      ? 'h-24 w-24 rounded-2xl'
      : 'h-11 w-11 rounded-xl';

  if (photo && !imgFailed) {
    return (
      <div
        className={`shrink-0 overflow-hidden border border-slate-200/90 dark:border-slate-700 bg-white shadow-xs ${boxClass}`}
      >
        <img
          src={photo}
          alt={itemName}
          referrerPolicy="no-referrer"
          onError={() => setImgFailed(true)}
          className="h-full w-full object-cover"
        />
      </div>
    );
  }

  if (secondarySvg) {
    return (
      <div
        className={`inline-flex shrink-0 items-center justify-center border border-slate-200/90 dark:border-slate-700 bg-gradient-to-br from-slate-50 to-slate-100 dark:from-slate-800 dark:to-slate-900 shadow-xs ${boxClass}`}
        title={itemName}
      >
        {secondarySvg}
      </div>
    );
  }

  const symbolSize = size === 'sm' ? 'sm' : size === 'lg' || size === 'xl' ? 'lg' : 'md';
  return <SymbolTile spec={getCategorySymbol(categoryName, itemName)} size={symbolSize} />;
};

export function getCategorySymbol(categoryName: string, itemName = ''): SymbolSpec {
  const item = itemName.toLowerCase();
  const cat = categoryName.toLowerCase();

  // Item-level precision matching first
  if (item.includes('oscilloscope')) {
    return {
      icon: Activity,
      toneClass:
        'bg-gradient-to-br from-cyan-50 to-sky-100 text-cyan-700 border-cyan-200/80 dark:from-cyan-950/70 dark:to-sky-900/40 dark:text-cyan-300 dark:border-cyan-800/60',
    };
  }
  if (item.includes('microscope') || cat.includes('laboratory')) {
    return {
      icon: Microscope,
      toneClass:
        'bg-gradient-to-br from-teal-50 to-cyan-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-cyan-900/40 dark:text-teal-300 dark:border-teal-800/60',
    };
  }
  if (item.includes('switch') || item.includes('router') || cat.includes('network')) {
    return {
      icon: Network,
      toneClass:
        'bg-gradient-to-br from-sky-50 to-indigo-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-indigo-900/40 dark:text-sky-300 dark:border-sky-800/60',
    };
  }
  if (item.includes('projector')) {
    return {
      icon: Projector,
      toneClass:
        'bg-gradient-to-br from-violet-50 to-indigo-100 text-violet-700 border-violet-200/80 dark:from-violet-950/70 dark:to-indigo-900/40 dark:text-violet-300 dark:border-violet-800/60',
    };
  }
  if (item.includes('laptop')) {
    return {
      icon: Laptop,
      toneClass:
        'bg-gradient-to-br from-blue-50 to-sky-100 text-blue-700 border-blue-200/80 dark:from-blue-950/70 dark:to-sky-900/40 dark:text-blue-300 dark:border-blue-800/60',
    };
  }
  if (item.includes('workstation') || item.includes('dell') || cat.includes('computer')) {
    return {
      icon: Monitor,
      toneClass:
        'bg-gradient-to-br from-blue-50 to-cyan-100 text-blue-700 border-blue-200/80 dark:from-blue-950/70 dark:to-cyan-900/40 dark:text-cyan-300 dark:border-blue-800/60',
    };
  }
  if (item.includes('desk') || item.includes('chair') || cat.includes('furniture')) {
    return {
      icon: Armchair,
      toneClass:
        'bg-gradient-to-br from-amber-50 to-orange-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-orange-900/40 dark:text-amber-300 dark:border-amber-800/60',
    };
  }
  if (item.includes('toner') || item.includes('printer') || cat.includes('office')) {
    return {
      icon: Printer,
      toneClass:
        'bg-gradient-to-br from-indigo-50 to-slate-100 text-indigo-700 border-indigo-200/80 dark:from-indigo-950/70 dark:to-slate-900/60 dark:text-indigo-300 dark:border-indigo-800/60',
    };
  }
  if (item.includes('paper') || cat.includes('stationery')) {
    return {
      icon: PenTool,
      toneClass:
        'bg-gradient-to-br from-orange-50 to-amber-100 text-orange-700 border-orange-200/80 dark:from-orange-950/70 dark:to-amber-900/40 dark:text-orange-300 dark:border-orange-800/60',
    };
  }
  if (item.includes('algorithm') || cat.includes('book')) {
    return {
      icon: BookOpen,
      toneClass:
        'bg-gradient-to-br from-emerald-50 to-teal-100 text-emerald-700 border-emerald-200/80 dark:from-emerald-950/70 dark:to-teal-900/40 dark:text-emerald-300 dark:border-emerald-800/60',
    };
  }
  if (item.includes('toyota') || item.includes('shuttle') || item.includes('van') || cat.includes('vehicle')) {
    return {
      icon: Bus,
      toneClass:
        'bg-gradient-to-br from-slate-100 to-sky-100 text-slate-800 border-slate-300/80 dark:from-slate-800 dark:to-sky-950/60 dark:text-sky-300 dark:border-slate-700',
    };
  }
  if (cat.includes('clean')) {
    return {
      icon: SprayCan,
      toneClass:
        'bg-gradient-to-br from-sky-50 to-emerald-100 text-teal-700 border-teal-200/80 dark:from-sky-950/70 dark:to-emerald-900/40 dark:text-emerald-300 dark:border-teal-800/60',
    };
  }
  if (cat.includes('electronic')) {
    return {
      icon: Zap,
      toneClass:
        'bg-gradient-to-br from-violet-50 to-sky-100 text-violet-700 border-violet-200/80 dark:from-violet-950/70 dark:to-sky-900/40 dark:text-violet-300 dark:border-violet-800/60',
    };
  }

  return {
    icon: Package,
    toneClass:
      'bg-gradient-to-br from-sky-50 to-slate-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-slate-900/60 dark:text-cyan-300 dark:border-sky-800/60',
  };
}

export function getDepartmentSymbol(codeOrName: string): SymbolSpec {
  const s = codeOrName.toLowerCase();
  if (s.includes('cs') || s.includes('computer')) {
    return {
      icon: Cpu,
      toneClass:
        'bg-gradient-to-br from-sky-50 to-blue-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-blue-900/40 dark:text-cyan-300 dark:border-sky-800/60',
    };
  }
  if (s.includes('ee') || s.includes('electrical') || s.includes('engineering')) {
    return {
      icon: Zap,
      toneClass:
        'bg-gradient-to-br from-amber-50 to-orange-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-orange-900/40 dark:text-amber-300 dark:border-amber-800/60',
    };
  }
  if (s.includes('bio') || s.includes('science')) {
    return {
      icon: Dna,
      toneClass:
        'bg-gradient-to-br from-teal-50 to-emerald-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-emerald-900/40 dark:text-teal-300 dark:border-teal-800/60',
    };
  }
  if (s.includes('fin') || s.includes('procurement')) {
    return {
      icon: Landmark,
      toneClass:
        'bg-gradient-to-br from-indigo-50 to-sky-100 text-indigo-700 border-indigo-200/80 dark:from-indigo-950/70 dark:to-sky-900/40 dark:text-indigo-300 dark:border-indigo-800/60',
    };
  }
  if (s.includes('lib')) {
    return {
      icon: Library,
      toneClass:
        'bg-gradient-to-br from-emerald-50 to-cyan-100 text-emerald-700 border-emerald-200/80 dark:from-emerald-950/70 dark:to-cyan-900/40 dark:text-emerald-300 dark:border-emerald-800/60',
    };
  }
  if (s.includes('fac') || s.includes('fleet')) {
    return {
      icon: Wrench,
      toneClass:
        'bg-gradient-to-br from-slate-100 to-sky-100 text-slate-700 border-slate-300/80 dark:from-slate-800 dark:to-sky-950/50 dark:text-sky-300 dark:border-slate-700',
    };
  }
  return {
    icon: Building2,
    toneClass:
      'bg-gradient-to-br from-sky-50 to-slate-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-slate-900/60 dark:text-cyan-300 dark:border-sky-800/60',
  };
}

export function getTransactionSymbol(type: StockTransaction['type']): SymbolSpec {
  switch (type) {
    case 'STOCK_IN':
      return {
        icon: ArrowDownToLine,
        toneClass:
          'bg-gradient-to-br from-emerald-50 to-green-100 text-emerald-700 border-emerald-200/80 dark:from-emerald-950/70 dark:to-green-900/40 dark:text-emerald-400 dark:border-emerald-800/60',
      };
    case 'STOCK_OUT':
      return {
        icon: ArrowUpFromLine,
        toneClass:
          'bg-gradient-to-br from-amber-50 to-orange-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-orange-900/40 dark:text-amber-400 dark:border-amber-800/60',
      };
    case 'ISSUE':
      return {
        icon: ClipboardList,
        toneClass:
          'bg-gradient-to-br from-sky-50 to-cyan-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-cyan-900/40 dark:text-cyan-300 dark:border-sky-800/60',
      };
    case 'RETURN':
      return {
        icon: RotateCcw,
        toneClass:
          'bg-gradient-to-br from-teal-50 to-emerald-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-emerald-900/40 dark:text-teal-300 dark:border-teal-800/60',
      };
    case 'DAMAGE':
      return {
        icon: ShieldAlert,
        toneClass:
          'bg-gradient-to-br from-red-50 to-rose-100 text-red-700 border-red-200/80 dark:from-red-950/70 dark:to-rose-900/40 dark:text-red-400 dark:border-red-800/60',
      };
    case 'LOST':
      return {
        icon: XCircle,
        toneClass:
          'bg-gradient-to-br from-rose-50 to-red-100 text-rose-700 border-rose-200/80 dark:from-rose-950/70 dark:to-red-900/40 dark:text-rose-400 dark:border-rose-800/60',
      };
    case 'AUDIT_ADJUST':
      return {
        icon: Shield,
        toneClass:
          'bg-gradient-to-br from-indigo-50 to-sky-100 text-indigo-700 border-indigo-200/80 dark:from-indigo-950/70 dark:to-sky-900/40 dark:text-indigo-300 dark:border-indigo-800/60',
      };
  }
}

export function getEmployeeTypeSymbol(type: Employee['employeeType']): SymbolSpec {
  switch (type) {
    case 'Academic':
      return {
        icon: GraduationCap,
        toneClass:
          'bg-gradient-to-br from-sky-50 to-indigo-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-indigo-900/40 dark:text-cyan-300 dark:border-sky-800/60',
      };
    case 'Technical':
      return {
        icon: Wrench,
        toneClass:
          'bg-gradient-to-br from-teal-50 to-cyan-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-cyan-900/40 dark:text-teal-300 dark:border-teal-800/60',
      };
    case 'Administrative':
      return {
        icon: Briefcase,
        toneClass:
          'bg-gradient-to-br from-amber-50 to-slate-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-slate-900/60 dark:text-amber-300 dark:border-amber-800/60',
      };
    default:
      return {
        icon: UserCheck,
        toneClass:
          'bg-gradient-to-br from-slate-100 to-sky-50 text-slate-700 border-slate-200/80 dark:from-slate-800 dark:to-sky-950/50 dark:text-slate-300 dark:border-slate-700',
      };
  }
}

export function getDamageTypeSymbol(type: DamagedAsset['damageType']): SymbolSpec {
  switch (type) {
    case 'Electrical':
      return {
        icon: Zap,
        toneClass:
          'bg-gradient-to-br from-amber-50 to-red-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-red-900/40 dark:text-amber-300 dark:border-amber-800/60',
      };
    case 'Water':
      return {
        icon: Droplets,
        toneClass:
          'bg-gradient-to-br from-sky-50 to-cyan-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-cyan-900/40 dark:text-cyan-300 dark:border-sky-800/60',
      };
    case 'Wear & Tear':
      return {
        icon: Wrench,
        toneClass:
          'bg-gradient-to-br from-orange-50 to-amber-100 text-orange-700 border-orange-200/80 dark:from-orange-950/70 dark:to-amber-900/40 dark:text-orange-300 dark:border-orange-800/60',
      };
    case 'Accidental':
      return {
        icon: AlertTriangle,
        toneClass:
          'bg-gradient-to-br from-red-50 to-orange-100 text-red-700 border-red-200/80 dark:from-red-950/70 dark:to-orange-900/40 dark:text-red-400 dark:border-red-800/60',
      };
    case 'Obsolete':
      return {
        icon: Archive,
        toneClass:
          'bg-gradient-to-br from-slate-100 to-slate-200 text-slate-700 border-slate-300/80 dark:from-slate-800 dark:to-slate-900 dark:text-slate-300 dark:border-slate-700',
      };
    default:
      return {
        icon: Hammer,
        toneClass:
          'bg-gradient-to-br from-red-50 to-rose-100 text-red-700 border-red-200/80 dark:from-red-950/70 dark:to-rose-900/40 dark:text-red-400 dark:border-red-800/60',
      };
  }
}

export function getUserRoleSymbol(role: UserRole): SymbolSpec {
  switch (role) {
    case 'ADMIN':
      return {
        icon: ShieldCheck,
        toneClass:
          'bg-gradient-to-br from-sky-50 to-indigo-100 text-sky-800 border-sky-200/80 dark:from-sky-950/70 dark:to-indigo-900/40 dark:text-cyan-300 dark:border-sky-800/60',
      };
    case 'INVENTORY_MANAGER':
      return {
        icon: PackageCheck,
        toneClass:
          'bg-gradient-to-br from-teal-50 to-emerald-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-emerald-900/40 dark:text-teal-300 dark:border-teal-800/60',
      };
    case 'DEPARTMENT_MANAGER':
      return {
        icon: Building2,
        toneClass:
          'bg-gradient-to-br from-amber-50 to-orange-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-orange-900/40 dark:text-amber-300 dark:border-amber-800/60',
      };
    default:
      return {
        icon: UserCheck,
        toneClass:
          'bg-gradient-to-br from-slate-100 to-sky-50 text-slate-700 border-slate-200/80 dark:from-slate-800 dark:to-sky-950/50 dark:text-slate-300 dark:border-slate-700',
      };
  }
}

export function getReportSymbol(reportName: string): SymbolSpec {
  const r = reportName.toLowerCase();
  if (r.includes('department')) return getDepartmentSymbol('dept');
  if (r.includes('category')) {
    return {
      icon: FolderTree,
      toneClass:
        'bg-gradient-to-br from-indigo-50 to-sky-100 text-indigo-700 border-indigo-200/80 dark:from-indigo-950/70 dark:to-sky-900/40 dark:text-indigo-300 dark:border-indigo-800/60',
    };
  }
  if (r.includes('low stock')) {
    return {
      icon: AlertTriangle,
      toneClass:
        'bg-gradient-to-br from-amber-50 to-orange-100 text-amber-700 border-amber-200/80 dark:from-amber-950/70 dark:to-orange-900/40 dark:text-amber-300 dark:border-amber-800/60',
    };
  }
  if (r.includes('out of stock')) {
    return {
      icon: XCircle,
      toneClass:
        'bg-gradient-to-br from-red-50 to-rose-100 text-red-700 border-red-200/80 dark:from-red-950/70 dark:to-rose-900/40 dark:text-red-400 dark:border-red-800/60',
    };
  }
  if (r.includes('stock in')) return getTransactionSymbol('STOCK_IN');
  if (r.includes('stock out')) return getTransactionSymbol('STOCK_OUT');
  if (r.includes('supplier')) {
    return {
      icon: Truck,
      toneClass:
        'bg-gradient-to-br from-teal-50 to-cyan-100 text-teal-700 border-teal-200/80 dark:from-teal-950/70 dark:to-cyan-900/40 dark:text-teal-300 dark:border-teal-800/60',
    };
  }
  if (r.includes('purchase')) {
    return {
      icon: ShoppingCart,
      toneClass:
        'bg-gradient-to-br from-emerald-50 to-sky-100 text-emerald-700 border-emerald-200/80 dark:from-emerald-950/70 dark:to-sky-900/40 dark:text-emerald-300 dark:border-emerald-800/60',
    };
  }
  if (r.includes('issued')) return getTransactionSymbol('ISSUE');
  if (r.includes('returned')) return getTransactionSymbol('RETURN');
  if (r.includes('damaged')) return getTransactionSymbol('DAMAGE');
  if (r.includes('valuation')) {
    return {
      icon: Wallet,
      toneClass:
        'bg-gradient-to-br from-sky-50 to-cyan-100 text-sky-800 border-sky-200/80 dark:from-sky-950/70 dark:to-cyan-900/40 dark:text-cyan-300 dark:border-sky-800/60',
    };
  }
  if (r.includes('audit')) {
    return {
      icon: Shield,
      toneClass:
        'bg-gradient-to-br from-slate-100 to-indigo-100 text-indigo-700 border-indigo-200/80 dark:from-slate-800 dark:to-indigo-950/60 dark:text-indigo-300 dark:border-indigo-800/60',
    };
  }
  return {
    icon: FileText,
    toneClass:
      'bg-gradient-to-br from-sky-50 to-blue-100 text-sky-700 border-sky-200/80 dark:from-sky-950/70 dark:to-blue-900/40 dark:text-cyan-300 dark:border-sky-800/60',
  };
}
