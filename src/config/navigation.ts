import React from 'react';
import {
  AlertTriangle,
  ArrowDownToLine,
  ArrowUpFromLine,
  BarChart3,
  Building2,
  ClipboardCheck,
  ClipboardList,
  Code2,
  CreditCard,
  FileText,
  FolderTree,
  Layers,
  LayoutDashboard,
  Package,
  Receipt,
  RotateCcw,
  Settings,
  ShieldAlert,
  ShoppingCart,
  Truck,
  UserCheck,
  Users,
} from 'lucide-react';
import { NavSection, UserRole } from '../types/inventory';

export type NavGroup = 'Overview' | 'Registry & Masters' | 'Stock & Asset Flow' | 'Governance';

export interface NavItemConfig {
  id: NavSection;
  label: string;
  group: NavGroup;
  icon: React.ComponentType<{ className?: string }>;
  iconTone: string;
  visible: boolean;
}

export function getRoleCapabilities(role: UserRole) {
  const isAdmin = role === 'ADMIN';
  const isInvMgr = role === 'INVENTORY_MANAGER';
  const isDeptMgr = role === 'DEPARTMENT_MANAGER';

  return {
    isAdmin,
    isInvMgr,
    isDeptMgr,
    canManageInventory: isAdmin || isInvMgr,
    canApproveRequests: isAdmin || isInvMgr,
    canManagerApproveRequests: isAdmin || isDeptMgr,
  };
}

/** Permissions come from the signed-in session and are UX-only; the API remains authoritative. */
export function buildNavItems(role: UserRole, permissions: string[] = []): NavItemConfig[] {
  const { isAdmin, isInvMgr, isDeptMgr, canManageInventory } = getRoleCapabilities(role);
  const mayViewReports = permissions.includes('REPORTS_EXPORT');
  const mayAdminUsers = permissions.includes('USER_ADMIN');

  return [
    { id: 'dashboard', label: 'Dashboard', group: 'Overview', icon: LayoutDashboard, iconTone: 'bg-sky-500/20 text-cyan-300', visible: true },
    { id: 'inventory', label: 'Inventory', group: 'Overview', icon: Package, iconTone: 'bg-blue-500/20 text-sky-300', visible: true },
    { id: 'department-inventory', label: 'Dept Inventory', group: 'Overview', icon: Layers, iconTone: 'bg-cyan-500/20 text-cyan-300', visible: true },
    { id: 'inventory-audit', label: 'Inventory Audit', group: 'Overview', icon: ClipboardCheck, iconTone: 'bg-teal-500/20 text-teal-300', visible: canManageInventory },
    { id: 'categories', label: 'Categories', group: 'Registry & Masters', icon: FolderTree, iconTone: 'bg-indigo-500/20 text-indigo-300', visible: canManageInventory },
    { id: 'departments', label: 'Departments', group: 'Registry & Masters', icon: Building2, iconTone: 'bg-cyan-500/20 text-cyan-300', visible: isAdmin || isDeptMgr || isInvMgr },
    { id: 'employees', label: 'Employees', group: 'Registry & Masters', icon: UserCheck, iconTone: 'bg-teal-500/20 text-teal-300', visible: isAdmin || isInvMgr || isDeptMgr },
    { id: 'suppliers', label: 'Suppliers', group: 'Registry & Masters', icon: Truck, iconTone: 'bg-emerald-500/20 text-emerald-300', visible: canManageInventory },
    { id: 'purchases', label: 'Purchases', group: 'Stock & Asset Flow', icon: ShoppingCart, iconTone: 'bg-emerald-500/20 text-emerald-300', visible: canManageInventory },
    { id: 'invoices', label: 'Supplier Invoices', group: 'Stock & Asset Flow', icon: Receipt, iconTone: 'bg-amber-500/20 text-amber-300', visible: canManageInventory },
    { id: 'payments', label: 'Payments', group: 'Stock & Asset Flow', icon: CreditCard, iconTone: 'bg-emerald-500/20 text-emerald-300', visible: canManageInventory },
    { id: 'stock-in', label: 'Stock In', group: 'Stock & Asset Flow', icon: ArrowDownToLine, iconTone: 'bg-green-500/20 text-green-300', visible: canManageInventory },
    { id: 'stock-out', label: 'Stock Out', group: 'Stock & Asset Flow', icon: ArrowUpFromLine, iconTone: 'bg-amber-500/20 text-amber-300', visible: canManageInventory },
    { id: 'issued-items', label: 'Issued Items', group: 'Stock & Asset Flow', icon: ClipboardList, iconTone: 'bg-sky-500/20 text-sky-300', visible: true },
    { id: 'returned-items', label: 'Returned Items', group: 'Stock & Asset Flow', icon: RotateCcw, iconTone: 'bg-teal-500/20 text-teal-300', visible: canManageInventory },
    { id: 'damaged-items', label: 'Damaged Items', group: 'Stock & Asset Flow', icon: ShieldAlert, iconTone: 'bg-red-500/20 text-red-300', visible: canManageInventory },
    { id: 'lost-assets', label: 'Lost Assets', group: 'Stock & Asset Flow', icon: AlertTriangle, iconTone: 'bg-rose-500/20 text-rose-300', visible: canManageInventory },
    { id: 'requests', label: 'Requests', group: 'Stock & Asset Flow', icon: FileText, iconTone: 'bg-orange-500/20 text-orange-300', visible: true },
    { id: 'reports', label: 'Reports', group: 'Governance', icon: BarChart3, iconTone: 'bg-violet-500/20 text-violet-300', visible: mayViewReports },
    { id: 'users', label: 'Users', group: 'Governance', icon: Users, iconTone: 'bg-cyan-500/20 text-cyan-300', visible: mayAdminUsers },
    { id: 'settings', label: 'Settings', group: 'Governance', icon: Settings, iconTone: 'bg-slate-500/25 text-slate-300', visible: true },
    { id: 'java-source', label: 'Java 21 & SQL', group: 'Governance', icon: Code2, iconTone: 'bg-indigo-500/20 text-indigo-300', visible: true },
  ];
}
