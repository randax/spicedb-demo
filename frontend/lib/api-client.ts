import type { DebugInfo } from "@/types/api";

const API_BASE = process.env.GITTY_API_URL || "http://localhost:8080";

export interface ApiOptions {
  token?: string | null;
  debug?: boolean;
  signal?: AbortSignal;
}

export interface ApiResponse<T> {
  data: T;
  debugInfo?: DebugInfo;
  status: number;
}

function extractDebugInfo(headers: Headers): DebugInfo | undefined {
  const check = headers.get("X-SpiceDB-Check");
  if (!check) return undefined;

  return {
    check,
    result: headers.get("X-SpiceDB-Result") || "",
    reason: headers.get("X-SpiceDB-Reason") || "",
    durationMs: headers.get("X-SpiceDB-Duration-Ms") || "",
    timestamp: Date.now(),
  };
}

async function request<T>(
  method: string,
  path: string,
  options: ApiOptions & { body?: unknown } = {}
): Promise<ApiResponse<T>> {
  const { token, debug = true, body, signal } = options;

  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };

  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  if (debug) {
    headers["X-Debug-Mode"] = "true";
  }

  const url = `${API_BASE}${path}`;

  const response = await fetch(url, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
    signal,
  });

  const debugInfo = extractDebugInfo(response.headers);

  if (!response.ok) {
    const errorBody = await response.json().catch(() => ({
      error: "Unknown error",
      message: response.statusText,
    }));
    const error = new ApiError(
      errorBody.message || response.statusText,
      response.status,
      errorBody,
      debugInfo
    );
    throw error;
  }

  // Handle 204 No Content
  if (response.status === 204) {
    return { data: null as T, debugInfo, status: response.status };
  }

  const raw = await response.text();
  if (!raw) {
    return { data: null as T, debugInfo, status: response.status };
  }

  const data = JSON.parse(raw) as T;
  return { data, debugInfo, status: response.status };
}

export class ApiError extends Error {
  constructor(
    message: string,
    public status: number,
    public body: Record<string, unknown>,
    public debugInfo?: DebugInfo
  ) {
    super(message);
    this.name = "ApiError";
  }
}

// Client-side API calls that go through the proxy
const CLIENT_API_BASE = "/api/proxy";

async function clientRequest<T>(
  method: string,
  path: string,
  options: { body?: unknown; signal?: AbortSignal } = {}
): Promise<ApiResponse<T>> {
  const { body, signal } = options;

  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    "X-Debug-Mode": "true",
  };

  const url = `${CLIENT_API_BASE}${path}`;

  const response = await fetch(url, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
    signal,
  });

  const debugInfo = extractDebugInfo(response.headers);

  if (!response.ok) {
    const errorBody = await response.json().catch(() => ({
      error: "Unknown error",
      message: response.statusText,
    }));

    if (response.status === 401 && typeof window !== "undefined") {
      window.location.assign("/login");
    }

    throw new ApiError(
      errorBody.message || response.statusText,
      response.status,
      errorBody,
      debugInfo
    );
  }

  if (response.status === 204) {
    return { data: null as T, debugInfo, status: response.status };
  }

  const raw = await response.text();
  if (!raw) {
    return { data: null as T, debugInfo, status: response.status };
  }

  const data = JSON.parse(raw) as T;
  return { data, debugInfo, status: response.status };
}

// Server-side API (uses direct backend URL with token)
export const serverApi = {
  get: <T>(path: string, options: ApiOptions = {}) =>
    request<T>("GET", path, options),
  post: <T>(path: string, body: unknown, options: ApiOptions = {}) =>
    request<T>("POST", path, { ...options, body }),
  put: <T>(path: string, body: unknown, options: ApiOptions = {}) =>
    request<T>("PUT", path, { ...options, body }),
  patch: <T>(path: string, body: unknown, options: ApiOptions = {}) =>
    request<T>("PATCH", path, { ...options, body }),
  delete: <T>(path: string, options: ApiOptions = {}) =>
    request<T>("DELETE", path, options),
};

// Client-side API (uses proxy route)
export const clientApi = {
  get: <T>(path: string, options?: { signal?: AbortSignal }) =>
    clientRequest<T>("GET", path, options),
  post: <T>(path: string, body: unknown, options?: { signal?: AbortSignal }) =>
    clientRequest<T>("POST", path, { ...options, body }),
  put: <T>(path: string, body: unknown, options?: { signal?: AbortSignal }) =>
    clientRequest<T>("PUT", path, { ...options, body }),
  patch: <T>(path: string, body: unknown, options?: { signal?: AbortSignal }) =>
    clientRequest<T>("PATCH", path, { ...options, body }),
  delete: <T>(path: string, options?: { signal?: AbortSignal }) =>
    clientRequest<T>("DELETE", path, options),
};

// SWR fetcher for client-side data fetching
export const swrFetcher = async <T>(path: string): Promise<T> => {
  const response = await clientApi.get<T>(path);
  return response.data;
};

// SWR fetcher that also captures debug info
export function createSwrFetcherWithDebug(addCheck: (info: DebugInfo) => void) {
  return async <T>(path: string): Promise<T> => {
    const response = await clientApi.get<T>(path);
    if (response.debugInfo) {
      addCheck(response.debugInfo);
    }
    return response.data;
  };
}
