import React, { useEffect, useMemo, useState } from 'react';
import {
  Bell,
  CheckCheck,
  ChevronDown,
  ChevronRight,
  LayoutDashboard,
  LogOut,
  Menu,
  Moon,
  Search,
  Settings,
  Sun,
  X,
} from 'lucide-react';
import {
  AppUser,
  InventoryItem,
  ItemCondition,
  NavSection,
} from './types/inventory';
import { buildNavItems, getRoleCapabilities } from './config/navigation';
import { useInventoryStore } from './hooks/useInventoryStore';
import { searchEntities } from './utils/inventoryMath';
import { debugLog } from './utils/logger';
import { ErrorBoundary } from './components/ErrorBoundary';
import { LoginView } from './components/LoginView';
import { DashboardView } from './components/DashboardView';
import { InventoryView } from './components/InventoryView';
import { ItemDetailView } from './components/ItemDetailView';
import { DepartmentInventoryView } from './components/DepartmentInventoryView';
import {
  CategoriesView,
  DepartmentsView,
  EmployeesView,
  SuppliersView,
} from './components/MasterDataViews';
import {
  DamagedItemsView,
  IssuedItemsView,
  LostAssetsView,
  PurchasesView,
  RequestsView,
  ReturnedItemsView,
  StockMovementView,
} from './components/OperationsViews';
import {
  InventoryAuditView,
  InvoicesView,
  PaymentsView,
} from './components/ProcurementFinanceViews';
import {
  JavaArchitectureView,
  SettingsView,
  UsersView,
} from './components/AdminAndReportsViews';
import { ReportsApiView } from './components/ReportsApiView';

