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
  PanelLeftClose,
  PanelLeftOpen,
  Search,
  Settings,
  Sun,
  X,
} from 'lucide-react';
import {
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
  const [darkMode, setDarkMode] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wru_theme');
      return saved ? saved === 'dark' : true;
    } catch {
      return true;
    }
  });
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
    try {
      localStorage.setItem('wru_theme', darkMode ? 'dark' : 'light');
    } catch {
      // Ignore storage access restrictions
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
    ? `Inventory · ${detailItem.itemCode}`
    : activeNav === 'dashboard' && activeDeptName
    ? activeDeptName
    : currentNavLabel;

  const userInitials = currentUser.fullName
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() ?? '')
    .join('');

  const todayFormatted = new Date().toLocaleDateString('en-GB', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });

  const sidebarListItems = navItems.filter(
    (n) => n.visible && n.id !== 'dashboard' && n.id !== 'settings'
  );

  const renderSidebarContent = (collapsed: boolean) => (
    <div className="flex flex-col min-h-0 flex-1">
      {/* Brand Block */}
      <div
        className={`flex items-center ${
          collapsed ? 'justify-center px-2 py-4' : 'justify-between px-4 py-4'
        } border-b border-slate-200/80 dark:border-[#1A1F2B]`}
      >
        <button
          type="button"
          onClick={() => {
            setSelectedDeptId(null);
            handleNavigate('dashboard');
          }}
          className="flex items-center gap-3 min-w-0 cursor-pointer text-left"
        >
          <img
            src="/assets/aistudio/image_77625145.png"
            alt="Werabe University Logo"
            referrerPolicy="no-referrer"
            className="h-9 w-9 rounded-xl bg-white object-contain p-0.5 shadow-xs ring-1 ring-slate-200 dark:ring-white/10 shrink-0"
          />
          {!collapsed && (
            <div className="leading-tight min-w-0">
              <div className="font-display text-sm font-bold tracking-tight text-slate-900 dark:text-white truncate">
                Werabe Univ.
              </div>
              <div className="text-[10px] font-semibold tracking-wider uppercase text-[#4B56FF] dark:text-[#7A83FF] truncate">
                Inventory ERP
              </div>
            </div>
          )}
        </button>
        <button
          type="button"
          onClick={() => setSidebarCollapsed((v) => !v)}
          aria-label={collapsed ? 'Expand Sidebar' : 'Collapse Sidebar'}
          className="hidden lg:inline-flex rounded-lg p-1.5 text-slate-500 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#171C28] hover:text-slate-900 dark:hover:text-white transition-colors cursor-pointer shrink-0"
        >
          {collapsed ? <PanelLeftOpen className="h-4 w-4" /> : <PanelLeftClose className="h-4 w-4" />}
        </button>
      </div>

      {/* Navigation Sections */}
      <nav className="flex-1 overflow-y-auto wru-scroll px-3 py-4 space-y-5">
        <div>
          {!collapsed && (
            <div className="px-3 pb-2 text-[11px] font-medium text-slate-400 dark:text-slate-500">
              Menu
            </div>
          )}

          {/* Dashboard + Tree Sub-items */}
          <div className="space-y-1">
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
                collapsed ? 'justify-center px-2 py-2.5' : 'justify-between px-3.5 py-2.5'
              } rounded-xl text-[13px] font-semibold transition-all cursor-pointer ${
                activeNav === 'dashboard'
                  ? 'bg-[#4B56FF] text-white shadow-[0_6px_20px_-6px_rgba(75,86,255,0.7)]'
                  : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-[#161B26] hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <span className="flex items-center gap-3 min-w-0">
                <LayoutDashboard className="h-4 w-4 shrink-0" />
                {!collapsed && <span className="truncate">Dashboard</span>}
              </span>
              {!collapsed && (
                <ChevronDown
                  className={`h-3.5 w-3.5 opacity-80 transition-transform duration-150 ${
                    dashboardExpanded ? 'rotate-0' : '-rotate-90'
                  }`}
                />
              )}
            </button>

            {!collapsed && dashboardExpanded && (
              <div className="relative ml-5 pl-3.5 border-l border-slate-200 dark:border-[#23293A] py-1 space-y-0.5">
                <button
                  onClick={() => {
                    setSelectedDeptId(null);
                    handleNavigate('dashboard');
                  }}
                  className={`w-full text-left px-3 py-1.5 rounded-lg text-xs transition-colors flex items-center justify-between cursor-pointer ${
                    activeNav === 'dashboard' && selectedDeptId === null
                      ? 'bg-[#4B56FF]/15 text-[#4B56FF] dark:text-[#8E96FF] font-semibold'
                      : 'text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200 hover:bg-slate-100/70 dark:hover:bg-[#161B26]'
                  }`}
                >
                  <span className="truncate">All Campus Stock</span>
                </button>
                {state.departments.map((dept) => (
                  <button
                    key={dept.id}
                    onClick={() => {
                      setSelectedDeptId(dept.id);
                      handleNavigate('dashboard');
                    }}
                    className={`w-full text-left px-3 py-1.5 rounded-lg text-xs transition-colors flex items-center justify-between cursor-pointer ${
                      activeNav === 'dashboard' && selectedDeptId === dept.id
                        ? 'bg-[#4B56FF]/15 text-[#4B56FF] dark:text-[#8E96FF] font-semibold'
                        : 'text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200 hover:bg-slate-100/70 dark:hover:bg-[#161B26]'
                    }`}
                  >
                    <span className="truncate">{dept.name}</span>
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Primary Menu Items */}
          <div className="mt-1.5 space-y-1">
            {sidebarListItems.map((item) => {
              const Icon = item.icon;
              const active = activeNav === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => handleNavigate(item.id)}
                  title={collapsed ? item.label : undefined}
                  className={`group w-full flex items-center ${
                    collapsed ? 'justify-center px-2 py-2.5' : 'justify-between px-3.5 py-2.5'
                  } rounded-xl text-[13px] font-medium transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#4B56FF] text-white font-semibold shadow-[0_6px_20px_-6px_rgba(75,86,255,0.7)]'
                      : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-[#161B26] hover:text-slate-900 dark:hover:text-white'
                  }`}
                >
                  <span className="flex items-center gap-3 min-w-0">
                    <Icon
                      className={`h-4 w-4 shrink-0 transition-transform duration-150 group-hover:scale-105 ${
                        active ? 'text-white' : 'text-slate-400 dark:text-slate-400 group-hover:text-slate-700 dark:group-hover:text-slate-200'
                      }`}
                    />
                    {!collapsed && <span className="truncate">{item.label}</span>}
                  </span>
                  {!collapsed && (
                    <ChevronRight
                      className={`h-3.5 w-3.5 shrink-0 ${
                        active ? 'text-white/90' : 'text-slate-400/70 dark:text-slate-600'
                      }`}
                    />
                  )}
                </button>
              );
            })}
          </div>
        </div>

        {/* Other / System Section */}
        <div className="pt-2 border-t border-slate-200/80 dark:border-[#1A1F2B]">
          {!collapsed && (
            <div className="px-3 pb-2 text-[11px] font-medium text-slate-400 dark:text-slate-500">
              Other
            </div>
          )}
          <div className="space-y-1">
            <button
              onClick={() => handleNavigate('settings')}
              title={collapsed ? 'Settings' : undefined}
              className={`w-full flex items-center ${
                collapsed ? 'justify-center px-2 py-2.5' : 'gap-3 px-3.5 py-2.5'
              } rounded-xl text-[13px] font-medium transition-all cursor-pointer ${
                activeNav === 'settings'
                  ? 'bg-[#4B56FF] text-white font-semibold shadow-[0_6px_20px_-6px_rgba(75,86,255,0.7)]'
                  : 'text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-[#161B26] hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <Settings className="h-4 w-4 shrink-0" />
              {!collapsed && <span>Settings</span>}
            </button>
            <button
              onClick={() => setLogoutModalOpen(true)}
              title={collapsed ? 'Logout' : undefined}
              className={`w-full flex items-center ${
                collapsed ? 'justify-center px-2 py-2.5' : 'gap-3 px-3.5 py-2.5'
              } rounded-xl text-[13px] font-medium text-slate-600 dark:text-slate-300 hover:bg-red-50 dark:hover:bg-red-950/30 hover:text-red-600 dark:hover:text-red-400 transition-all cursor-pointer`}
            >
              <LogOut className="h-4 w-4 shrink-0" />
              {!collapsed && <span>Logout</span>}
            </button>
          </div>
        </div>
      </nav>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-[#F3F5F9] dark:bg-[#0B0D12] text-slate-900 dark:text-slate-100">
      {/* Persistent Desktop Sidebar */}
      <aside
        className={`hidden lg:flex flex-col shrink-0 sticky top-0 h-screen bg-white dark:bg-[#0D1017] border-r border-slate-200/80 dark:border-[#1A1F2B] transition-[width] duration-200 ease-out no-print ${
          sidebarCollapsed ? 'w-[76px]' : 'w-64'
        }`}
      >
        {renderSidebarContent(sidebarCollapsed)}
      </aside>

      {/* Mobile Navigation Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden no-print">
          <div
            className="fixed inset-0 bg-slate-950/70 backdrop-blur-xs"
            onClick={() => setMobileMenuOpen(false)}
          />
          <aside className="relative z-10 w-72 max-w-[85vw] flex flex-col bg-white dark:bg-[#0D1017] border-r border-slate-200 dark:border-[#1A1F2B] shadow-2xl">
            <div className="flex items-center justify-between px-4 py-3 border-b border-slate-200 dark:border-[#1A1F2B]">
              <span className="text-xs font-bold text-slate-700 dark:text-slate-200 uppercase tracking-wider">
                Navigation
              </span>
              <button
                onClick={() => setMobileMenuOpen(false)}
                aria-label="Close Menu"
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 dark:hover:bg-[#161B26] cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {renderSidebarContent(false)}
          </aside>
        </div>
      )}

      {/* Right Main Column */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Bar matching UI Kit Header */}
        <header className="sticky top-0 z-30 px-4 sm:px-6 pt-4 pb-2 bg-[#F3F5F9]/90 dark:bg-[#0B0D12]/90 backdrop-blur-md no-print">
          <div className="max-w-[1480px] mx-auto rounded-2xl border border-slate-200/85 dark:border-[#1E2330] bg-white dark:bg-[#10131A] px-4 sm:px-6 py-3 flex items-center justify-between gap-4 shadow-xs">
            {/* Left: Mobile Trigger + Greeting + Date + Breadcrumb */}
            <div className="flex items-center gap-3 min-w-0">
              <button
                onClick={() => setMobileMenuOpen(true)}
                aria-label="Open Navigation Menu"
                className="lg:hidden rounded-xl p-2 bg-slate-100 dark:bg-[#161B26] text-slate-700 dark:text-slate-200 hover:bg-slate-200 dark:hover:bg-[#1E2433] cursor-pointer shrink-0"
              >
                <Menu className="h-4 w-4" />
              </button>
              <div className="min-w-0">
                <div className="flex items-center gap-2 text-[11px] text-slate-500 dark:text-slate-400">
                  <span>Hello, {currentUser.fullName.split(' ')[0]}!</span>
                  <span aria-hidden="true">·</span>
                  <button
                    onClick={() => {
                      setSelectedDeptId(null);
                      handleNavigate('dashboard');
                    }}
                    className="hover:text-[#4B56FF] dark:hover:text-[#7A83FF] cursor-pointer"
                  >
                    Home
                  </button>
                  <span aria-hidden="true">/</span>
                  <span className="font-medium text-[#4B56FF] dark:text-[#8E96FF] truncate">
                    {breadcrumbLabel}
                  </span>
                </div>
                <div className="font-display text-sm sm:text-base font-bold text-slate-900 dark:text-white truncate flex items-center gap-3">
                  <span>{todayFormatted}</span>
                  {activeNav === 'dashboard' && selectedDeptId !== null && (
                    <button
                      onClick={() => setSelectedDeptId(null)}
                      className="text-[11px] font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline cursor-pointer"
                    >
                      Show All Departments
                    </button>
                  )}
                </div>
              </div>
            </div>

            {/* Right: Search + Notification + Theme + Profile */}
            <div className="flex items-center gap-2.5 sm:gap-3 shrink-0">
              <form onSubmit={handleQuickSearchSubmit} className="hidden md:block w-64 lg:w-72 relative">
                <Search className="h-3.5 w-3.5 text-slate-400 dark:text-slate-500 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="text"
                  value={quickSearch}
                  onFocus={() => setGlobalSearchOpen(true)}
                  onChange={(e) => {
                    setQuickSearch(e.target.value);
                    setGlobalSearchOpen(true);
                  }}
                  placeholder="Search item, code, employee, invoice..."
                  className="w-full rounded-full border border-slate-200 dark:border-[#212736] bg-slate-50 dark:bg-[#0B0D12] text-slate-900 dark:text-slate-100 placeholder:text-slate-400 dark:placeholder:text-slate-500 pl-9 pr-8 py-2 text-xs focus:outline-none focus:border-[#4B56FF] transition-colors"
                />
                {quickSearch && (
                  <button
                    type="button"
                    onClick={() => {
                      setQuickSearch('');
                      setGlobalSearchOpen(false);
                    }}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-700 dark:hover:text-white cursor-pointer"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}

                {globalSearchOpen && quickSearch.trim() !== '' && (
                  <div className="absolute left-0 right-0 top-11 z-50 rounded-2xl border border-slate-200 dark:border-[#23293A] bg-white dark:bg-[#10131A] p-2 shadow-2xl text-slate-900 dark:text-slate-100 max-h-80 overflow-y-auto wru-scroll">
                    <div className="flex items-center justify-between px-2.5 py-1.5 text-[10px] font-bold uppercase tracking-wider text-slate-400 border-b border-slate-100 dark:border-[#1E2330]">
                      <span>Results ({globalSearchResults.length})</span>
                      <button
                        type="button"
                        onClick={() => setGlobalSearchOpen(false)}
                        className="text-slate-400 hover:text-slate-700 dark:hover:text-white cursor-pointer"
                      >
                        Close
                      </button>
                    </div>
                    {globalSearchResults.length === 0 ? (
                      <div className="px-3 py-4 text-xs text-slate-500 text-center">
                        No matching inventory, employee, supplier, or invoice found.
                      </div>
                    ) : (
                      <div className="divide-y divide-slate-100 dark:divide-[#1E2330]">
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
                            className="w-full text-left px-3 py-2 hover:bg-slate-50 dark:hover:bg-[#161B26] rounded-xl flex items-center justify-between gap-3 transition-colors cursor-pointer"
                          >
                            <div className="min-w-0">
                              <div className="text-xs font-semibold truncate">{res.title}</div>
                              <div className="text-[11px] text-slate-500 dark:text-slate-400 truncate">{res.subtitle}</div>
                            </div>
                            <span className="shrink-0 rounded-md bg-[#4B56FF]/12 px-2 py-0.5 text-[10px] font-bold text-[#4B56FF] dark:text-[#8E96FF]">
                              {res.type}
                            </span>
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                )}
              </form>

              <button
                onClick={() => setAlertsOpen((v) => !v)}
                title={`Notification Center (${unreadNotificationsCount} unread)`}
                className="relative inline-flex h-9 w-9 items-center justify-center rounded-full border border-slate-200 dark:border-[#212736] bg-slate-50 dark:bg-[#161B26] text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] transition-colors shrink-0 cursor-pointer"
              >
                <Bell className="h-4 w-4" />
                {unreadNotificationsCount > 0 && (
                  <span className="absolute -top-0.5 -right-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-500 px-1 text-[9px] font-bold text-white tabular-nums">
                    {unreadNotificationsCount > 9 ? '9+' : unreadNotificationsCount}
                  </span>
                )}
              </button>

              <button
                onClick={() => setDarkMode((v) => !v)}
                aria-label="Toggle Light/Dark Theme"
                title={darkMode ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
                className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-slate-200 dark:border-[#212736] bg-slate-50 dark:bg-[#161B26] text-slate-700 dark:text-slate-200 hover:border-[#4B56FF] transition-colors shrink-0 cursor-pointer"
              >
                {darkMode ? <Sun className="h-4 w-4 text-amber-400" /> : <Moon className="h-4 w-4 text-[#4B56FF]" />}
              </button>

              <button
                onClick={() => handleNavigate('settings')}
                className="flex items-center gap-2.5 rounded-full border border-slate-200/80 dark:border-[#212736] bg-slate-50 dark:bg-[#161B26] hover:border-[#4B56FF] pl-1 pr-3 py-1 transition-colors cursor-pointer"
              >
                <div className="flex h-7 w-7 items-center justify-center rounded-full bg-[#4B56FF] text-[11px] font-bold text-white shrink-0">
                  {userInitials}
                </div>
                <div className="hidden sm:block text-left leading-tight">
                  <div className="text-xs font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                    {currentUser.fullName}
                  </div>
                  <div className="text-[10px] text-slate-500 dark:text-slate-400 whitespace-nowrap">
                    {currentUser.role}
                  </div>
                </div>
              </button>
            </div>
          </div>
        </header>

        {/* Notification Center Popover */}
        {alertsOpen && (
          <div className="fixed right-4 sm:right-6 top-20 z-40 w-96 max-w-[calc(100vw-2rem)] animate-modal-in rounded-2xl border border-slate-200 dark:border-[#23293A] bg-white dark:bg-[#10131A] p-4 shadow-2xl no-print">
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-[#1E2330] pb-2.5 mb-3">
              <span className="text-xs font-bold text-slate-900 dark:text-white flex items-center gap-1.5">
                <Bell className="h-3.5 w-3.5 text-[#4B56FF]" /> Notification Center ({unreadNotificationsCount} unread)
              </span>
              <div className="flex items-center gap-2">
                {unreadNotificationsCount > 0 && (
                  <button
                    type="button"
                    onClick={store.markAllNotificationsRead}
                    className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#4B56FF] dark:text-[#8E96FF] hover:underline cursor-pointer"
                  >
                    <CheckCheck className="h-3.5 w-3.5" /> Mark all read
                  </button>
                )}
                <button
                  onClick={() => setAlertsOpen(false)}
                  className="rounded-md p-1 text-slate-400 hover:text-slate-600 dark:hover:text-white cursor-pointer"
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
                      className={`w-full text-left border rounded-xl px-3 py-2.5 transition-colors cursor-pointer ${
                        isRead
                          ? 'border-slate-100 dark:border-[#1E2330] opacity-65 hover:opacity-100'
                          : n.severity === 'critical'
                          ? 'border-red-200 dark:border-red-900/50 bg-red-50/70 dark:bg-red-950/25'
                          : 'border-amber-200 dark:border-amber-900/40 bg-amber-50/60 dark:bg-amber-950/20'
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="font-semibold text-slate-900 dark:text-white truncate">{n.title}</span>
                        {!isRead && <span className="h-2 w-2 rounded-full bg-[#4B56FF] shrink-0" />}
                      </div>
                      <div className="text-[11px] text-slate-600 dark:text-slate-400 mt-0.5">{n.message}</div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* API status */}
        {store.apiStatus === 'error' && store.apiError && (
          <div className="px-4 sm:px-6 pt-2 no-print">
            <div className="max-w-[1480px] mx-auto flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-200 dark:border-red-900/60 bg-red-50 dark:bg-red-950/40 px-4 py-3 text-xs font-medium text-red-700 dark:text-red-300">
              <span>{store.apiError}</span>
              <button
                onClick={() => void store.retryApiLoad()}
                className="rounded-lg border border-red-300 dark:border-red-700 px-3 py-1.5 font-semibold hover:bg-red-100 dark:hover:bg-red-900/50 cursor-pointer"
              >
                Retry
              </button>
            </div>
          </div>
        )}

        {/* Main Viewport */}
        <main className="flex-1 px-4 sm:px-6 py-4 max-w-[1480px] w-full mx-auto">
          {store.apiStatus === 'loading' ? (
            <div className="rounded-2xl border border-slate-200/90 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-10 text-center text-sm font-semibold text-slate-600 dark:text-slate-300">
              Loading inventory workspace...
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

        <footer className="px-4 sm:px-6 pb-4 pt-2 max-w-[1480px] w-full mx-auto text-[11px] font-medium text-slate-500 dark:text-slate-500 no-print">
          Copyright © Werabe University 2026. All Rights Reserved.
        </footer>
      </div>

      {/* Toast Notification */}
      {toast && (
        <div
          className={`fixed bottom-5 right-5 z-50 animate-modal-in rounded-xl px-4 py-3 text-xs font-semibold text-white shadow-xl no-print ${
            toast.tone === 'error' ? 'bg-red-600' : 'bg-[#4B56FF]'
          }`}
        >
          {toast.text}
        </div>
      )}

      {/* Quick Edit Item Modal triggered from ItemDetailView */}
      {editingDetailItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs no-print">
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
            className="animate-modal-in w-full max-w-lg rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl space-y-3.5 text-xs"
          >
            <div className="flex items-center justify-between border-b border-slate-200 dark:border-[#1E2330] pb-3">
              <h3 className="text-base font-bold text-slate-900 dark:text-white">
                Edit Asset: {editingDetailItem.itemCode}
              </h3>
              <button
                type="button"
                onClick={() => setEditingDetailItem(null)}
                className="rounded-lg p-1 text-slate-400 hover:text-slate-700 dark:hover:text-white cursor-pointer"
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
              <div className="rounded-xl border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/50 px-3 py-2 text-red-700 dark:text-red-300">
                {detailEditError}
              </div>
            )}
            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setEditingDetailItem(null)}
                className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="wru-btn-primary rounded-xl px-4 py-2 font-semibold cursor-pointer"
              >
                Save Changes
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Logout Confirmation Modal */}
      {logoutModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs no-print">
          <div className="animate-modal-in w-full max-w-sm rounded-2xl border border-slate-200 dark:border-[#1E2330] bg-white dark:bg-[#10131A] p-6 shadow-2xl">
            <h3 className="text-base font-bold text-slate-900 dark:text-white">Sign Out</h3>
            <p className="mt-2 text-xs leading-relaxed text-slate-600 dark:text-slate-400">
              Sign out of Werabe University Inventory Management System?
            </p>
            <div className="mt-5 flex justify-end gap-2.5 text-xs">
              <button
                onClick={() => setLogoutModalOpen(false)}
                className="rounded-xl border border-slate-200 dark:border-[#23293A] px-4 py-2 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#161B26] cursor-pointer"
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
