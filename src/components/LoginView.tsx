import React, { useEffect, useState } from 'react';
import { Eye, EyeOff, KeyRound, Lock, ShieldCheck, User } from 'lucide-react';

interface LoginViewProps {
  /** Returns a safe error message on failure, or null after a successful sign-in. */
  onLoginSuccess: (username: string, password: string) => Promise<string | null>;
  busy?: boolean;
}

const CREST_SRC = '/assets/aistudio/image_77625145.png';
const CAMPUS_BG_SRC = '/assets/aistudio/image_aa6795f4.png';
const REMEMBERED_USER_KEY = 'wru_remembered_user';

export const LoginView: React.FC<LoginViewProps> = ({ onLoginSuccess, busy = false }) => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(false);
  const [error, setError] = useState('');
  const [showForgotInfo, setShowForgotInfo] = useState(false);
  const [crestFailed, setCrestFailed] = useState(false);
  const [bgFailed, setBgFailed] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [tilt, setTilt] = useState({ x: 0, y: 0 });

  useEffect(() => {
    const saved = localStorage.getItem(REMEMBERED_USER_KEY);
    if (saved) {
      setUsername(saved);
      setRememberMe(true);
    }
  }, []);

  const handleMouseMove = (e: React.MouseEvent<HTMLDivElement>) => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const nx = (e.clientX - rect.left) / rect.width - 0.5;
    const ny = (e.clientY - rect.top) / rect.height - 0.5;
    setTilt({ x: nx, y: ny });
  };

  const handleMouseLeave = () => {
    setTilt({ x: 0, y: 0 });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    if (!username.trim() || !password) {
      setError('Please enter both your username and password.');
      return;
    }
    setSubmitting(true);
    try {
      const failure = await onLoginSuccess(username.trim(), password);
      if (failure) {
        setError(failure);
        return;
      }
      if (rememberMe) {
        localStorage.setItem(REMEMBERED_USER_KEY, username.trim());
      } else {
        localStorage.removeItem(REMEMBERED_USER_KEY);
      }
      // Password is never persisted or logged.
      setPassword('');
    } finally {
      setSubmitting(false);
    }
  };

  const isBusy = busy || submitting;

  const card3dTransform = `perspective(1400px) rotateX(${(-tilt.y * 3.2).toFixed(2)}deg) rotateY(${(tilt.x * 3.8).toFixed(2)}deg) translateZ(0)`;
  const bgParallaxTransform = `scale(1.06) translate3d(${(-tilt.x * 16).toFixed(1)}px, ${(-tilt.y * 12).toFixed(1)}px, 0)`;

  return (
    <div
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      className="relative min-h-screen w-full overflow-hidden flex items-center justify-center p-4 sm:p-6 lg:p-10 bg-[#051126]"
    >
      {/* Fullscreen Campus Background Layer with subtle 3D Parallax */}
      {!bgFailed && (
        <div
          className="pointer-events-none fixed inset-0 z-0 transition-transform duration-300 ease-out will-change-transform"
          style={{ transform: bgParallaxTransform }}
        >
          <img
            src={CAMPUS_BG_SRC}
            alt="Werabe University Campus"
            referrerPolicy="no-referrer"
            onError={() => setBgFailed(true)}
            className="h-full w-full object-cover object-center brightness-[0.86] contrast-[1.06] saturate-[1.1]"
          />
        </div>
      )}

      {/* Atmospheric 3D Depth Vignette & Glass Gradient Overlay */}
      <div
        className="pointer-events-none fixed inset-0 z-0"
        style={{
          background:
            'radial-gradient(circle at 20% 18%, rgba(14, 165, 233, 0.22), transparent 46%), radial-gradient(circle at 82% 82%, rgba(224, 159, 62, 0.16), transparent 44%), linear-gradient(135deg, rgba(4, 16, 40, 0.72) 0%, rgba(7, 29, 68, 0.48) 50%, rgba(4, 16, 40, 0.78) 100%)',
        }}
      />

      {/* Foreground 3D Glassmorphism Stage */}
      <div
        className="relative z-10 w-full max-w-5xl grid grid-cols-1 lg:grid-cols-2 gap-6 lg:gap-8 items-stretch animate-page-in transition-transform duration-300 ease-out"
        style={{ transform: card3dTransform, transformStyle: 'preserve-3d' }}
      >
        {/* Left Institutional Context 3D Glass Panel */}
        <div
          className="hidden lg:flex flex-col justify-between rounded-3xl border border-white/25 bg-slate-950/45 p-10 text-white backdrop-blur-md"
          style={{
            boxShadow:
              '0 32px 70px -18px rgba(0, 0, 0, 0.7), 0 0 0 1px rgba(255, 255, 255, 0.08), inset 0 1px 1px rgba(255, 255, 255, 0.35), inset 0 -1px 1px rgba(0, 0, 0, 0.25)',
            transform: 'translateZ(24px)',
          }}
        >
          <div className="space-y-7">
            <div className="flex items-center gap-5">
              {!crestFailed ? (
                <div
                  className="rounded-2xl bg-white p-2 shadow-2xl shrink-0"
                  style={{
                    boxShadow: '0 16px 32px -10px rgba(0, 0, 0, 0.55), inset 0 1px 0 rgba(255,255,255,0.9)',
                  }}
                >
                  <img
                    src={CREST_SRC}
                    alt="Werabe University Logo"
                    referrerPolicy="no-referrer"
                    onError={() => setCrestFailed(true)}
                    className="h-24 w-24 rounded-xl object-contain"
                  />
                </div>
              ) : (
                <div className="h-28 w-28 rounded-2xl bg-cyan-500/20 border border-cyan-400/40 flex items-center justify-center shrink-0">
                  <ShieldCheck className="h-12 w-12 text-cyan-300" />
                </div>
              )}
              <div>
                <h1 className="text-2xl font-bold tracking-tight text-white drop-shadow-sm">
                  WERABE UNIVERSITY
                </h1>
                <p className="text-sm font-semibold text-cyan-300 drop-shadow-sm">
                  Inventory Management System
                </p>
              </div>
            </div>

            <div className="space-y-3.5 pt-2">
              <h2 className="text-3xl font-bold leading-tight text-white drop-shadow-sm">
                Unified Campus Asset &amp; Stock Governance
              </h2>
              <p className="text-sm leading-relaxed text-slate-100/90">
                Track laboratory instrumentation, IT workstations, departmental requisitions,
                supplier procurements, and asset accountability across every college and
                directorate at Werabe University.
              </p>
            </div>
          </div>

          <div className="border-t border-white/20 pt-6 space-y-2.5 text-xs text-slate-200">
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-300">Target Architecture</span>
              <span className="font-mono text-cyan-300">Java 21 · Spring Boot · MySQL 8</span>
            </div>
            <div className="flex items-center justify-between gap-4">
              <span className="text-slate-300">Security Model</span>
              <span className="font-mono text-cyan-300">JWT · BCrypt · RBAC</span>
            </div>
          </div>
        </div>

        {/* Right 3D Glassmorphism Login Card */}
        <div
          className="rounded-3xl border border-white/30 bg-slate-950/55 p-6 sm:p-10 text-white backdrop-blur-xl flex flex-col justify-center"
          style={{
            boxShadow:
              '0 36px 80px -16px rgba(0, 0, 0, 0.78), 0 0 0 1px rgba(255, 255, 255, 0.1), inset 0 1px 1px rgba(255, 255, 255, 0.38), inset 0 -1px 1px rgba(0, 0, 0, 0.3)',
            transform: 'translateZ(36px)',
          }}
        >
          <div className="lg:hidden flex items-center gap-4 mb-6 pb-5 border-b border-white/20">
            {!crestFailed && (
              <img
                src={CREST_SRC}
                alt="Werabe University Logo"
                referrerPolicy="no-referrer"
                onError={() => setCrestFailed(true)}
                className="h-20 w-20 rounded-xl object-contain bg-white p-1.5 shadow-xl shrink-0"
              />
            )}
            <div>
              <h1 className="text-lg font-bold text-white">WERABE UNIVERSITY</h1>
              <p className="text-xs font-semibold text-cyan-300">Inventory Management System</p>
            </div>
          </div>

          <h2 className="text-2xl font-bold tracking-tight text-white">Sign in to Workspace</h2>
          <p className="mt-1.5 text-sm text-slate-200">
            Enter your university credentials. Access is verified by the inventory server.
          </p>

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label htmlFor="login-username" className="block text-xs font-semibold text-slate-100 mb-1.5">
                Username
              </label>
              <div className="relative">
                <User className="h-4 w-4 text-slate-300 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  id="login-username"
                  type="text"
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="e.g. admin"
                  className="w-full rounded-xl border border-white/25 bg-slate-950/70 pl-10 pr-4 py-2.5 text-sm text-white placeholder:text-slate-400 focus:border-cyan-400 focus:ring-2 focus:ring-cyan-400/30 focus:outline-none transition-all shadow-inner"
                />
              </div>
            </div>

            <div>
              <label htmlFor="login-password" className="block text-xs font-semibold text-slate-100 mb-1.5">
                Password
              </label>
              <div className="relative">
                <KeyRound className="h-4 w-4 text-slate-300 absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  id="login-password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter password"
                  className="w-full rounded-xl border border-white/25 bg-slate-950/70 pl-10 pr-11 py-2.5 text-sm text-white placeholder:text-slate-400 focus:border-cyan-400 focus:ring-2 focus:ring-cyan-400/30 focus:outline-none transition-all shadow-inner"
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

            <div className="flex items-center justify-between text-xs text-slate-200 pt-0.5">
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                  className="h-4 w-4 rounded border-white/30 bg-slate-900 accent-cyan-400"
                />
                Remember username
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
              <div className="rounded-xl border border-cyan-400/40 bg-cyan-950/65 p-3.5 text-xs leading-relaxed text-cyan-100">
                Contact the Werabe University ICT Directorate (admin@wru.edu.et) to reset your
                account password.
              </div>
            )}

            {error && (
              <div className="rounded-xl border border-red-400/50 bg-red-950/75 p-3.5 text-xs font-medium text-red-100">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={isBusy}
              className="w-full flex items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-sky-600 to-cyan-500 px-4 py-3 text-sm font-semibold text-white shadow-xl shadow-sky-950/60 hover:from-sky-500 hover:to-cyan-400 active:translate-y-px transition-all disabled:opacity-60 cursor-pointer"
              style={{
                boxShadow: '0 14px 28px -8px rgba(6, 182, 212, 0.45), inset 0 1px 0 rgba(255, 255, 255, 0.35)',
              }}
            >
              <Lock className="h-4 w-4" />
              {isBusy ? 'Signing in...' : 'Login to Inventory System'}
            </button>
          </form>

          <div className="mt-7 border-t border-white/20 pt-5 text-[11px] leading-relaxed text-slate-300">
            Sign-in is performed against the Spring Boot REST API. Your password is sent only
            over the configured API connection and is never stored in the browser.
          </div>
        </div>
      </div>
    </div>
  );
};
