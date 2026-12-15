import type { EnvConfig } from '../types/common';

const DEFAULT_API_BASE_URL = '/kinetra-backend/api';

const rawApiBase = (import.meta.env.VITE_API_BASE_URL ?? DEFAULT_API_BASE_URL).trim();

export const envConfig: EnvConfig = {
  appName: (import.meta.env.VITE_APP_NAME ?? 'KINETRA Web').trim() || 'KINETRA Web',
  apiBaseUrl: rawApiBase.replace(/\/+$/, '') || DEFAULT_API_BASE_URL,
  googleClientId: (import.meta.env.VITE_GOOGLE_CLIENT_ID ?? '').trim(),
  mode: import.meta.env.MODE,
  isDev: import.meta.env.DEV,
};
