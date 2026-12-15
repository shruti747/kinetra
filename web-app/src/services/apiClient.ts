import axios, {
  AxiosError,
  type AxiosInstance,
  type AxiosRequestConfig,
} from 'axios';
import type { BaseApiResponse, NormalizedApiError } from '../types/api';
import { envConfig } from '../utils/env';
import {
  clearAuthSession,
  getStoredAuthToken,
  getStoredExpiresAt,
  isSessionExpired,
} from '../utils/storage';

declare module 'axios' {
  export interface AxiosRequestConfig {
    skipAuth?: boolean;
    suppressUnauthorized?: boolean;
  }
}

type UnauthorizedHandler = (reason: string) => void;

let onUnauthorizedCallback: UnauthorizedHandler | null = null;

export function registerUnauthorizedCallback(
  callback: UnauthorizedHandler | null,
): void {
  onUnauthorizedCallback = callback;
}

export function normalizeAxiosError(error: unknown): NormalizedApiError {
  if (axios.isAxiosError(error)) {
    const axiosErr = error as AxiosError<BaseApiResponse>;
    const status = axiosErr.response?.status ?? 0;
    const backendMessage = axiosErr.response?.data?.message;
    const isTimeout = axiosErr.code === 'ECONNABORTED';
    const isNetworkError = !axiosErr.response;
    const isUnauthorized = status === 401;

    return {
      status,
      message:
        typeof backendMessage === 'string' && backendMessage.trim().length > 0
          ? backendMessage.trim()
          : isTimeout
            ? 'Request timed out. Please verify network connectivity and retry.'
            : isNetworkError
              ? 'Unable to reach PHP backend API. Verify server status and VITE_API_BASE_URL.'
              : `Request failed with status ${status}.`,
      isNetworkError,
      isUnauthorized,
    };
  }

  if (
    typeof error === 'object' &&
    error !== null &&
    'message' in error &&
    'status' in error &&
    'isUnauthorized' in error
  ) {
    return error as NormalizedApiError;
  }

  return {
    status: 0,
    message: error instanceof Error ? error.message : 'Unexpected client error.',
    isNetworkError: false,
    isUnauthorized: false,
  };
}

/**
 * Centralized Axios client aligned with KINETRA PHP backend (`api_helper.php`):
 * - Uses VITE_API_BASE_URL (/api in dev via Vite proxy, /kinetra-backend/api or HTTPS origin in prod)
 * - Keeps withCredentials=false to remain compatible with `Access-Control-Allow-Origin: *`
 * - Sends both `Authorization: Bearer <token>` and `X-Auth-Token: <token>`
 * - Automatically lets browser set multipart boundary for `FormData` payloads
 */
export const apiClient: AxiosInstance = axios.create({
  baseURL: envConfig.apiBaseUrl,
  timeout: 15000,
  withCredentials: false,
  headers: {
    Accept: 'application/json',
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  if (config.data instanceof FormData && config.headers) {
    delete config.headers['Content-Type'];
  }

  if (!config.skipAuth) {
    const token = getStoredAuthToken();
    const expiresAt = getStoredExpiresAt();

    if (token && isSessionExpired(expiresAt)) {
      clearAuthSession();
      if (onUnauthorizedCallback && !config.suppressUnauthorized) {
        onUnauthorizedCallback('Your saved session has expired. Please sign in again.');
      }
      return Promise.reject({
        status: 401,
        message: 'Session expired. Please sign in again.',
        isNetworkError: false,
        isUnauthorized: true,
      } satisfies NormalizedApiError);
    }

    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
      config.headers['X-Auth-Token'] = token;
    }
  }

  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    const normalized = normalizeAxiosError(error);
    const reqConfig = axios.isAxiosError(error) ? error.config : undefined;

    if (normalized.isUnauthorized && !reqConfig?.suppressUnauthorized) {
      clearAuthSession();
      if (onUnauthorizedCallback) {
        onUnauthorizedCallback(normalized.message);
      }
    }

    return Promise.reject(normalized);
  },
);

/**
 * Helper for multipart/form-data requests.
 * Note: Existing PHP backend endpoints currently expect JSON string URLs for `profile_photo` / `image_url`.
 */
export async function postMultipart<T>(
  url: string,
  formData: FormData,
  config?: AxiosRequestConfig,
): Promise<T> {
  const response = await apiClient.post<T>(url, formData, {
    ...config,
    headers: {
      ...config?.headers,
      'Content-Type': undefined,
    },
  });
  return response.data;
}
