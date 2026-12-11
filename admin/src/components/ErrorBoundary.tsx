import { Check, Copy, RefreshCw, ShieldAlert, Terminal } from 'lucide-react';
import { Component, type ErrorInfo, type ReactNode } from 'react';
import { adminConsole } from '../lib/console';

interface ErrorBoundaryProps {
  children: ReactNode;
}

interface ErrorBoundaryState {
  hasError: boolean;
  errorMessage: string;
  errorStack: string;
  copied: boolean;
}

export class ErrorBoundary extends Component<
  ErrorBoundaryProps,
  ErrorBoundaryState
> {
  state: ErrorBoundaryState = {
    hasError: false,
    errorMessage: '',
    errorStack: '',
    copied: false,
  };

  static getDerivedStateFromError(error: Error): Partial<ErrorBoundaryState> {
    return {
      hasError: true,
      errorMessage: error.message || 'Unexpected rendering error',
      errorStack: error.stack || '',
    };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    adminConsole.fatal(
      'REACT',
      error.message || 'Unhandled React tree crash',
      `${error.stack || ''}\nComponent stack:${info.componentStack || ''}`,
    );
    this.setState({
      errorStack: [error.stack, info.componentStack].filter(Boolean).join('\n\n'),
    });
  }

  private buildReport(): string {
    return [
      'HOMIGO CARE — Admin Panel Error Report',
      `Time: ${new Date().toISOString()}`,
      `URL: ${window.location.href}`,
      `Message: ${this.state.errorMessage}`,
      this.state.errorStack ? `\nStack:\n${this.state.errorStack}` : '',
      `\nRecent Console Logs:\n${adminConsole.formatAll()}`,
    ]
      .filter(Boolean)
      .join('\n');
  }

  private handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(this.buildReport());
      this.setState({ copied: true });
      window.setTimeout(() => this.setState({ copied: false }), 2500);
    } catch {
      // Fallback ignored if clipboard permission denied
    }
  };

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    return (
      <div className="flex min-h-screen items-center justify-center bg-bg p-6 text-ink">
        <div className="w-full max-w-2xl rounded-card border border-error/30 bg-surface p-6 shadow-hc-md md:p-8">
          <div className="flex items-start gap-3">
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-error-tint text-error">
              <ShieldAlert className="h-6 w-6" strokeWidth={1.75} />
            </div>
            <div className="min-w-0 flex-1">
              <h1 className="text-xl font-bold text-ink">
                Something went wrong
              </h1>
              <p className="mt-1 text-sm text-slate">
                Copy this error report and share it for troubleshooting instead of
                reloading blindly.
              </p>
            </div>
          </div>

          <div className="mt-5 max-h-72 overflow-auto rounded-input border border-line bg-bg p-4 font-mono text-xs text-ink select-all whitespace-pre-wrap break-words">
            {this.buildReport()}
          </div>

          <div className="mt-5 flex flex-wrap items-center gap-3">
            <button
              type="button"
              onClick={() => void this.handleCopy()}
              className="inline-flex min-h-[44px] items-center gap-2 rounded-pill bg-primary px-5 text-sm font-semibold text-white hover:bg-primary-pressed"
            >
              {this.state.copied ? (
                <Check className="h-4 w-4" strokeWidth={1.75} />
              ) : (
                <Copy className="h-4 w-4" strokeWidth={1.75} />
              )}
              <span>{this.state.copied ? 'Copied Report' : 'Copy Error Report'}</span>
            </button>

            <button
              type="button"
              onClick={() => adminConsole.openPanel()}
              className="inline-flex min-h-[44px] items-center gap-2 rounded-pill border border-line bg-surface px-4 text-sm font-semibold text-ink hover:bg-bg"
            >
              <Terminal className="h-4 w-4 text-slate" strokeWidth={1.75} />
              <span>Open Console</span>
            </button>

            <button
              type="button"
              onClick={() => window.location.reload()}
              className="inline-flex min-h-[44px] items-center gap-2 rounded-pill border border-line bg-surface px-4 text-sm font-semibold text-ink hover:bg-bg"
            >
              <RefreshCw className="h-4 w-4 text-slate" strokeWidth={1.75} />
              <span>Reload Page</span>
            </button>
          </div>
        </div>
      </div>
    );
  }
}
