/*
  Shared HTTP client for all SocialSpark backend calls (/api/v1/*).
  - Enforces a default request timeout via AbortSignal.timeout so hung backend
    calls fail predictably instead of leaving UI spinners stuck forever.
  - Caches the Spring Security CSRF token in memory (fetched once from
    GET /api/v1/auth/csrf) and transparently refreshes it on 403.
  - Transparently refreshes expired access cookies via POST /api/v1/auth/refresh
    on 401 (deduplicated across concurrent requests).
*/

import { showTestData } from '@/lib/dev-mode';

export const BACKEND_ORIGIN = showTestData
  ? ''
  : process.env.NEXT_PUBLIC_API_URL?.replace(/\/+$/, '') ||
  'http://localhost:8080';

export const API_BASE_URL = showTestData ? '/api/dev-ui' : `${BACKEND_ORIGIN}/api/v1`;

const DEFAULT_TIMEOUT_MS = 12_000;

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors?: Record<string, string>;

  constructor(
    message: string,
    status: number,
    fieldErrors?: Record<string, string>
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';

const MUTATING_METHODS: ReadonlySet<HttpMethod> = new Set([
  'POST',
  'PUT',
  'PATCH',
  'DELETE',
]);

interface CsrfPayload {
  token?: string;
  csrfToken?: string;
  headerName?: string;
}

let cachedCsrfToken: string | null = null;
let csrfPromise: Promise<string | null> | null = null;

export function clearCsrfToken(): void {
  cachedCsrfToken = null;
}

export async function ensureCsrfToken(forceRefresh = false): Promise<string | null> {
  if (!forceRefresh && cachedCsrfToken) {
    return cachedCsrfToken;
  }
  if (csrfPromise) {
    return csrfPromise;
  }

  csrfPromise = (async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/auth/csrf`, {
        method: 'GET',
        credentials: 'include',
        headers: { Accept: 'application/json' },
        signal: AbortSignal.timeout(DEFAULT_TIMEOUT_MS),
      });

      if (response.ok) {
        const contentType = response.headers.get('content-type') || '';
        if (contentType.includes('application/json')) {
          const data = (await response.json()) as CsrfPayload | string;
          const token =
            typeof data === 'string'
              ? data
              : data && typeof data === 'object'
                ? data.token || data.csrfToken || null
                : null;
          if (token) {
            cachedCsrfToken = token;
            return token;
          }
        }
      }
    } catch {
      // Caller will surface the error if the subsequent request fails
    } finally {
      csrfPromise = null;
    }

    return null;
  })();

  return csrfPromise;
}

interface ErrorResponsePayload {
  message?: string;
  detail?: string;
  error?: string;
  errors?:
    | Record<string, string>
    | Array<{ field?: string; defaultMessage?: string; message?: string }>;
  fieldErrors?: Record<string, string>;
}

async function parseApiError(response: Response): Promise<ApiError> {
  let message = `Request failed (${response.status})`;
  let fieldErrors: Record<string, string> | undefined;

  try {
    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      const data = (await response.json()) as ErrorResponsePayload;
      if (data.fieldErrors && typeof data.fieldErrors === 'object') {
        fieldErrors = data.fieldErrors;
      } else if (Array.isArray(data.errors)) {
        const mapped: Record<string, string> = {};
        for (const item of data.errors) {
          const msg = item.defaultMessage || item.message;
          if (item.field && msg) {
            mapped[item.field] = msg;
          }
        }
        if (Object.keys(mapped).length > 0) {
          fieldErrors = mapped;
        }
      } else if (data.errors && typeof data.errors === 'object') {
        fieldErrors = data.errors;
      }

      const firstFieldError = fieldErrors
        ? Object.values(fieldErrors)[0]
        : undefined;

      message =
        firstFieldError ||
        data.message ||
        data.detail ||
        data.error ||
        message;
    } else {
      const text = (await response.text()).trim();
      if (text) message = text;
    }
  } catch {
    // Keep default status message
  }

  return new ApiError(message, response.status, fieldErrors);
}

export interface ApiRequestOptions {
  method?: HttpMethod;
  body?: unknown;
  headers?: Record<string, string>;
  skipAuthRefresh?: boolean;
  timeoutMs?: number;
  signal?: AbortSignal;
}

let refreshPromise: Promise<boolean> | null = null;

async function tryRefreshTokens(): Promise<boolean> {
  if (refreshPromise) return refreshPromise;

  refreshPromise = (async () => {
    try {
      const csrfToken = await ensureCsrfToken();
      const headers: Record<string, string> = {
        Accept: 'application/json',
      };
      if (csrfToken) {
        headers['X-XSRF-TOKEN'] = csrfToken;
      }
      const res = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers,
        signal: AbortSignal.timeout(DEFAULT_TIMEOUT_MS),
      });
      if (res.ok) {
        clearCsrfToken();
      }
      return res.ok;
    } catch {
      return false;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

function isTimeoutError(error: unknown): boolean {
  return (
    error instanceof DOMException &&
    (error.name === 'TimeoutError' || error.name === 'AbortError')
  );
}

export async function apiRequest<T>(
  path: string,
  options: ApiRequestOptions = {}
): Promise<T> {
  const method: HttpMethod = options.method ?? 'GET';
  const timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;
  const headers: Record<string, string> = {
    Accept: 'application/json',
    ...options.headers,
  };

  if (MUTATING_METHODS.has(method)) {
    const csrfToken = await ensureCsrfToken();
    if (csrfToken) {
      headers['X-XSRF-TOKEN'] = csrfToken;
    }
  }

  let serializedBody: BodyInit | undefined;
  if (options.body instanceof FormData) {
    serializedBody = options.body;
  } else if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
    serializedBody = JSON.stringify(options.body);
  }

  const url = path.startsWith('http') ? path : `${API_BASE_URL}${path}`;

  const execute = async () => {
    const timeout = AbortSignal.timeout(timeoutMs);
    const signal = options.signal ? AbortSignal.any([options.signal, timeout]) : timeout;
    try {
      return await fetch(url, {
        method,
        credentials: 'include',
        headers,
        body: serializedBody,
        signal,
      });
    } catch (error) {
      if (!options.signal?.aborted && isTimeoutError(error)) {
        throw new ApiError('Request timed out. Please try again.', 408);
      }
      throw error;
    }
  };

  options.signal?.throwIfAborted();
  let response = await execute();
  options.signal?.throwIfAborted();

  // If a cached CSRF token went stale, refresh it once and retry the mutation.
  if (response.status === 403 && MUTATING_METHODS.has(method)) {
    const freshCsrf = await ensureCsrfToken(true);
    if (freshCsrf) {
      headers['X-XSRF-TOKEN'] = freshCsrf;
      response = await execute();
    }
  }

  const isAuthEndpoint =
    path.startsWith('/auth/login') ||
    path.startsWith('/auth/register') ||
    path.startsWith('/auth/refresh');

  if (
    response.status === 401 &&
    !isAuthEndpoint &&
    !options.skipAuthRefresh
  ) {
    const refreshed = await tryRefreshTokens();
    if (refreshed) {
      if (MUTATING_METHODS.has(method)) {
        const nextCsrf = await ensureCsrfToken(true);
        if (nextCsrf) {
          headers['X-XSRF-TOKEN'] = nextCsrf;
        }
      }
      response = await execute();
    }
  }

  if (!response.ok) {
    throw await parseApiError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const contentType = response.headers.get('content-type') || '';
  if (!contentType.includes('application/json')) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