export default function App() {
  const store = useInventoryStore();
  const { state, currentUser, toast, notifications, unreadNotificationsCount } = store;

  const [activeNav, setActiveNav] = useState<NavSection>('dashboard');
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [dashboardExpanded, setDashboardExpanded] = useState(true);
  const [selectedDeptId, setSelectedDeptId] = useState<number | null>(null);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [darkMode, setDarkMode] = useState(false);
  const [alertsOpen, setAlertsOpen] = useState(false);
  const [logoutModalOpen, setLogoutModalOpen] = useState(false);
  const [quickSearch, setQuickSearch] = useState('');
  const [globalSearchOpen, setGlobalSearchOpen] = useState(false);
  const [inventoryInitialSearch, setInventoryInitialSearch] = useState('');
  const [detailItemId, setDetailItemId] = useState<number | null>(null);
  const [preselectedItemId, setPreselectedItemId] = useState<number | null>(null);
  const [preselectedInvoiceId, setPreselectedInvoiceId] = useState<number | null>(null);
  const [editingDetailItem, setEditingDetailItem] = useState<InventoryItem | null>(null);
  const [detailEditError, setDetailEditError] = useState('');

  useEffect(() => {
    if (darkMode) {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }, [darkMode]);

  const globalSearchResults = useMemo(
    () => searchEntities(state, quickSearch),
    [state, quickSearch]
  );

  const handleLogin = async (username: string, password: string): Promise<string | null> => {
    const failure = await store.login(username, password);
    if (!failure) {
      setActiveNav('dashboard');
      setDetailItemId(null);
    }
    return failure;
  };

  const handleLogoutConfirm = () => {
    store.logout();
    setLogoutModalOpen(false);
    setMobileMenuOpen(false);
    setDetailItemId(null);
  };

  if (!currentUser) {
    return <LoginView onLoginSuccess={handleLogin} />;
  }

  const {
    isAdmin,
    canManageInventory,
    canApproveRequests,
    canManagerApproveRequests,
  } = getRoleCapabilities(currentUser.role);

  const navItems = buildNavItems(currentUser.role, store.auth?.permissions ?? []);

  const handleNavigate = (section: NavSection) => {
    debugLog('NAVIGATION', `Navigate -> ${section}`);
    setActiveNav(section);
    setDetailItemId(null);
    setMobileMenuOpen(false);
    setAlertsOpen(false);
    setGlobalSearchOpen(false);
  };

  const handleViewItemDetail = (item: InventoryItem) => {
    debugLog('NAVIGATION', `Open item detail -> ${item.itemCode}`);
    setDetailItemId(item.id);
    setActiveNav('inventory');
    setAlertsOpen(false);
    setGlobalSearchOpen(false);
  };

  const handleNavigateWithItem = (section: NavSection, itemId: number) => {
    setPreselectedItemId(itemId);
    setDetailItemId(null);
    setActiveNav(section);
  };

  const handleQuickSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setInventoryInitialSearch(quickSearch);
    setDetailItemId(null);
    setActiveNav('inventory');
    setMobileMenuOpen(false);
    setGlobalSearchOpen(false);
  };

  const detailItem = detailItemId ? state.items.find((i) => i.id === detailItemId) ?? null : null;

  const currentNavLabel = navItems.find((n) => n.id === activeNav)?.label ?? 'Dashboard';
  const activeDeptName = selectedDeptId
    ? state.departments.find((d) => d.id === selectedDeptId)?.name ?? null
    : null;
  const breadcrumbLabel = detailItem
    ? `Inventory - ${detailItem.itemCode}`
    : activeNav === 'dashboard' && activeDeptName
    ? activeDeptName
    : currentNavLabel;

  const userInitials = currentUser.fullName
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() ?? '')
    .join('');

  const sidebarListItems = navItems.filter(
    (n) => n.visible && n.id !== 'dashboard' && n.id !== 'settings'
  );

  const renderSidebarContent = (collapsed: boolean) => (
    <div className="flex flex-col min-h-0 flex-1">
      <nav className="flex-1 overflow-y-auto wru-scroll py-2">
        <div className="border-b border-white/15">
          <button
            onClick={() => {
              if (collapsed) {
                setSelectedDeptId(null);
                handleNavigate('dashboard');
              } else {
                setDashboardExpanded((v) => !v);
                handleNavigate('dashboard');
              }
            }}
            title={collapsed ? 'Dashboard' : undefined}
            className={`w-full flex items-center ${
              collapsed ? 'justify-center px-2 py-3' : 'justify-between px-4 py-3'
            } text-xs font-semibold transition-colors cursor-pointer ${
              activeNav === 'dashboard'
                ? 'bg-white/10 text-white'
                : 'text-slate-100 hover:bg-white/10'
            }`}
          >
            <span className="flex items-center gap-3 min-w-0">
              <LayoutDashboard className="h-4 w-4 text-[#e09f3e] shrink-0" />
              {!collapsed && <span className="truncate">Dashboard</span>}
            </span>
            {!collapsed && (
              <ChevronDown
                className={`h-3.5 w-3.5 text-slate-300 transition-transform duration-150 ${
                  dashboardExpanded ? 'rotate-0' : '-rotate-90'
                }`}
              />
            )}
          </button>

          {!collapsed && dashboardExpanded && (
            <div className="bg-[#011654]/80 py-2 space-y-0.5">
              <button
                onClick={() => {
                  setSelectedDeptId(null);
                  handleNavigate('dashboard');
                }}
                className={`w-full text-left pl-10 pr-4 py-2 text-xs flex items-center gap-2 transition-colors cursor-pointer ${
                  activeNav === 'dashboard' && selectedDeptId === null
                    ? 'text-[#e09f3e] font-semibold'
                    : 'text-slate-200 hover:text-white'
                }`}
              >
                <span aria-hidden="true">&gt;</span>
                <span className="truncate">All Campus Stock</span>
              </button>
              {state.departments.map((dept) => (
                <button
                  key={dept.id}
                  onClick={() => {
                    setSelectedDeptId(dept.id);
                    handleNavigate('dashboard');
                  }}
                  className={`w-full text-left pl-10 pr-4 py-2 text-xs flex items-center gap-2 transition-colors cursor-pointer ${
                    activeNav === 'dashboard' && selectedDeptId === dept.id
                      ? 'text-[#e09f3e] font-semibold'
                      : 'text-slate-200 hover:text-white'
                  }`}
                >
                  <span aria-hidden="true">&gt;</span>
                  <span className="truncate">{dept.name}</span>
                </button>
              ))}
            </div>
          )}
        </div>

        {sidebarListItems.map((item) => {
          const Icon = item.icon;
          const active = activeNav === item.id;
          return (
            <button
              key={item.id}
              onClick={() => handleNavigate(item.id)}
              title={collapsed ? item.label : undefined}
              className={`group w-full flex items-center ${
                collapsed ? 'justify-center px-2 py-3.5' : 'justify-between px-4 py-3'
              } border-b border-white/15 text-[13px] font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                active
                  ? 'bg-white/12 text-[#e09f3e] font-semibold'
                  : 'text-slate-100 hover:bg-white/8 hover:text-white'
              }`}
            >
              <span className="flex items-center gap-3.5 min-w-0">
                <Icon
                  className={`h-4 w-4 shrink-0 transition-transform duration-150 group-hover:scale-110 ${
                    active ? 'text-[#f3b64d]' : 'text-[#e09f3e]'
                  }`}
                />
                {!collapsed && <span className="truncate">{item.label}</span>}
              </span>
              {!collapsed && (
                <ChevronRight
                  className={`h-3.5 w-3.5 shrink-0 ${
                    active ? 'text-[#f3b64d]' : 'text-slate-300/80'
                  }`}
                />
              )}
            </button>
          );
        })}
      </nav>

      <div className="border-t border-white/20 bg-[#01144d] px-3 py-3">
        {collapsed ? (
          <div className="flex flex-col items-center gap-2">
            <button
              onClick={() => handleNavigate('settings')}
              title="Settings"
              className={`rounded-lg p-2 transition-colors cursor-pointer ${
                activeNav === 'settings' ? 'bg-white/15 text-[#f3b64d]' : 'text-slate-200 hover:bg-white/10'
              }`}
            >
              <Settings className="h-4 w-4 text-[#e09f3e]" />
            </button>
            <button
              onClick={() => setLogoutModalOpen(true)}
              title="Logout"
              className="rounded-lg p-2 text-slate-200 hover:bg-red-500/20 hover:text-red-200 transition-colors cursor-pointer"
            >
              <LogOut className="h-4 w-4 text-[#e09f3e]" />
            </button>
          </div>
        ) : (
          <div className="flex items-center justify-between text-xs font-medium">
            <button
              onClick={() => handleNavigate('settings')}
              className={`flex-1 flex items-center justify-center gap-2 py-1 rounded-lg transition-colors cursor-pointer ${
                activeNav === 'settings'
                  ? 'text-[#f3b64d] font-semibold'
                  : 'text-slate-100 hover:text-[#f3b64d]'
              }`}
            >
              <Settings className="h-4 w-4 text-[#e09f3e]" />
              <span>Settings</span>
            </button>
            <span className="h-4 w-px bg-white/25 mx-1" aria-hidden="true" />
            <button
              onClick={() => setLogoutModalOpen(true)}
              className="flex-1 flex items-center justify-center gap-2 py-1 rounded-lg text-slate-100 hover:text-red-200 transition-colors cursor-pointer"
            >
              <LogOut className="h-4 w-4 text-[#e09f3e]" />
              <span>Logout</span>
            </button>
          </div>
        )}
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex flex-col bg-[#eef1f5] dark:bg-[#060d1a] text-slate-900 dark:text-slate-100">
      {/* Top ERP Header Row */}
      <header className="sticky top-0 z-30 flex items-stretch gap-0 lg:gap-6 bg-[#eef1f5] dark:bg-[#060d1a] pt-3 px-3 sm:px-5 pb-3 no-print">
        <div
          className={`flex items-center justify-between gap-2.5 rounded-xl bg-white dark:bg-slate-900 border border-slate-200/80 dark:border-slate-800 px-3.5 py-2.5 shadow-xs shrink-0 transition-[width] duration-200 ${
            sidebarCollapsed ? 'lg:w-[78px]' : 'lg:w-64'
          }`}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <img
              src="/assets/aistudio/image_77625145.png"
              alt="Werabe University Logo"
              referrerPolicy="no-referrer"
              className="h-11 w-11 rounded-xl bg-white object-contain p-0.5 shadow-xs shrink-0"
            />
            {!sidebarCollapsed && (
              <div className="hidden sm:block leading-tight min-w-0">
                <div className="font-display text-[13px] font-bold tracking-tight text-[#021d6b] dark:text-white truncate">
                  WERABE
                </div>
                <div className="font-display text-[10px] font-bold tracking-wider text-[#9e6612] dark:text-amber-400 truncate">
                  UNIVERSITY
                </div>
              </div>
            )}
          </div>
          <button
            onClick={() => setMobileMenuOpen(true)}
            aria-label="Open Navigation Menu"
            className="lg:hidden rounded-lg p-1.5 text-[#021d6b] dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 cursor-pointer"
          >
            <Menu className="h-5 w-5" />
          </button>
          <button
            onClick={() => setSidebarCollapsed((v) => !v)}
            aria-label={sidebarCollapsed ? 'Expand Sidebar' : 'Collapse Sidebar'}
            className="hidden lg:inline-flex rounded-lg p-1.5 text-[#021d6b] dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <Menu className="h-5 w-5" />
          </button>
        </div>

        {/* Top-Right Warm Golden-Ochre ERP Bar */}
        <div className="flex-1 ml-2.5 lg:ml-0 flex items-center justify-between gap-4 sm:gap-6 rounded-xl bg-gradient-to-r from-[#9e6612] via-[#a86e17] to-[#966010] dark:from-[#72490c] dark:via-[#80520f] dark:to-[#66410a] text-white px-5 sm:px-6 py-2.5 shadow-sm min-w-0">
          <div className="font-display text-xs sm:text-sm font-bold tracking-wide uppercase whitespace-nowrap truncate">
            WERABE UNIVERSITY INVENTORY ERP
          </div>

          {/* Centered Global Search Input + Live Results Dropdown */}
          <form onSubmit={handleQuickSearchSubmit} className="hidden md:flex flex-1 max-w-md relative">
            <div className="relative w-full">
              <Search className="h-4 w-4 text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={quickSearch}
                onFocus={() => setGlobalSearchOpen(true)}
                onChange={(e) => {
                  setQuickSearch(e.target.value);
                  setGlobalSearchOpen(true);
                }}
                placeholder="Global search: item, barcode, employee, supplier, invoice..."
                className="w-full rounded-full bg-white text-slate-900 placeholder:text-slate-400 pl-10 pr-8 py-1.5 text-xs focus:outline-none focus:ring-2 focus:ring-[#021d6b]/40 shadow-xs"
              />
              {quickSearch && (
                <button
                  type="button"
                  onClick={() => {
                    setQuickSearch('');
                    setGlobalSearchOpen(false);
                  }}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-700 cursor-pointer"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              )}
            </div>

            {globalSearchOpen && quickSearch.trim() !== '' && (
              <div className="absolute left-0 right-0 top-10 z-50 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-2 shadow-2xl text-slate-900 dark:text-slate-100 max-h-80 overflow-y-auto wru-scroll">
                <div className="flex items-center justify-between px-2.5 py-1.5 text-[10px] font-bold uppercase tracking-wider text-slate-400 border-b border-slate-100 dark:border-slate-800">
                  <span>Global Search Results ({globalSearchResults.length})</span>
                  <button
                    type="button"
                    onClick={() => setGlobalSearchOpen(false)}
                    className="text-slate-400 hover:text-slate-700 cursor-pointer"
                  >
                    Close
                  </button>
                </div>
                {globalSearchResults.length === 0 ? (
                  <div className="px-3 py-4 text-xs text-slate-500 text-center">
                    No matching inventory, employee, supplier, invoice, or asset code found.
                  </div>
                ) : (
                  <div className="divide-y divide-slate-100 dark:divide-slate-800">
                    {globalSearchResults.map((res) => (
                      <button
                        key={res.key}
                        type="button"
                        onClick={() => {
                          if (res.itemId) {
                            setDetailItemId(res.itemId);
                            setActiveNav('inventory');
                          } else {
                            if (res.inventorySearch) setInventoryInitialSearch(res.inventorySearch);
                            setDetailItemId(null);
                            setActiveNav(res.targetNav);
                          }
                          setGlobalSearchOpen(false);
                        }}
                        className="w-full text-left px-3 py-2 hover:bg-sky-50 dark:hover:bg-slate-800/60 rounded-xl flex items-center justify-between gap-3 transition-colors cursor-pointer"
                      >
                        <div className="min-w-0">
                          <div className="text-xs font-semibold truncate">{res.title}</div>
                          <div className="text-[11px] text-slate-500 truncate">{res.subtitle}</div>
                        </div>
                        <span className="shrink-0 rounded-md bg-slate-100 dark:bg-slate-800 px-2 py-0.5 text-[10px] font-bold text-[#021d6b] dark:text-cyan-300">
                          {res.type}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </form>

          {/* Right Controls: Notification Center, Theme Toggle, Profile */}
          <div className="flex items-center gap-2 sm:gap-3 border-l border-white/25 pl-3 shrink-0">
            <button
              onClick={() => setAlertsOpen((v) => !v)}
              title={`Notification Center (${unreadNotificationsCount} unread)`}
              className="relative inline-flex items-center gap-1.5 rounded-lg bg-white/10 hover:bg-white/20 px-2.5 py-1.5 text-xs font-semibold text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Bell className="h-4 w-4" />
              <span className="tabular-nums hidden sm:inline">{unreadNotificationsCount}</span>
              {unreadNotificationsCount > 0 && (
                <span className="h-2 w-2 rounded-full bg-red-400 animate-pulse" />
              )}
            </button>

            <button
              onClick={() => setDarkMode((v) => !v)}
              aria-label="Toggle Light/Dark Theme"
              className="rounded-lg bg-white/10 hover:bg-white/20 p-1.5 text-white transition-colors cursor-pointer"
            >
              {darkMode ? <Sun className="h-4 w-4 text-amber-200" /> : <Moon className="h-4 w-4" />}
            </button>

            <button
              onClick={() => handleNavigate('settings')}
              className="flex items-center gap-2 rounded-full bg-white/10 hover:bg-white/20 pl-1 pr-2.5 py-1 transition-colors cursor-pointer"
            >
              <div className="flex h-7 w-7 items-center justify-center rounded-full bg-white text-[11px] font-bold text-[#021d6b]">
                {userInitials}
              </div>
              <div className="hidden sm:block text-left leading-tight">
                <div className="text-xs font-semibold text-white whitespace-nowrap">
                  {currentUser.fullName}
                </div>
                <div className="text-[10px] text-amber-100/90 whitespace-nowrap">
                  {currentUser.role}
                </div>
              </div>
            </button>
          </div>
        </div>
      </header>

      {/* Body Split */}
      <div className="flex-1 flex min-h-0 px-3 sm:px-5 pb-6 gap-0 lg:gap-6">
        <aside
          className={`hidden lg:flex flex-col justify-between shrink-0 rounded-2xl overflow-hidden bg-gradient-to-b from-[#021d6b] via-[#021859] to-[#011245] text-white shadow-lg transition-[width] duration-200 ease-out no-print ${
            sidebarCollapsed ? 'w-[78px]' : 'w-64'
          }`}
        >
          {renderSidebarContent(sidebarCollapsed)}
        </aside>

        {mobileMenuOpen && (
          <div className="fixed inset-0 z-50 flex lg:hidden no-print">
            <div
              className="fixed inset-0 bg-slate-950/60 backdrop-blur-xs"
              onClick={() => setMobileMenuOpen(false)}
            />
            <aside className="relative z-10 w-72 max-w-[85vw] flex flex-col justify-between bg-gradient-to-b from-[#021d6b] via-[#021859] to-[#011245] text-white shadow-2xl">
              <div className="flex items-center justify-between px-4 py-3 border-b border-white/15">
                <div className="flex items-center gap-2.5">
                  <img
                    src="/assets/aistudio/image_77625145.png"
                    alt="Werabe University Logo"
                    referrerPolicy="no-referrer"
                    className="h-10 w-10 rounded-xl bg-white object-contain p-0.5"
                  />
                  <div className="leading-tight">
                    <div className="text-xs font-bold text-white">WERABE UNIVERSITY</div>
                    <div className="text-[10px] text-[#e09f3e]">Inventory System</div>
                  </div>
                </div>
                <button
                  onClick={() => setMobileMenuOpen(false)}
                  aria-label="Close Menu"
                  className="rounded-lg p-1.5 text-slate-200 hover:bg-white/10 hover:text-white cursor-pointer"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
              {renderSidebarContent(false)}
            </aside>
          </div>
        )}

        {/* Main Column */}
        <div className="flex-1 flex flex-col min-w-0">
          {alertsOpen && (
            <div className="fixed right-4 sm:right-6 top-16 z-40 w-96 max-w-[calc(100vw-2rem)] animate-modal-in rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-4 shadow-2xl no-print">
              <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-2.5 mb-3">
                <span className="text-xs font-bold text-slate-900 dark:text-white flex items-center gap-1.5">
                  <Bell className="h-3.5 w-3.5 text-[#9e6612]" /> Notification Center ({unreadNotificationsCount} unread)
                </span>
                <div className="flex items-center gap-2">
                  {unreadNotificationsCount > 0 && (
                    <button
                      type="button"
                      onClick={store.markAllNotificationsRead}
                      className="inline-flex items-center gap-1 text-[11px] font-semibold text-sky-700 dark:text-cyan-300 hover:underline cursor-pointer"
                    >
                      <CheckCheck className="h-3.5 w-3.5" /> Mark all read
                    </button>
                  )}
                  <button
                    onClick={() => setAlertsOpen(false)}
                    className="rounded-md p-1 text-slate-400 hover:text-slate-600 cursor-pointer"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </div>
              {notifications.length === 0 ? (
                <p className="text-xs text-slate-500 py-3 text-center">
                  All stock, invoices, custody, and request notifications are clear.
                </p>
              ) : (
                <div className="space-y-2 max-h-80 overflow-y-auto wru-scroll text-xs">
                  {notifications.map((n) => {
                    const isRead = state.readNotificationIds.includes(n.id);
                    return (
                      <button
                        key={n.id}
                        type="button"
                        onClick={() => {
                          store.markNotificationRead(n.id);
                          if (n.targetItemId) {
                            setDetailItemId(n.targetItemId);
                            setActiveNav('inventory');
                            setAlertsOpen(false);
                          } else {
                            handleNavigate(n.targetNav);
                          }
                        }}
                        className={`w-full text-left border rounded-xl px-3 py-2 transition-colors cursor-pointer ${
                          isRead
                            ? 'border-slate-100 dark:border-slate-800 opacity-65 hover:opacity-100'
                            : n.severity === 'critical'
                            ? 'border-red-200 dark:border-red-900/50 bg-red-50/60 dark:bg-red-950/20'
                            : 'border-amber-200 dark:border-amber-900/40 bg-amber-50/50 dark:bg-amber-950/15'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-semibold text-slate-900 dark:text-white truncate">{n.title}</span>
                          {!isRead && <span className="h-2 w-2 rounded-full bg-[#021d6b] dark:bg-cyan-400 shrink-0" />}
                        </div>
                        <div className="text-[11px] text-slate-600 dark:text-slate-300 mt-0.5">{n.message}</div>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {/* API status: distinct from loading/empty/authorisation states */}
          {store.apiStatus === 'error' && store.apiError && (
            <div className="mx-1 mb-3 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-4 py-3 text-xs font-medium text-red-700 dark:text-red-300 no-print">
              <span>{store.apiError}</span>
              <button
                onClick={() => void store.retryApiLoad()}
                className="rounded-lg border border-red-300 dark:border-red-700 px-3 py-1.5 font-semibold hover:bg-red-100 dark:hover:bg-red-900/50 cursor-pointer"
              >
                Retry
              </button>
            </div>
          )}

          {/* Breadcrumb Bar */}
          <div className="px-1 pt-1.5 pb-4 flex items-center justify-between gap-4 no-print">
            <div className="font-display text-[13px] font-semibold">
              <button
                onClick={() => {
                  setSelectedDeptId(null);
                  handleNavigate('dashboard');
                }}
                className="text-[#021d6b] dark:text-cyan-300 hover:underline cursor-pointer"
              >
                Home
              </button>
              <span className="mx-2 text-slate-400">-</span>
              <span className="text-[#9e6612] dark:text-amber-400">{breadcrumbLabel}</span>
            </div>
            {activeNav === 'dashboard' && selectedDeptId !== null && (
              <button
                onClick={() => setSelectedDeptId(null)}
                className="text-xs font-semibold text-[#021d6b] dark:text-cyan-300 hover:underline cursor-pointer"
              >
                Show All Departments
              </button>
            )}
          </div>

          {/* Viewport Content wrapped in per-view ErrorBoundary */}
          <main className="flex-1 max-w-[1440px] w-full mx-auto">
            {store.apiStatus === 'loading' ? (
              <div className="rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-10 text-center text-sm font-semibold text-slate-600 dark:text-slate-300">
                Loading...
              </div>
            ) : (
            <ErrorBoundary key={`${activeNav}-${detailItemId ?? 'list'}`} scope={breadcrumbLabel}>
              {detailItem ? (
                <ItemDetailView
                  item={detailItem}
                  categories={state.categories}
                  departments={state.departments}
                  suppliers={state.suppliers}
                  transactions={state.transactions}
                  issued={state.issued}
                  damaged={state.damaged}
                  lostAssets={state.lostAssets}
                  canEdit={canManageInventory}
                  onBack={() => setDetailItemId(null)}
                  onEditItem={(it) => {
                    setDetailEditError('');
                    setEditingDetailItem({ ...it });
                  }}
                  onNavigateWithItem={handleNavigateWithItem}
                />
              ) : (
                <>
                  {activeNav === 'dashboard' && (
                    <DashboardView
                      items={state.items}
                      categories={state.categories}
                      departments={state.departments}
                      suppliers={state.suppliers}
                      transactions={state.transactions}
                      purchases={state.purchases}
                      invoices={state.invoices}
                      payments={state.payments}
                      issued={state.issued}
                      damaged={state.damaged}
                      lostAssets={state.lostAssets}
                      requests={state.requests}
                      dashboard={store.apiDashboard}
                      selectedDepartmentId={selectedDeptId}
                      onSelectDepartment={setSelectedDeptId}
                      onNavigate={handleNavigate}
                      onViewItemDetail={handleViewItemDetail}
                    />
                  )}

                  {activeNav === 'inventory' && (
                    <InventoryView
                      items={state.items}
                      categories={state.categories}
                      departments={state.departments}
                      suppliers={state.suppliers}
                      canEdit={canManageInventory}
                      initialSearch={inventoryInitialSearch}
                      onAddItem={store.addItem}
                      onUpdateItem={store.updateItem}
                      onDeleteItem={store.deleteItem}
                      onViewDetail={handleViewItemDetail}
                    />
                  )}

                  {activeNav === 'department-inventory' && (
                    <DepartmentInventoryView
                      departments={state.departments}
                      items={state.items}
                      categories={state.categories}
                      issued={state.issued}
                      damaged={state.damaged}
                      onViewItemDetail={handleViewItemDetail}
                    />
                  )}

                  {activeNav === 'inventory-audit' && (
                    <InventoryAuditView
                      audits={state.audits}
                      items={state.items}
                      currentUserName={currentUser.fullName}
                      onRecordAudit={store.recordAudit}
                    />
                  )}

                  {activeNav === 'categories' && (
                    <CategoriesView
                      categories={state.categories}
                      items={state.items}
                      onSave={store.saveCategory}
                      onDelete={store.deleteCategory}
                    />
                  )}

                  {activeNav === 'departments' && (
                    <DepartmentsView
                      departments={state.departments}
                      onSave={store.saveDepartment}
                      onDelete={store.deleteDepartment}
                    />
                  )}

                  {activeNav === 'employees' && (
                    <EmployeesView
                      employees={state.employees}
                      departments={state.departments}
                      onSave={store.saveEmployee}
                      onDelete={store.deleteEmployee}
                    />
                  )}

                  {activeNav === 'suppliers' && (
                    <SuppliersView
                      suppliers={state.suppliers}
                      purchases={state.purchases}
                      invoices={state.invoices}
                      payments={state.payments}
                      onSave={store.saveSupplier}
                      onDelete={store.deleteSupplier}
                    />
                  )}

                  {activeNav === 'purchases' && (
                    <PurchasesView
                      purchases={state.purchases}
                      items={state.items}
                      suppliers={state.suppliers}
                      currentUserName={currentUser.fullName}
                      onRecordPurchase={store.recordPurchase}
                      onUpdatePurchase={store.updatePurchase}
                      onTransitionPurchase={store.transitionPurchase}
                    />
                  )}

                  {activeNav === 'invoices' && (
                    <InvoicesView
                      invoices={state.invoices}
                      suppliers={state.suppliers}
                      canManage={canManageInventory}
                      onCreateInvoice={store.createInvoice}
                      onCancelInvoice={store.cancelInvoice}
                      onJumpToPayment={(invoiceId) => {
                        setPreselectedInvoiceId(invoiceId);
                        setActiveNav('payments');
                      }}
                    />
                  )}

                  {activeNav === 'payments' && (
                    <PaymentsView
                      payments={state.payments}
                      invoices={state.invoices}
                      suppliers={state.suppliers}
                      currentUserName={currentUser.fullName}
                      initialInvoiceId={preselectedInvoiceId}
                      onRecordPayment={store.recordPayment}
                    />
                  )}

                  {activeNav === 'stock-in' && (
                    <StockMovementView
                      mode="in"
                      items={state.items}
                      suppliers={state.suppliers}
                      departments={state.departments}
                      purchases={state.purchases}
                      transactions={state.transactions}
                      currentUserName={currentUser.fullName}
                      initialItemId={preselectedItemId}
                      onStockIn={store.stockIn}
                      onStockOut={store.stockOut}
                    />
                  )}

                  {activeNav === 'stock-out' && (
                    <StockMovementView
                      mode="out"
                      items={state.items}
                      suppliers={state.suppliers}
                      departments={state.departments}
                      purchases={state.purchases}
                      transactions={state.transactions}
                      currentUserName={currentUser.fullName}
                      initialItemId={preselectedItemId}
                      onStockIn={store.stockIn}
                      onStockOut={store.stockOut}
                    />
                  )}

                  {activeNav === 'issued-items' && (
                    <IssuedItemsView
                      issued={state.issued}
                      items={state.items}
                      employees={state.employees}
                      departments={state.departments}
                      canManage={canManageInventory}
                      currentUserName={currentUser.fullName}
                      initialItemId={preselectedItemId}
                      onIssue={store.issueItem}
                      onMarkIssueStatus={store.markIssueStatus}
                    />
                  )}

                  {activeNav === 'returned-items' && (
                    <ReturnedItemsView
                      returned={state.returned}
                      issued={state.issued}
                      items={state.items}
                      employees={state.employees}
                      onRecordReturn={store.recordReturn}
                    />
                  )}

                  {activeNav === 'damaged-items' && (
                    <DamagedItemsView
                      damaged={state.damaged}
                      items={state.items}
                      onRecordDamage={store.recordDamage}
                      onUpdateDamageStatus={store.updateDamageStatus}
                    />
                  )}

                  {activeNav === 'lost-assets' && (
                    <LostAssetsView
                      lostAssets={state.lostAssets}
                      items={state.items}
                      employees={state.employees}
                      departments={state.departments}
                      currentUserName={currentUser.fullName}
                      onReportLost={store.reportLost}
                      onUpdateLostStatus={store.updateLostStatus}
                    />
                  )}

                  {activeNav === 'requests' && (
                    <RequestsView
                      requests={state.requests}
                      items={state.items}
                      departments={state.departments}
                      canManagerApprove={canManagerApproveRequests}
                      canApprove={canApproveRequests}
                      canComplete={canManageInventory}
                      currentUserName={currentUser.fullName}
                      onSubmitRequest={store.submitRequest}
                      onUpdateStatus={store.updateRequestStatus}
                    />
                  )}

                  {activeNav === 'reports' && <ReportsApiView />}

                  {activeNav === 'users' && (
                    <UsersView
                      users={state.users}
                      departments={state.departments}
                      roles={store.apiRoles}
                      permissions={store.apiPermissions}
                      onSaveUser={store.saveUser}
                      onChangePassword={store.changePassword}
                    />
                  )}

                  {activeNav === 'settings' && (
                    <SettingsView
                      currentUser={currentUser}
                      darkMode={darkMode}
                      onToggleDarkMode={() => setDarkMode((v) => !v)}
                      auditLogs={state.auditLogs}
                      onResetDemoData={store.resetToSeedData}
                    />
                  )}

                  {activeNav === 'java-source' && <JavaArchitectureView />}
                </>
              )}
            </ErrorBoundary>
            )}
          </main>

          <footer className="mt-6 pt-3 pb-1 px-1 text-[11px] font-medium text-[#a33b2e] dark:text-amber-400/80 no-print">
            Copyright Werabe University 2026. All Rights Reserved.
          </footer>
        </div>
      </div>

      {/* Toast Notification */}
      {toast && (
        <div
          className={`fixed bottom-5 right-5 z-50 animate-modal-in rounded-xl px-4 py-3 text-xs font-semibold text-white shadow-xl no-print ${
            toast.tone === 'error' ? 'bg-red-600' : 'bg-[#0b2c66] dark:bg-sky-700'
          }`}
        >
          {toast.text}
        </div>
      )}

      {/* Quick Edit Item Modal triggered from ItemDetailView */}
      {editingDetailItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs no-print">
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setDetailEditError('');
              const err = store.updateItem(editingDetailItem);
              if (err) {
                setDetailEditError(err);
                return;
              }
              setEditingDetailItem(null);
            }}
            className="animate-modal-in w-full max-w-lg rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl space-y-3.5 text-xs"
          >
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-slate-800 pb-3">
              <h3 className="text-base font-bold text-slate-900 dark:text-white">
                Edit Asset: {editingDetailItem.itemCode}
              </h3>
              <button
                type="button"
                onClick={() => setEditingDetailItem(null)}
                className="rounded-lg p-1 text-slate-400 hover:text-slate-700 cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Item Name</label>
                <input
                  value={editingDetailItem.itemName}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, itemName: e.target.value })}
                  className="wru-input"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Barcode</label>
                <input
                  value={editingDetailItem.barcode ?? editingDetailItem.itemCode}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, barcode: e.target.value })}
                  className="wru-input font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Quantity</label>
                <input
                  type="number"
                  min="0"
                  value={editingDetailItem.quantity}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, quantity: Math.max(0, Number(e.target.value) || 0) })}
                  className="wru-input font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Unit Price (ETB)</label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={editingDetailItem.unitPrice}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, unitPrice: Math.max(0, Number(e.target.value) || 0) })}
                  className="wru-input font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Min Stock Level</label>
                <input
                  type="number"
                  min="0"
                  value={editingDetailItem.minStockLevel}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, minStockLevel: Math.max(0, Number(e.target.value) || 0) })}
                  className="wru-input font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Max Stock Level</label>
                <input
                  type="number"
                  min="0"
                  value={editingDetailItem.maxStockLevel}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, maxStockLevel: Math.max(0, Number(e.target.value) || 0) })}
                  className="wru-input font-mono"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Location</label>
                <input
                  value={editingDetailItem.location}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, location: e.target.value })}
                  className="wru-input"
                />
              </div>
              <div>
                <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Condition</label>
                <select
                  value={editingDetailItem.condition}
                  onChange={(e) => setEditingDetailItem({ ...editingDetailItem, condition: e.target.value as ItemCondition })}
                  className="wru-input"
                >
                  {['New', 'Excellent', 'Good', 'Fair', 'Damaged'].map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </select>
              </div>
            </div>
            {detailEditError && (
              <div className="rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-red-700">{detailEditError}</div>
            )}
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setEditingDetailItem(null)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="rounded-xl bg-[#021d6b] hover:bg-[#052a8f] px-4 py-2 font-semibold text-white cursor-pointer"
              >
                Save Changes
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Logout Confirmation Modal */}
      {logoutModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs no-print">
          <div className="animate-modal-in w-full max-w-sm rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900 dark:text-white">Sign Out</h3>
            <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-300">
              Sign out of Werabe University Inventory Management System?
            </p>
            <div className="mt-5 flex justify-end gap-2.5 text-xs">
              <button
                onClick={() => setLogoutModalOpen(false)}
                className="rounded-xl border border-slate-200 dark:border-slate-700 px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer"
              >
                Cancel
              </button>
              <button
                onClick={handleLogoutConfirm}
                className="rounded-xl bg-red-600 hover:bg-red-500 px-4 py-2 font-semibold text-white cursor-pointer"
              >
                Logout
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
