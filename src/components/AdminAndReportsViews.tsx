import React, { useState } from 'react';
import {
  CheckCircle2,
  FileCode2,
  Moon,
  RotateCcw,
  Shield,
  Sun,
  Users,
  XCircle,
} from 'lucide-react';
import {
  AppUser,
  AuditLogEntry,
  Department,
  UserRole,
} from '../types/inventory';
import type { PermissionResponse, RoleResponse } from '../types/api';
import { JAVA_PROJECT_MANIFEST } from '../data/seedData';
import { getUserRoleSymbol, SymbolTile } from './AssetSymbols';

/* ============================================================================
 * 2. USERS & RBAC VIEW
 * ============================================================================ */
export const UsersView: React.FC<{
  users: AppUser[];
  departments: Department[];
  roles?: RoleResponse[];
  permissions?: PermissionResponse[];
  onSaveUser: (
    u: Omit<AppUser, 'id'> & { id?: number },
    password?: string
  ) => string | null | Promise<string | null>;
  onChangePassword?: (id: number, newPassword: string) => string | null | Promise<string | null>;
}> = ({ users, departments, roles = [], permissions = [], onSaveUser, onChangePassword }) => {
  const [editingId, setEditingId] = useState<number | null>(null);
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [departmentId, setDepartmentId] = useState<string>(departments[0] ? String(departments[0].id) : '');
  const [role, setRole] = useState<UserRole>('STAFF');
  const [status, setStatus] = useState<AppUser['status']>('Active');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  const deptName = (id: number | null) => departments.find((d) => d.id === id)?.name ?? 'All / Central';
  const roleOptions: UserRole[] = roles.length
    ? roles.map((r) => r.roleName as UserRole)
    : ['ADMIN', 'INVENTORY_MANAGER', 'DEPARTMENT_MANAGER', 'STAFF'];

  const resetForm = () => {
    setEditingId(null);
    setUsername('');
    setFullName('');
    setEmail('');
    setPhone('');
    setPassword('');
    setErr('');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!username.trim() || !fullName.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setErr('Please enter username, full name, and a valid email address.');
      return;
    }
    if (!editingId && password.length < 8) {
      setErr('A password of at least 8 characters is required for a new user.');
      return;
    }
    setBusy(true);
    try {
      const payload: Omit<AppUser, 'id'> & { id?: number } = {
        id: editingId ?? undefined,
        username: username.trim(),
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim(),
        departmentId: departmentId ? Number(departmentId) : null,
        role,
        status,
      };
      if (!editingId) {
        const res = await onSaveUser(payload, password);
        if (res) { setErr(res); return; }
      } else {
        const res = await onSaveUser(payload);
        if (res) { setErr(res); return; }
        if (password) {
          const passwordResult = await onChangePassword?.(editingId, password);
          if (passwordResult) { setErr(passwordResult); return; }
        }
      }
      resetForm();
    } finally {
      setBusy(false);
    }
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
                    <button onClick={() => { setEditingId(u.id); setUsername(u.username); setFullName(u.fullName); setEmail(u.email); setPhone(u.phone); setPassword(''); setDepartmentId(u.departmentId ? String(u.departmentId) : ''); setRole(u.role); setStatus(u.status); setErr(''); }} className="font-semibold text-sky-700 dark:text-cyan-400 hover:underline cursor-pointer">
                      Select
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {users.length === 0 && (
            <div className="py-10 text-center text-sm text-slate-500 dark:text-slate-400">No data available.</div>
          )}
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 border-t border-slate-100 dark:border-slate-800 pt-3 text-[11px]">
          <div>
            <div className="mb-1.5 font-semibold text-slate-700 dark:text-slate-300">Roles from API</div>
            <div className="flex flex-wrap gap-1.5">
              {roles.length ? roles.map((r) => (
                <span key={r.roleId} className="rounded-lg bg-slate-100 dark:bg-slate-800 px-2 py-1 font-mono text-slate-600 dark:text-slate-300">{r.roleName}</span>
              )) : <span className="text-slate-500">No data available.</span>}
            </div>
          </div>
          <div>
            <div className="mb-1.5 font-semibold text-slate-700 dark:text-slate-300">Permissions from API</div>
            <div className="flex flex-wrap gap-1.5">
              {permissions.length ? permissions.map((p) => (
                <span key={p.permissionId} className="rounded-lg bg-sky-50 dark:bg-sky-950/50 px-2 py-1 font-mono text-sky-700 dark:text-cyan-300">{p.permissionCode}</span>
              )) : <span className="text-slate-500">No data available.</span>}
            </div>
          </div>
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
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">{editingId ? 'Password / New Password (optional)' : 'Password *'}</label>
          <input
            type="password"
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder={editingId ? 'Leave blank to keep current password' : 'At least 8 characters'}
            className="wru-input font-mono"
          />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">System Role *</label>
          <select value={role} onChange={(e) => setRole(e.target.value as UserRole)} className="wru-input font-mono">
            {roleOptions.map((option) => <option key={option} value={option}>{option}</option>)}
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
          <button type="submit" disabled={busy} className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm disabled:opacity-60 cursor-pointer">{busy ? 'Saving...' : 'Save User'}</button>
          {editingId && <button type="button" onClick={resetForm} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">Clear</button>}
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
