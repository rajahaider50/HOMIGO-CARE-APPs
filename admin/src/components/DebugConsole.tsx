import { Check, Copy, EyeOff, Terminal, Trash2, X } from 'lucide-react';
import { useState, useSyncExternalStore } from 'react';
import { adminConsole, type ConsoleLevel } from '../lib/console';

type FilterTab = 'all' | 'errors' | 'network' | 'info';

const LEVEL_BADGE: Record<ConsoleLevel, string> = {
  info: 'bg-teal-tint text-primary',
  network: 'bg-bg text-ink border border-line',
  warn: 'bg-warning-tint text-warning',
  error: 'bg-error-tint text-error',
  fatal: 'bg-error text-white',
};

export function DebugConsole() {
  const snap = useSyncExternalStore(
    adminConsole.subscribe,
    adminConsole.getSnapshot,
    adminConsole.getSnapshot,
  );
  const [filter, setFilter] = useState<FilterTab>('all');
  const [copiedId, setCopiedId] = useState<number | 'all' | null>(null);

  const visibleEntries = snap.entries.filter((entry) => {
    if (filter === 'errors') {
      return (
        entry.level === 'error' ||
        entry.level === 'fatal' ||
        entry.level === 'warn'
      );
    }
    if (filter === 'network') return entry.level === 'network';
    if (filter === 'info') return entry.level === 'info';
    return true;
  });

  const handleCopyText = async (text: string, key: number | 'all') => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedId(key);
      window.setTimeout(() => setCopiedId(null), 2000);
    } catch {
      // Ignore clipboard denials
    }
  };

  if (!snap.isOpen) {
    if (!snap.isPillVisible) return null;
    return (
      <div className="fixed bottom-4 end-4 z-50 flex items-center gap-1 rounded-pill border border-line bg-surface/95 p-1 shadow-hc-md backdrop-blur">
        <button
          type="button"
          onClick={adminConsole.openPanel}
          aria-label="Open diagnostic console"
          className="inline-flex min-h-[36px] items-center gap-2 rounded-pill px-3 text-xs font-semibold text-ink hover:bg-bg"
        >
          <Terminal className="h-3.5 w-3.5 text-primary" strokeWidth={1.75} />
          <span>Console</span>
          {snap.errorCount > 0 ? (
            <span className="inline-flex min-w-[18px] items-center justify-center rounded-full bg-error px-1.5 py-0.5 text-[10px] font-bold text-white">
              {snap.errorCount}
            </span>
          ) : null}
        </button>
        <button
          type="button"
          onClick={() => adminConsole.setPillVisible(false)}
          aria-label="Hide console button"
          title="Hide floating button (re-open from top bar)"
          className="flex h-8 w-8 items-center justify-center rounded-full text-slate hover:bg-bg hover:text-ink"
        >
          <X className="h-3.5 w-3.5" strokeWidth={1.75} />
        </button>
      </div>
    );
  }

  return (
    <div
      role="dialog"
      aria-label="Diagnostic Console"
      className="fixed inset-x-3 bottom-3 z-50 mx-auto flex max-h-[75vh] max-w-4xl flex-col rounded-card border border-line bg-surface shadow-hc-md md:inset-x-6 md:bottom-6"
    >
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-line px-4 py-3">
        <div className="flex items-center gap-2">
          <Terminal className="h-4 w-4 text-primary" strokeWidth={1.75} />
          <h2 className="text-sm font-bold text-ink">Admin Diagnostic Console</h2>
          <span className="rounded-full bg-bg px-2 py-0.5 text-xs font-medium text-slate">
            {visibleEntries.length}
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => void handleCopyText(adminConsole.formatAll(), 'all')}
            className="inline-flex min-h-[34px] items-center gap-1.5 rounded-pill border border-line bg-surface px-3 text-xs font-semibold text-ink hover:bg-bg"
          >
            {copiedId === 'all' ? (
              <Check className="h-3.5 w-3.5 text-primary" strokeWidth={1.75} />
            ) : (
              <Copy className="h-3.5 w-3.5 text-slate" strokeWidth={1.75} />
            )}
            <span>{copiedId === 'all' ? 'Copied' : 'Copy All'}</span>
          </button>

          <button
            type="button"
            onClick={adminConsole.clear}
            className="inline-flex min-h-[34px] items-center gap-1.5 rounded-pill border border-line bg-surface px-3 text-xs font-semibold text-ink hover:bg-bg"
          >
            <Trash2 className="h-3.5 w-3.5 text-slate" strokeWidth={1.75} />
            <span>Clear</span>
          </button>

          <button
            type="button"
            onClick={() => adminConsole.setPillVisible(false)}
            className="inline-flex min-h-[34px] items-center gap-1.5 rounded-pill border border-line bg-surface px-3 text-xs font-semibold text-slate hover:bg-bg hover:text-ink"
          >
            <EyeOff className="h-3.5 w-3.5" strokeWidth={1.75} />
            <span>Hide</span>
          </button>

          <button
            type="button"
            onClick={adminConsole.closePanel}
            aria-label="Close console"
            className="flex h-8 w-8 items-center justify-center rounded-full text-slate hover:bg-bg hover:text-ink"
          >
            <X className="h-4 w-4" strokeWidth={1.75} />
          </button>
        </div>
      </div>

      <div className="flex items-center gap-2 border-b border-line bg-bg/60 px-4 py-2">
        {(
          [
            ['all', 'All'],
            ['errors', 'Errors'],
            ['network', 'Network'],
            ['info', 'Info'],
          ] as Array<[FilterTab, string]>
        ).map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setFilter(key)}
            className={`rounded-full px-3 py-1 text-xs font-semibold transition ${
              filter === key
                ? 'bg-primary text-white'
                : 'text-slate hover:bg-surface hover:text-ink'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="flex-1 space-y-2 overflow-y-auto p-4 font-mono text-xs">
        {visibleEntries.length === 0 ? (
          <div className="py-8 text-center text-slate">
            No console entries recorded yet.
          </div>
        ) : (
          visibleEntries.map((entry) => {
            const fullText = entry.detail
              ? `[${entry.at}] [${entry.level.toUpperCase()}] [${entry.tag}] ${entry.message}\n${entry.detail}`
              : `[${entry.at}] [${entry.level.toUpperCase()}] [${entry.tag}] ${entry.message}`;
            return (
              <div
                key={entry.id}
                className="rounded-input border border-line bg-bg/50 p-3"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`rounded px-1.5 py-0.5 text-[10px] font-bold uppercase ${LEVEL_BADGE[entry.level]}`}
                    >
                      {entry.level}
                    </span>
                    <span className="font-semibold text-ink">{entry.tag}</span>
                    <span className="text-[11px] text-slate">{entry.at}</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => void handleCopyText(fullText, entry.id)}
                    aria-label="Copy entry"
                    className="inline-flex items-center gap-1 rounded px-2 py-0.5 text-[11px] font-semibold text-primary hover:bg-surface"
                  >
                    {copiedId === entry.id ? (
                      <Check className="h-3 w-3" />
                    ) : (
                      <Copy className="h-3 w-3" />
                    )}
                    <span>{copiedId === entry.id ? 'Copied' : 'Copy'}</span>
                  </button>
                </div>
                <p className="mt-1.5 whitespace-pre-wrap break-words font-sans text-xs font-medium text-ink">
                  {entry.message}
                </p>
                {entry.detail ? (
                  <pre className="mt-1.5 max-h-40 overflow-auto whitespace-pre-wrap break-words rounded bg-surface p-2 text-[11px] text-slate select-all">
                    {entry.detail}
                  </pre>
                ) : null}
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
