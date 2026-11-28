import React, { useState } from 'react';
import {
  Building2,
  CheckCircle2,
  Edit3,
  Eye,
  FolderTree,
  Landmark,
  Search,
  Trash2,
  Truck,
  UserCheck,
  X,
  XCircle,
} from 'lucide-react';
import {
  Category,
  Department,
  Employee,
  InventoryItem,
  PurchaseRecord,
  Supplier,
  SupplierInvoice,
  SupplierPayment,
} from '../types/inventory';
import {
  getCategorySymbol,
  getDepartmentSymbol,
  getEmployeeTypeSymbol,
  SymbolTile,
} from './AssetSymbols';

/* ============================================================================
 * 1. CATEGORIES VIEW
 * ============================================================================ */
export const CategoriesView: React.FC<{
  categories: Category[];
  items: InventoryItem[];
  onSave: (cat: Omit<Category, 'id'> & { id?: number }) => string | null;
  onDelete: (id: number) => void;
}> = ({ categories, items, onSave, onDelete }) => {
  const [search, setSearch] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [err, setErr] = useState('');

  const filtered = categories.filter((c) =>
    c.name.toLowerCase().includes(search.trim().toLowerCase())
  );

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!name.trim()) {
      setErr('Please enter a category name.');
      return;
    }
    const res = onSave({ id: editingId ?? undefined, name: name.trim(), description: description.trim() });
    if (res) { setErr(res); return; }
    setEditingId(null); setName(''); setDescription('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <FolderTree className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Item Categories</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">{categories.length} registered classifications</p>
            </div>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search categories..." className="wru-input pl-9" />
          </div>
        </div>

        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Category</th>
                <th className="py-3 px-3 font-semibold">Description</th>
                <th className="py-3 px-3 font-semibold text-right">Items</th>
                <th className="py-3 px-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {filtered.length === 0 ? (
                <tr><td colSpan={4} className="py-10 text-center text-slate-500">No categories match your search.</td></tr>
              ) : (
                filtered.map((c) => {
                  const count = items.filter((i) => i.categoryId === c.id).length;
                  return (
                    <tr key={c.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                      <td className="py-3 px-3 font-semibold text-slate-900 dark:text-white whitespace-nowrap">
                        <div className="flex items-center gap-2.5">
                          <SymbolTile spec={getCategorySymbol(c.name)} size="sm" />
                          <span>{c.name}</span>
                        </div>
                      </td>
                      <td className="py-3 px-3 text-slate-600 dark:text-slate-300">{c.description}</td>
                      <td className="py-3 px-3 text-right font-mono tabular-nums font-semibold text-slate-800 dark:text-slate-200">{count}</td>
                      <td className="py-3 px-3 text-right whitespace-nowrap">
                        <button
                          onClick={() => { setEditingId(c.id); setName(c.name); setDescription(c.description); setErr(''); }}
                          title="Edit Category"
                          className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-sky-600 mr-1 cursor-pointer"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                        </button>
                        <button
                          onClick={() => onDelete(c.id)}
                          title="Delete Category"
                          className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/50 cursor-pointer"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">{editingId ? 'Edit Category' : 'Add Category'}</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Organize campus assets and consumables</p>
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Category Name *</label>
          <input value={name} onChange={(e) => setName(e.target.value)} placeholder="e.g. Laboratory Equipment" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1.5 text-slate-700 dark:text-slate-300">Description</label>
          <textarea rows={3} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Describe included item types..." className="wru-input" />
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <div className="flex gap-2 pt-1">
          <button type="submit" className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm transition-all cursor-pointer">
            Save Category
          </button>
          {editingId && (
            <button type="button" onClick={() => { setEditingId(null); setName(''); setDescription(''); setErr(''); }} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-slate-800 cursor-pointer">
              Clear
            </button>
          )}
        </div>
      </form>
    </div>
  );
};

/* ============================================================================
 * 2. DEPARTMENTS VIEW
 * ============================================================================ */
export const DepartmentsView: React.FC<{
  departments: Department[];
  onSave: (dept: Omit<Department, 'id'> & { id?: number }) => string | null;
  onDelete: (id: number) => void;
}> = ({ departments, onSave, onDelete }) => {
  const [search, setSearch] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [faculty, setFaculty] = useState('');
  const [head, setHead] = useState('');
  const [contact, setContact] = useState('');
  const [location, setLocation] = useState('');
  const [err, setErr] = useState('');

  const filtered = departments.filter((d) => {
    const q = search.trim().toLowerCase();
    return !q || d.name.toLowerCase().includes(q) || d.code.toLowerCase().includes(q) || d.faculty.toLowerCase().includes(q);
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!name.trim() || !code.trim() || !faculty.trim() || !head.trim()) {
      setErr('Please complete all required fields.');
      return;
    }
    const res = onSave({ id: editingId ?? undefined, name: name.trim(), code: code.trim().toUpperCase(), faculty: faculty.trim(), head: head.trim(), contact: contact.trim(), location: location.trim() });
    if (res) { setErr(res); return; }
    setEditingId(null); setName(''); setCode(''); setFaculty(''); setHead(''); setContact(''); setLocation('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <Building2 className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">University Departments</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">{departments.length} academic &amp; administrative units</p>
            </div>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search code or name..." className="wru-input pl-9" />
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Code</th>
                <th className="py-3 px-3 font-semibold">Department &amp; Faculty</th>
                <th className="py-3 px-3 font-semibold">Head</th>
                <th className="py-3 px-3 font-semibold">Location</th>
                <th className="py-3 px-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {filtered.map((d) => (
                <tr key={d.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3 font-mono font-semibold text-sky-700 dark:text-cyan-400 whitespace-nowrap">
                    <div className="flex items-center gap-2.5">
                      <SymbolTile spec={getDepartmentSymbol(d.code)} size="sm" />
                      <span>{d.code}</span>
                    </div>
                  </td>
                  <td className="py-3 px-3">
                    <div className="font-semibold text-slate-900 dark:text-white">{d.name}</div>
                    <div className="text-[11px] text-slate-500 dark:text-slate-400">{d.faculty}</div>
                  </td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300">
                    <div>{d.head}</div>
                    {d.contact && <div className="text-[11px] font-mono text-slate-400">{d.contact}</div>}
                  </td>
                  <td className="py-3 px-3 text-slate-600 dark:text-slate-400">{d.location}</td>
                  <td className="py-3 px-3 text-right whitespace-nowrap">
                    <button
                      onClick={() => { setEditingId(d.id); setName(d.name); setCode(d.code); setFaculty(d.faculty); setHead(d.head); setContact(d.contact); setLocation(d.location); setErr(''); }}
                      title="Edit Department"
                      className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-sky-600 mr-1 cursor-pointer"
                    >
                      <Edit3 className="h-3.5 w-3.5" />
                    </button>
                    <button
                      onClick={() => onDelete(d.id)}
                      title="Delete Department"
                      className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/50 cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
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
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">{editingId ? 'Edit Department' : 'Add Department'}</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Assign college affiliation and head officer</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department Name *</label>
          <input value={name} onChange={(e) => setName(e.target.value)} placeholder="e.g. Computer Science" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department Code *</label>
          <input value={code} onChange={(e) => setCode(e.target.value)} placeholder="e.g. CS-01" className="wru-input font-mono" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Faculty / College *</label>
          <input value={faculty} onChange={(e) => setFaculty(e.target.value)} placeholder="College or Directorate" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Head of Department *</label>
          <input value={head} onChange={(e) => setHead(e.target.value)} placeholder="Department Head full name" className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Contact</label>
            <input value={contact} onChange={(e) => setContact(e.target.value)} placeholder="+251-46-..." className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Location</label>
            <input value={location} onChange={(e) => setLocation(e.target.value)} placeholder="Building / Floor" className="wru-input" />
          </div>
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <div className="flex gap-2 pt-1">
          <button type="submit" className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
            Save Department
          </button>
          {editingId && (
            <button type="button" onClick={() => { setEditingId(null); setName(''); setCode(''); setFaculty(''); setHead(''); setContact(''); setLocation(''); setErr(''); }} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">
              Clear
            </button>
          )}
        </div>
      </form>
    </div>
  );
};

/* ============================================================================
 * 3. EMPLOYEES VIEW
 * ============================================================================ */
export const EmployeesView: React.FC<{
  employees: Employee[];
  departments: Department[];
  onSave: (emp: Omit<Employee, 'id'> & { id?: number }) => string | null;
  onDelete: (id: number) => void;
}> = ({ employees, departments, onSave, onDelete }) => {
  const [search, setSearch] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [fullName, setFullName] = useState('');
  const [gender, setGender] = useState<Employee['gender']>('Male');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [position, setPosition] = useState('');
  const [departmentId, setDepartmentId] = useState<number>(departments[0]?.id ?? 1);
  const [employeeType, setEmployeeType] = useState<Employee['employeeType']>('Academic');
  const [status, setStatus] = useState<Employee['status']>('Active');
  const [err, setErr] = useState('');

  const deptName = (id: number) => departments.find((d) => d.id === id)?.name ?? '—';
  const filtered = employees.filter((e) => {
    const q = search.trim().toLowerCase();
    return !q || e.fullName.toLowerCase().includes(q) || e.email.toLowerCase().includes(q) || e.position.toLowerCase().includes(q);
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!fullName.trim() || !phone.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setErr('Please complete required fields with a valid email address.');
      return;
    }
    const res = onSave({ id: editingId ?? undefined, fullName: fullName.trim(), gender, phone: phone.trim(), email: email.trim(), position: position.trim(), departmentId, employeeType, status });
    if (res) { setErr(res); return; }
    setEditingId(null); setFullName(''); setPhone(''); setEmail(''); setPosition('');
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <UserCheck className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">University Employees</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">{employees.length} asset custodians &amp; staff</p>
            </div>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search employees..." className="wru-input pl-9" />
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Employee</th>
                <th className="py-3 px-3 font-semibold">Position</th>
                <th className="py-3 px-3 font-semibold">Department</th>
                <th className="py-3 px-3 font-semibold">Type · Status</th>
                <th className="py-3 px-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {filtered.map((emp) => (
                <tr key={emp.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                  <td className="py-3 px-3">
                    <div className="flex items-center gap-2.5">
                      <SymbolTile spec={getEmployeeTypeSymbol(emp.employeeType)} size="sm" />
                      <div>
                        <div className="font-semibold text-slate-900 dark:text-white">{emp.fullName}</div>
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">{emp.email} · {emp.phone}</div>
                      </div>
                    </div>
                  </td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300">{emp.position}</td>
                  <td className="py-3 px-3 text-slate-700 dark:text-slate-300 whitespace-nowrap">{deptName(emp.departmentId)}</td>
                  <td className="py-3 px-3 whitespace-nowrap">
                    <span className="text-slate-600 dark:text-slate-400">{emp.employeeType} · </span>
                    <span className={emp.status === 'Active' ? 'text-emerald-600 dark:text-emerald-400 font-semibold' : 'text-amber-600 dark:text-amber-400 font-semibold'}>
                      {emp.status}
                    </span>
                  </td>
                  <td className="py-3 px-3 text-right whitespace-nowrap">
                    <button
                      onClick={() => { setEditingId(emp.id); setFullName(emp.fullName); setGender(emp.gender); setPhone(emp.phone); setEmail(emp.email); setPosition(emp.position); setDepartmentId(emp.departmentId); setEmployeeType(emp.employeeType); setStatus(emp.status); setErr(''); }}
                      title="Edit Employee"
                      className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-sky-600 mr-1 cursor-pointer"
                    >
                      <Edit3 className="h-3.5 w-3.5" />
                    </button>
                    <button
                      onClick={() => onDelete(emp.id)}
                      title="Remove Employee"
                      className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/50 cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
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
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">{editingId ? 'Edit Employee' : 'Register Employee'}</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Manage faculty &amp; technical personnel directory</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Full Name *</label>
          <input value={fullName} onChange={(e) => setFullName(e.target.value)} placeholder="Dr. / Eng. Full Name" className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Gender</label>
            <select value={gender} onChange={(e) => setGender(e.target.value as Employee['gender'])} className="wru-input">
              <option value="Male">Male</option><option value="Female">Female</option><option value="Other">Other</option>
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Employee Type</label>
            <select value={employeeType} onChange={(e) => setEmployeeType(e.target.value as Employee['employeeType'])} className="wru-input">
              <option value="Academic">Academic</option><option value="Administrative">Administrative</option><option value="Technical">Technical</option><option value="Support">Support</option>
            </select>
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Phone *</label>
          <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+251-9..." className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">University Email *</label>
          <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="name@wru.edu.et" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Position *</label>
          <input value={position} onChange={(e) => setPosition(e.target.value)} placeholder="Role / Academic Rank" className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Department</label>
            <select value={departmentId} onChange={(e) => setDepartmentId(Number(e.target.value))} className="wru-input">
              {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
            </select>
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Status</label>
            <select value={status} onChange={(e) => setStatus(e.target.value as Employee['status'])} className="wru-input">
              <option value="Active">Active</option><option value="On Leave">On Leave</option><option value="Inactive">Inactive</option>
            </select>
          </div>
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <div className="flex gap-2 pt-1">
          <button type="submit" className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
            Save Employee
          </button>
          {editingId && (
            <button type="button" onClick={() => { setEditingId(null); setFullName(''); setPhone(''); setEmail(''); setPosition(''); setErr(''); }} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">
              Clear
            </button>
          )}
        </div>
      </form>
    </div>
  );
};

/* ============================================================================
 * 4. SUPPLIERS VIEW (Bank Info + Full Supplier Procurement & Payment History)
 * ============================================================================ */
export const SuppliersView: React.FC<{
  suppliers: Supplier[];
  purchases?: PurchaseRecord[];
  invoices?: SupplierInvoice[];
  payments?: SupplierPayment[];
  onSave: (sup: Omit<Supplier, 'id'> & { id?: number }) => string | null;
  onDelete: (id: number) => void;
}> = ({ suppliers, purchases = [], invoices = [], payments = [], onSave, onDelete }) => {
  const [search, setSearch] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [historySupplier, setHistorySupplier] = useState<Supplier | null>(null);
  const [companyName, setCompanyName] = useState('');
  const [contactPerson, setContactPerson] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [tin, setTin] = useState('');
  const [bankName, setBankName] = useState('');
  const [bankAccount, setBankAccount] = useState('');
  const [status, setStatus] = useState<Supplier['status']>('Active');
  const [err, setErr] = useState('');

  const filtered = suppliers.filter((s) => {
    const q = search.trim().toLowerCase();
    return !q || s.companyName.toLowerCase().includes(q) || s.tin.includes(q);
  });

  const statsForSupplier = (supplierId: number) => {
    const supPurchases = purchases.filter((p) => p.supplierId === supplierId && p.workflowStatus !== 'Cancelled');
    const supInvoices = invoices.filter((i) => i.supplierId === supplierId && i.paymentStatus !== 'CANCELLED');
    const supPayments = payments.filter((p) => p.supplierId === supplierId);
    const totalPurchases = supPurchases.length;
    const totalAmount = supInvoices.length > 0
      ? supInvoices.reduce((s, i) => s + i.totalAmount, 0)
      : supPurchases.reduce((s, p) => s + p.totalAmount, 0);
    const paidAmount = supInvoices.length > 0
      ? supInvoices.reduce((s, i) => s + i.paidAmount, 0)
      : supPayments.reduce((s, p) => s + p.amount, 0);
    const remainingAmount = Math.max(0, totalAmount - paidAmount);
    return { totalPurchases, totalAmount, paidAmount, remainingAmount, invoiceCount: supInvoices.length, supPurchases, supInvoices };
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErr('');
    if (!companyName.trim() || !contactPerson.trim() || !tin.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setErr('Please provide company name, contact person, TIN, and valid email.');
      return;
    }
    const res = onSave({
      id: editingId ?? undefined,
      companyName: companyName.trim(),
      contactPerson: contactPerson.trim(),
      phone: phone.trim(),
      email: email.trim(),
      address: address.trim(),
      tin: tin.trim(),
      bankName: bankName.trim(),
      bankAccount: bankAccount.trim(),
      status,
    });
    if (res) { setErr(res); return; }
    setEditingId(null); setCompanyName(''); setContactPerson(''); setPhone(''); setEmail(''); setAddress(''); setTin(''); setBankName(''); setBankAccount('');
  };

  const activeHistoryStats = historySupplier ? statsForSupplier(historySupplier.id) : null;

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-5 animate-page-in">
      <div className="lg:col-span-2 surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-700 dark:bg-sky-950/60 dark:text-cyan-300">
              <Truck className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900 dark:text-white">Approved University Suppliers</h2>
              <p className="text-xs text-slate-500 dark:text-slate-400">{suppliers.length} TIN-verified procurement vendors with banking &amp; balance history</p>
            </div>
          </div>
          <div className="relative w-full sm:w-64">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Search company or TIN..." className="wru-input pl-9" />
          </div>
        </div>
        <div className="overflow-x-auto wru-scroll">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-200 dark:border-slate-800 bg-slate-50/90 dark:bg-slate-950/70 text-slate-500 dark:text-slate-400">
              <tr>
                <th className="py-3 px-3 font-semibold">Company &amp; Bank</th>
                <th className="py-3 px-3 font-semibold">Contact &amp; TIN</th>
                <th className="py-3 px-3 font-semibold text-right">Purchased / Balance</th>
                <th className="py-3 px-3 font-semibold">Status</th>
                <th className="py-3 px-3 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/80">
              {filtered.map((s) => {
                const st = statsForSupplier(s.id);
                return (
                  <tr key={s.id} className="hover:bg-sky-50/50 dark:hover:bg-slate-800/45 transition-colors">
                    <td className="py-3 px-3">
                      <div className="flex items-center gap-2.5">
                        <SymbolTile
                          spec={{
                            icon: Truck,
                            toneClass:
                              s.status === 'Active'
                                ? 'bg-gradient-to-br from-emerald-50 to-teal-100 text-teal-700 border-teal-200/80 dark:from-emerald-950/70 dark:to-teal-900/40 dark:text-teal-300 dark:border-teal-800/60'
                                : 'bg-gradient-to-br from-red-50 to-rose-100 text-red-700 border-red-200/80 dark:from-red-950/70 dark:to-rose-900/40 dark:text-red-400 dark:border-red-800/60',
                          }}
                          size="sm"
                        />
                        <div>
                          <div className="font-semibold text-slate-900 dark:text-white">{s.companyName}</div>
                          <div className="text-[11px] text-slate-500 dark:text-slate-400">
                            {s.bankName ? `${s.bankName} (${s.bankAccount || 'N/A'})` : s.address}
                          </div>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-3 text-slate-700 dark:text-slate-300">
                      <div>{s.contactPerson} · <span className="font-mono text-[11px]">TIN {s.tin}</span></div>
                      <div className="text-[11px] text-slate-500 dark:text-slate-400">{s.phone} · {s.email}</div>
                    </td>
                    <td className="py-3 px-3 text-right font-mono whitespace-nowrap">
                      <div className="font-semibold text-slate-900 dark:text-white">
                        ETB {st.totalAmount.toLocaleString()}
                      </div>
                      <div className={`text-[11px] ${st.remainingAmount > 0 ? 'text-red-600 dark:text-red-400 font-semibold' : 'text-emerald-600'}`}>
                        Due: ETB {st.remainingAmount.toLocaleString()}
                      </div>
                    </td>
                    <td className="py-3 px-3 whitespace-nowrap">
                      <span className={`inline-flex items-center gap-1 font-semibold ${s.status === 'Active' ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-600 dark:text-red-400'}`}>
                        {s.status === 'Active' ? <CheckCircle2 className="h-3.5 w-3.5" /> : <XCircle className="h-3.5 w-3.5" />}
                        {s.status}
                      </span>
                    </td>
                    <td className="py-3 px-3 text-right whitespace-nowrap">
                      <button
                        type="button"
                        onClick={() => setHistorySupplier(s)}
                        title="Supplier Purchase & Payment History"
                        className="inline-flex items-center justify-center rounded-lg p-1.5 text-sky-700 dark:text-cyan-400 hover:bg-sky-50 dark:hover:bg-slate-800 mr-1 cursor-pointer"
                      >
                        <Eye className="h-3.5 w-3.5" />
                      </button>
                      <button
                        onClick={() => {
                          setEditingId(s.id); setCompanyName(s.companyName); setContactPerson(s.contactPerson);
                          setPhone(s.phone); setEmail(s.email); setAddress(s.address); setTin(s.tin);
                          setBankName(s.bankName || ''); setBankAccount(s.bankAccount || ''); setStatus(s.status); setErr('');
                        }}
                        title="Edit Supplier"
                        className="inline-flex items-center justify-center rounded-lg p-1.5 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800 hover:text-sky-600 mr-1 cursor-pointer"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                      </button>
                      <button
                        onClick={() => onDelete(s.id)}
                        title="Delete Supplier"
                        className="inline-flex items-center justify-center rounded-lg p-1.5 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-950/50 cursor-pointer"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="surface-3d rounded-2xl border border-slate-200/90 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 sm:p-6 space-y-3.5 h-fit text-xs">
        <div className="border-b border-slate-100 dark:border-slate-800 pb-3">
          <h3 className="text-sm font-bold text-slate-900 dark:text-white">{editingId ? 'Edit Supplier' : 'Register Supplier'}</h3>
          <p className="text-[11px] text-slate-500 dark:text-slate-400">Maintain TIN &amp; bank-verified university vendors</p>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Company Name *</label>
          <input value={companyName} onChange={(e) => setCompanyName(e.target.value)} placeholder="Legal company name" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Contact Person *</label>
          <input value={contactPerson} onChange={(e) => setContactPerson(e.target.value)} placeholder="Representative name" className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Phone *</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+251-..." className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">TIN *</label>
            <input value={tin} onChange={(e) => setTin(e.target.value)} placeholder="00XXXXXXXX" className="wru-input font-mono" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Email *</label>
          <input value={email} onChange={(e) => setEmail(e.target.value)} placeholder="sales@company.et" className="wru-input" />
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Business Address</label>
          <input value={address} onChange={(e) => setAddress(e.target.value)} placeholder="City, Sub-City" className="wru-input" />
        </div>
        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Bank Name</label>
            <input value={bankName} onChange={(e) => setBankName(e.target.value)} placeholder="e.g. CBE / Awash" className="wru-input" />
          </div>
          <div>
            <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Bank Account</label>
            <input value={bankAccount} onChange={(e) => setBankAccount(e.target.value)} placeholder="Account No." className="wru-input font-mono" />
          </div>
        </div>
        <div>
          <label className="block font-semibold mb-1 text-slate-700 dark:text-slate-300">Vendor Status</label>
          <select value={status} onChange={(e) => setStatus(e.target.value as Supplier['status'])} className="wru-input">
            <option value="Active">Active</option><option value="Inactive">Inactive</option><option value="Blacklisted">Blacklisted</option>
          </select>
        </div>
        {err && <div className="rounded-xl border border-red-200 dark:border-red-800 bg-red-50 dark:bg-red-950/50 px-3 py-2 font-medium text-red-700 dark:text-red-300">{err}</div>}
        <div className="flex gap-2 pt-1">
          <button type="submit" className="flex-1 rounded-xl bg-gradient-to-r from-[#0b2c66] to-sky-700 hover:from-[#0f3982] hover:to-sky-600 py-2.5 font-semibold text-white shadow-sm cursor-pointer">
            Save Supplier
          </button>
          {editingId && (
            <button type="button" onClick={() => { setEditingId(null); setCompanyName(''); setContactPerson(''); setPhone(''); setEmail(''); setAddress(''); setTin(''); setBankName(''); setBankAccount(''); setErr(''); }} className="rounded-xl border border-slate-200 dark:border-slate-700 px-3.5 py-2.5 font-semibold text-slate-700 dark:text-slate-300 cursor-pointer">
              Clear
            </button>
          )}
        </div>
      </form>

      {/* Supplier History Modal */}
      {historySupplier && activeHistoryStats && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-xs">
          <div className="w-full max-w-2xl rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 p-6 shadow-2xl space-y-4 text-xs">
            <div className="flex items-start justify-between border-b border-slate-200 dark:border-slate-800 pb-3">
              <div>
                <h3 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
                  <Landmark className="h-4 w-4 text-[#9e6612]" />
                  {historySupplier.companyName} — Financial &amp; Procurement History
                </h3>
                <p className="text-slate-500 mt-0.5">
                  TIN {historySupplier.tin} · {historySupplier.bankName || 'Bank not set'} ({historySupplier.bankAccount || '—'})
                </p>
              </div>
              <button onClick={() => setHistorySupplier(null)} className="rounded-lg p-1 text-slate-400 hover:text-slate-700 cursor-pointer">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-3">
                <div className="text-slate-500">Purchases</div>
                <div className="mt-1 font-mono text-base font-bold text-slate-900 dark:text-white">{activeHistoryStats.totalPurchases}</div>
              </div>
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-3">
                <div className="text-slate-500">Invoices</div>
                <div className="mt-1 font-mono text-base font-bold text-slate-900 dark:text-white">{activeHistoryStats.invoiceCount}</div>
              </div>
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-3">
                <div className="text-slate-500">Total Amount</div>
                <div className="mt-1 font-mono font-bold text-slate-900 dark:text-white">ETB {activeHistoryStats.totalAmount.toLocaleString()}</div>
              </div>
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-3">
                <div className="text-slate-500">Paid Amount</div>
                <div className="mt-1 font-mono font-bold text-emerald-700 dark:text-emerald-400">ETB {activeHistoryStats.paidAmount.toLocaleString()}</div>
              </div>
              <div className="rounded-xl border border-slate-200 dark:border-slate-800 p-3">
                <div className="text-slate-500">Remaining</div>
                <div className="mt-1 font-mono font-bold text-red-600 dark:text-red-400">ETB {activeHistoryStats.remainingAmount.toLocaleString()}</div>
              </div>
            </div>

            <div className="max-h-60 overflow-y-auto border border-slate-200 dark:border-slate-800 rounded-xl">
              <table className="w-full text-left">
                <thead className="bg-slate-50 dark:bg-slate-950 text-slate-500">
                  <tr>
                    <th className="py-2 px-3">Invoice #</th>
                    <th className="py-2 px-3">Date</th>
                    <th className="py-2 px-3 text-right">Total (ETB)</th>
                    <th className="py-2 px-3 text-right">Paid</th>
                    <th className="py-2 px-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {activeHistoryStats.supInvoices.length === 0 ? (
                    <tr><td colSpan={5} className="py-6 text-center text-slate-500">No supplier invoices recorded yet.</td></tr>
                  ) : (
                    activeHistoryStats.supInvoices.map((inv) => (
                      <tr key={inv.id}>
                        <td className="py-2 px-3 font-mono font-semibold">{inv.invoiceNumber}</td>
                        <td className="py-2 px-3 font-mono text-slate-500">{inv.invoiceDate}</td>
                        <td className="py-2 px-3 text-right font-mono">{inv.totalAmount.toLocaleString()}</td>
                        <td className="py-2 px-3 text-right font-mono text-emerald-700">{inv.paidAmount.toLocaleString()}</td>
                        <td className="py-2 px-3 font-semibold">{inv.paymentStatus}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
