import React from 'react';
import { AlertTriangle, RotateCcw } from 'lucide-react';
import { debugError } from '../utils/logger';

interface ErrorBoundaryProps {
  scope?: string;
  onReset?: () => void;
  children: React.ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
  error: Error | null;
  componentStack: string;
}

/**
 * Isolates runtime render errors with actionable stack diagnostics and recovery actions
 * so individual view failures do not white-screen the entire application.
 */
export class ErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  constructor(props: ErrorBoundaryProps) {
    super(props);
    this.state = {
      hasError: false,
      error: null,
      componentStack: '',
    };
  }

  static getDerivedStateFromError(error: Error): Partial<ErrorBoundaryState> {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo): void {
    const scope = this.props.scope ?? 'Root';
    debugError('ERROR_BOUNDARY', `Caught render error in [${scope}]`, {
      message: error.message,
      stack: error.stack,
      componentStack: info.componentStack,
    });
    this.setState({ componentStack: info.componentStack ?? '' });
  }

  private handleRetry = () => {
    this.setState({ hasError: false, error: null, componentStack: '' });
    this.props.onReset?.();
  };

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    const isDev = typeof import.meta !== 'undefined' && Boolean(import.meta.env?.DEV);

    return (
      <div className="rounded-2xl border border-red-200 dark:border-red-900/60 bg-white dark:bg-slate-900 p-6 shadow-lg space-y-4 max-w-2xl mx-auto my-6">
        <div className="flex items-start gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-red-50 text-red-600 dark:bg-red-950/60 dark:text-red-400">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <div className="min-w-0 flex-1">
            <h2 className="text-base font-bold text-slate-900 dark:text-white">
              Something went wrong in {this.props.scope ?? 'this view'}
            </h2>
            <p className="mt-1 text-xs text-slate-600 dark:text-slate-300">
              {this.state.error?.message || 'An unexpected rendering error occurred.'}
            </p>
          </div>
        </div>

        {isDev && (this.state.error?.stack || this.state.componentStack) && (
          <details className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950 p-3 text-[11px] font-mono text-slate-700 dark:text-slate-300">
            <summary className="cursor-pointer font-semibold text-slate-900 dark:text-white">
              Developer Stack Trace
            </summary>
            <pre className="mt-2 whitespace-pre-wrap break-words overflow-x-auto max-h-60">
              {this.state.error?.stack}
              {this.state.componentStack}
            </pre>
          </details>
        )}

        <div className="flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={this.handleRetry}
            className="inline-flex items-center gap-1.5 rounded-xl bg-[#021d6b] hover:bg-[#052a8f] px-4 py-2 text-xs font-semibold text-white cursor-pointer"
          >
            <RotateCcw className="h-3.5 w-3.5" /> Retry View
          </button>
        </div>
      </div>
    );
  }
}
