export type ConsoleLevel = 'info' | 'network' | 'warn' | 'error' | 'fatal';

export interface ConsoleEntry {
  id: number;
  at: string;
  level: ConsoleLevel;
  tag: string;
  message: string;
  detail?: string;
}

export interface ConsoleSnapshot {
  entries: ConsoleEntry[];
  isOpen: boolean;
  isPillVisible: boolean;
  errorCount: number;
}

function redactSensitive(input: string): string {
  return input
    .replace(/(Bearer\s+)[A-Za-z0-9\-._~+/]+=*/gi, '$1[REDACTED]')
    .replace(/("(?:password|privateKey|token|apiSecret)"\s*:\s*")([^"]*)(")/gi, '$1[REDACTED]$3');
}

class AdminConsoleStore {
  private entries: ConsoleEntry[] = [];
  private nextId = 1;
  private isOpen = false;
  private isPillVisible = true;
  private readonly listeners = new Set<() => void>();
  private snapshot: ConsoleSnapshot = {
    entries: [],
    isOpen: false,
    isPillVisible: true,
    errorCount: 0,
  };

  subscribe = (listener: () => void): (() => void) => {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  };

  getSnapshot = (): ConsoleSnapshot => this.snapshot;

  private emit() {
    this.snapshot = {
      entries: [...this.entries],
      isOpen: this.isOpen,
      isPillVisible: this.isPillVisible,
      errorCount: this.entries.filter(
        (e) => e.level === 'error' || e.level === 'fatal',
      ).length,
    };
    for (const listener of this.listeners) {
      listener();
    }
  }

  log(level: ConsoleLevel, tag: string, message: string, detail?: unknown) {
    let detailStr: string | undefined;
    if (detail !== undefined && detail !== null) {
      if (detail instanceof Error) {
        detailStr = redactSensitive(
          detail.stack ? `${detail.message}\n${detail.stack}` : detail.message,
        );
      } else if (typeof detail === 'string') {
        detailStr = redactSensitive(detail);
      } else {
        try {
          detailStr = redactSensitive(JSON.stringify(detail, null, 2));
        } catch {
          detailStr = redactSensitive(String(detail));
        }
      }
    }

    this.entries.unshift({
      id: this.nextId++,
      at: new Date().toISOString(),
      level,
      tag,
      message: redactSensitive(message),
      detail: detailStr,
    });
    if (this.entries.length > 250) {
      this.entries.length = 250;
    }
    this.emit();
  }

  info(tag: string, message: string, detail?: unknown) {
    this.log('info', tag, message, detail);
  }

  network(tag: string, message: string, detail?: unknown) {
    this.log('network', tag, message, detail);
  }

  warn(tag: string, message: string, detail?: unknown) {
    this.log('warn', tag, message, detail);
  }

  error(tag: string, message: string, detail?: unknown) {
    this.log('error', tag, message, detail);
  }

  fatal(tag: string, message: string, detail?: unknown) {
    this.log('fatal', tag, message, detail);
  }

  openPanel = () => {
    this.isOpen = true;
    this.isPillVisible = true;
    this.emit();
  };

  closePanel = () => {
    this.isOpen = false;
    this.emit();
  };

  togglePanel = () => {
    this.isOpen = !this.isOpen;
    if (this.isOpen) {
      this.isPillVisible = true;
    }
    this.emit();
  };

  setPillVisible = (visible: boolean) => {
    this.isPillVisible = visible;
    if (!visible) {
      this.isOpen = false;
    }
    this.emit();
  };

  clear = () => {
    this.entries = [];
    this.emit();
  };

  formatAll(): string {
    if (this.entries.length === 0) {
      return 'HOMIGO CARE Admin Console — no entries captured.';
    }
    return this.entries
      .map((e) => {
        const header = `[${e.at}] [${e.level.toUpperCase()}] [${e.tag}] ${e.message}`;
        return e.detail ? `${header}\n${e.detail}` : header;
      })
      .join('\n\n---\n\n');
  }
}

export const adminConsole = new AdminConsoleStore();
