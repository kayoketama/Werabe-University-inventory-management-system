import React, { useEffect, useState } from 'react';
import { Eye, EyeOff, KeyRound, Lock, ShieldCheck, User, UserCheck } from 'lucide-react';
import { AppUser } from '../types/inventory';

interface LoginViewProps {
  users: AppUser[];
  onLoginSuccess: (user: AppUser) => void;
}

const CREST_SRC = '/assets/aistudio/image_77625145.png';

export const LoginView: React.FC<LoginViewProps> = ({ users, onLoginSuccess }) => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState('');
  const [showForgotInfo, setShowForgotInfo] = useState(false);
  const [crestFailed, setCrestFailed] = useState(false);

  useEffect(() => {
    const saved = localStorage.getItem('wru_remembered_user');
    if (saved) {
      setUsername(saved);
      setRememberMe(true);
    }
  }, []);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!username.trim() || !password.trim()) {
      setError('Please complete all required fields.');
      return;
    }
    const matched = users.find(
      (u) => u.username.toLowerCase() === username.trim().toLowerCase()
    );
    if (!matched) {
      setError('Invalid username or password.');
      return;
    }
    if (matched.status !== 'Active') {
      setError(`This account is currently ${matched.status}.`);
      return;
    }
    if (rememberMe) {
      localStorage.setItem('wru_remembered_user', matched.username);
    } else {
      localStorage.removeItem('wru_remembered_user');
    }
    onLoginSuccess(matched);
  };

  return (
    <div
      className="min-h-screen w-full flex items-center justify-center p-4 sm:p-6 lg:p-10"
      style={{
        background:
          'radial-gradient(circle at 18% 18%, rgba(6, 182, 212, 0.24), transparent 44%), radial-gradient(circle at 84% 82%, rgba(2, 132, 199, 0.28), transparent 46%), linear-gradient(135deg, #051126 0%, #0a2045 50%, #0d365c 100%)',
      }}
    >
      <div className="w-full max-w-5xl grid grid-cols-1 lg:grid-cols-2 gap-6 lg:gap-8 items-stretch animate-page-in">
        {/* Left Institutional Context Panel */}
        <div
          className="hidden lg:flex flex-col justify-between rounded-2xl border border-white/15 bg-white/[0.06] p-10 text-white backdrop-blur-xl"
          style={{
            boxShadow: '0 24px 60px -20px rgba(0, 0, 0, 0.55), inset 0 1px 0 rgba(255, 255, 255, 0.14)',
          }}
        >
          <div className="space-y-7">
            <div className="flex items-center gap-5">
              {!crestFailed ? (
                <img
                  src={CREST_SRC}
                  alt="Werabe University Logo"
                  referrerPolicy="no-referrer"
                  onError={() => setCrestFailed(true)}
                  className="h-28 w-28 rounded-2xl object-contain bg-white p-2 shadow-xl shrink-0"
                />
              ) : (
                <div className="h-28 w-28 rounded-2xl bg-cyan-500/20 border border-cyan-400/40 flex items-center justify-center shrink-0">
                  <ShieldCheck className="h-12 w-12 text-cyan-300" />
                </div>
              )}
              <div>
                <h1 className="text-2xl font-bold tracking-tight text-white">WERABE UNIVERSITY</h1>
                <p className="text-sm font-medium text-cyan-300">Inventory Management System</p>
              </div>
            </div>

            <div className="space-y-3.5 pt-2">
              <h2 className="text-3xl font-bold leading-tight text-white">
                Unified Campus Asset &amp; Stock Governance
              </h2>
              <p className="text-sm leading-relaxed text-slate-300">
                Track laboratory instrumentation, IT workstations, departmental requisitions,
                supplier procurements, and asset accountability across every college and
                directorate at Werabe University.
              </p>
            </div>
          </div>

          <div className="border-t border-white/15 pt-6 space-y-2.5 text-xs text-slate-300">
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-400">Target Architecture</span>
              <span className="font-mono text-cyan-300">Java 21 · JavaFX 21 · MySQL 8</span>
            </div>
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-400">Security Model</span>
              <span className="font-mono text-cyan-300">BCrypt · RBAC · Audit Trail</span>
            </div>
          </div>
        </div>

        {/* Right 3D Glassmorphism Login Card */}
        <div
          className="rounded-2xl border border-white/20 bg-white/[0.09] p-6 sm:p-10 text-white backdrop-blur-xl flex flex-col justify-center"
          style={{
            boxShadow: '0 28px 65px -18px rgba(0, 0, 0, 0.6), inset 0 1px 0 rgba(255, 255, 255, 0.2)',
          }}
        >
          <div className="lg:hidden flex items-center gap-4 mb-6 pb-5 border-b border-white/15">
            {!crestFailed && (
              <img
                src={CREST_SRC}
                alt="Werabe University Logo"
                referrerPolicy="no-referrer"
                onError={() => setCrestFailed(true)}
                className="h-20 w-20 rounded-xl object-contain bg-white p-1.5 shadow-lg shrink-0"
              />
            )}
            <div>
              <h1 className="text-lg font-bold text-white">WERABE UNIVERSITY</h1>
              <p className="text-xs font-medium text-cyan-300">Inventory Management System</p>
            </div>
          </div>

          <h2 className="text-2xl font-bold tracking-tight text-white">Sign in to Workspace</h2>
          <p className="mt-1.5 text-sm text-slate-300">
            Enter your university credentials or select an institutional role to continue.
          </p>

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label htmlFor="login-username" className="block text-xs font-semibold text-slate-200 mb-1.5">
                Username
              </label>
              <div className="relative">
                <User className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  id="login-username"
                  type="text"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="e.g. admin"
                  className="w-full rounded-xl border border-white/20 bg-slate-950/65 pl-10 pr-4 py-2.5 text-sm text-white placeholder:text-slate-400 focus:border-cyan-400 focus:ring-2 focus:ring-cyan-400/25 focus:outline-none transition-all"
                />
              </div>
            </div>

            <div>
              <label htmlFor="login-password" className="block text-xs font-semibold text-slate-200 mb-1.5">
                Password
              </label>
              <div className="relative">
                <KeyRound className="h-4 w-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter password"
                  className="w-full rounded-xl border border-white/20 bg-slate-950/65 pl-10 pr-11 py-2.5 text-sm text-white placeholder:text-slate-400 focus:border-cyan-400 focus:ring-2 focus:ring-cyan-400/25 focus:outline-none transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((v) => !v)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  className="absolute right-3 top-1/2 -translate-y-1/2 rounded-md p-1 text-slate-300 hover:text-white hover:bg-white/10 transition-colors cursor-pointer"
                >
                  {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
            </div>

            <div className="flex items-center justify-between text-xs text-slate-300 pt-0.5">
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                  className="h-4 w-4 rounded border-white/30 bg-slate-900 accent-cyan-400"
                />
                Remember me
              </label>
              <button
                type="button"
                onClick={() => setShowForgotInfo((v) => !v)}
                className="text-cyan-300 hover:text-cyan-200 underline-offset-4 hover:underline cursor-pointer"
              >
                Forgot password?
              </button>
            </div>

            {showForgotInfo && (
              <div className="rounded-xl border border-cyan-400/35 bg-cyan-950/55 p-3.5 text-xs leading-relaxed text-cyan-100">
                Contact the Werabe University ICT Directorate (admin@wru.edu.et) to reset your
                BCrypt account password, or use the quick role sign-in below.
              </div>
            )}

            {error && (
              <div className="rounded-xl border border-red-400/45 bg-red-950/65 p-3.5 text-xs font-medium text-red-200">
                {error}
              </div>
            )}

            <button
              type="submit"
              className="w-full flex items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-sky-600 to-cyan-500 px-4 py-3 text-sm font-semibold text-white shadow-lg shadow-sky-950/50 hover:from-sky-500 hover:to-cyan-400 active:translate-y-px transition-all cursor-pointer"
            >
              <Lock className="h-4 w-4" />
              Login to Inventory System
            </button>
          </form>

          {/* Instant Role Preview Sign-In */}
          <div className="mt-7 border-t border-white/15 pt-5">
            <p className="text-xs font-medium text-slate-300 mb-3">
              Quick Role Access (Interactive Preview)
            </p>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {users.filter((u) => u.status === 'Active').slice(0, 4).map((u) => (
                <button
                  key={u.id}
                  type="button"
                  onClick={() => onLoginSuccess(u)}
                  className="flex items-center gap-2.5 rounded-xl border border-white/15 bg-white/[0.06] px-3 py-2.5 text-left text-xs text-slate-100 hover:bg-white/15 hover:border-cyan-400/40 transition-all cursor-pointer"
                >
                  <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-cyan-500/20 text-cyan-300">
                    <UserCheck className="h-3.5 w-3.5" />
                  </div>
                  <div className="min-w-0">
                    <div className="font-semibold truncate">{u.fullName}</div>
                    <div className="text-[10px] text-cyan-300 font-mono truncate">{u.role}</div>
                  </div>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
