import '@fontsource/inter/400.css';
import '@fontsource/inter/500.css';
import '@fontsource/inter/600.css';
import '@fontsource/inter/700.css';
import '@fontsource/noto-naskh-arabic/500.css';
import '@fontsource/noto-naskh-arabic/600.css';
import '@fontsource/noto-nastaliq-urdu/400.css';
import '@fontsource/noto-nastaliq-urdu/600.css';
import '@fontsource/noto-nastaliq-urdu/700.css';

import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import { ErrorBoundary } from './components/ErrorBoundary';
import { adminConsole } from './lib/console';
import './index.css';

if (typeof window !== 'undefined') {
  window.addEventListener('error', (event) => {
    adminConsole.fatal(
      'WINDOW',
      event.message || 'Uncaught window error',
      event.error ?? `${event.filename}:${event.lineno}:${event.colno}`,
    );
  });
  window.addEventListener('unhandledrejection', (event) => {
    adminConsole.error(
      'PROMISE',
      'Unhandled Promise Rejection',
      event.reason,
    );
  });
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ErrorBoundary>
      <App />
    </ErrorBoundary>
  </StrictMode>,
);
