"use client";

import { APP_CONFIG } from "@/lib/config";
import { useAuthStore } from "@/stores/auth-store";
import type { ErrorResponse } from "@/types/api";
import type { AuthResponse } from "@/types/domain";

export class ApiError extends Error {
  readonly status: number;
  readonly code: number;
  readonly path?: string;
  readonly errors?: Record<string, string>;
  readonly raw?: ErrorResponse;

  constructor(params: {
    message: string;
    status: number;
    code?: number;
    path?: string;
    errors?: Record<string, string>;
    raw?: ErrorResponse;
  }) {
    super(params.message);
    this.name = "ApiError";
    this.status = params.status;
    this.code = params.code ?? params.status;
    this.path = params.path;
    this.errors = params.errors;
    this.raw = params.raw;
  }
}

export interface ApiRequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  /** Skip attaching Authorization header (for public auth endpoints) */
  isPublic?: boolean;
  /** Trả về nội dung tệp thay vì JSON. */
  asBlob?: boolean;
  /** Internal retry guard to prevent infinite refresh loops */
  _retried?: boolean;
}

let refreshPromise: Promise<string | null> | null = null;

async function parseErrorResponse(res: Response): Promise<ApiError> {
  try {
    const data = (await res.json()) as Partial<ErrorResponse>;
    return new ApiError({
      message: data.message || res.statusText || "Đã xảy ra lỗi hệ thống",
      status: data.status ?? res.status,
      code: data.code ?? res.status,
      path: data.path,
      errors: data.errors,
      raw: data as ErrorResponse,
    });
  } catch {
    return new ApiError({
      message: res.statusText || "Không thể kết nối đến máy chủ",
      status: res.status,
      code: res.status,
    });
  }
}

/**
 * Single-flight refresh lock per AUTH_FRONTEND_GUIDE.md:
 * Concurrent 401 responses await one shared /auth/refresh call so the rotated
 * refreshToken is never reused twice (which would revoke the entire session family).
 */
export async function refreshAccessTokenSingleFlight(): Promise<string | null> {
  if (refreshPromise) {
    return refreshPromise;
  }

  const { refreshToken, setSession, clearSession } = useAuthStore.getState();
  if (!refreshToken) {
    clearSession();
    return null;
  }

  refreshPromise = (async () => {
    try {
      const res = await fetch(`${APP_CONFIG.apiBaseUrl}/auth/refresh`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Accept: "application/json",
        },
        body: JSON.stringify({ refreshToken }),
      });

      if (!res.ok) {
        clearSession();
        return null;
      }

      const data = (await res.json()) as AuthResponse;
      setSession(data);
      return data.accessToken;
    } catch {
      return null;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

export async function apiRequest<T>(
  endpoint: string,
  options: ApiRequestOptions = {},
): Promise<T> {
  const { body, headers, isPublic = false, asBlob = false, _retried = false, ...rest } = options;

  const url = endpoint.startsWith("http")
    ? endpoint
    : `${APP_CONFIG.apiBaseUrl}${endpoint.startsWith("/") ? "" : "/"}${endpoint}`;

  const requestHeaders = new Headers(headers);
  if (!requestHeaders.has("Accept")) {
    requestHeaders.set("Accept", "application/json");
  }

  let serializedBody: BodyInit | undefined;
  if (body instanceof FormData) {
    serializedBody = body;
  } else if (body !== undefined) {
    if (!requestHeaders.has("Content-Type")) {
      requestHeaders.set("Content-Type", "application/json");
    }
    serializedBody = JSON.stringify(body);
  }

  if (!isPublic) {
    let token = useAuthStore.getState().accessToken;
    const { expiresAt, refreshToken } = useAuthStore.getState();

    // Proactively refresh if token is missing or within 10s of expiry
    if (
      (!token || (expiresAt && Date.now() >= expiresAt - 10_000)) &&
      refreshToken
    ) {
      token = await refreshAccessTokenSingleFlight();
    }

    if (token) {
      requestHeaders.set("Authorization", `Bearer ${token}`);
    }
  }

  const response = await fetch(url, {
    ...rest,
    headers: requestHeaders,
    body: serializedBody,
  });

  if (response.status === 401 && !isPublic && !_retried) {
    const newAccessToken = await refreshAccessTokenSingleFlight();
    if (newAccessToken) {
      return apiRequest<T>(endpoint, {
        ...options,
        _retried: true,
      });
    }
  }

  if (!response.ok) {
    throw await parseErrorResponse(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (asBlob ? await response.blob() : await response.json()) as T;
}
