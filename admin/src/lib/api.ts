import { adminConsole } from './console';
import { getClientAuth } from './firebase';

export class ApiError extends Error {
  public readonly status: number;
  public readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export async function apiRequest<T>(
  path: string,
  options: {
    method?: 'GET' | 'POST';
    body?: Record<string, unknown>;
    extraHeaders?: Record<string, string>;
  } = {},
): Promise<T> {
  const method = options.method ?? 'GET';
  const auth = getClientAuth();
  const user = auth?.currentUser;
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.extraHeaders ?? {}),
  };

  if (user) {
    const token = await user.getIdToken();
    headers.Authorization = `Bearer ${token}`;
  }

  const startedAt = performance.now();
  let res: Response;
  try {
    res = await fetch(path, {
      method,
      headers,
      body: options.body ? JSON.stringify(options.body) : undefined,
    });
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'Network request failed';
    adminConsole.error('API', `${method} ${path} network failure: ${msg}`, err);
    throw new ApiError(0, 'NETWORK_ERROR', msg);
  }

  const durationMs = Math.round(performance.now() - startedAt);
  const rawText = await res.text();
  const trimmed = rawText.trimStart();

  if (
    trimmed.startsWith('<!doctype') ||
    trimmed.startsWith('<!DOCTYPE') ||
    trimmed.startsWith('<html')
  ) {
    const isVercelSso =
      rawText.includes('Vercel') || rawText.includes('_vercel_sso');
    const code = isVercelSso ? 'VERCEL_SSO_BLOCKED' : 'HTML_RESPONSE';
    const message = isVercelSso
      ? 'Vercel Deployment Protection SSO blocked the API request. Disable Deployment Protection in Vercel Project Settings.'
      : `Server returned HTML instead of JSON (${res.status}) for ${path}.`;
    adminConsole.error('API', `${method} ${path} -> ${res.status} (${code})`, {
      status: res.status,
      snippet: rawText.slice(0, 300),
    });
    throw new ApiError(res.status, code, message);
  }

  let payload = {} as {
    ok?: boolean;
    error?: { code?: string; message?: string };
  } & T;
  if (trimmed.length > 0) {
    try {
      payload = JSON.parse(rawText) as {
        ok?: boolean;
        error?: { code?: string; message?: string };
      } & T;
    } catch {
      adminConsole.error(
        'API',
        `${method} ${path} -> ${res.status} invalid JSON`,
        rawText.slice(0, 300),
      );
      throw new ApiError(
        res.status,
        'INVALID_JSON',
        `Invalid JSON response (${res.status}) from ${path}`,
      );
    }
  }

  if (!res.ok || payload.ok === false) {
    const code = payload.error?.code || 'API_ERROR';
    const msg = payload.error?.message || `Request failed (${res.status})`;
    adminConsole.error(
      'API',
      `${method} ${path} -> ${res.status} (${code}) in ${durationMs}ms: ${msg}`,
    );
    throw new ApiError(res.status, code, msg);
  }

  adminConsole.network('API', `${method} ${path} -> ${res.status} (${durationMs}ms)`);
  return payload;
}
