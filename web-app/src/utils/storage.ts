import type { UserProfile } from '../types/api';

export const STORAGE_KEYS = {
  AUTH_TOKEN: 'kinetra_auth_token',
  AUTH_EXPIRES_AT: 'kinetra_auth_expires_at',
  AUTH_USER: 'kinetra_auth_user',
  DEVICE_INSTANCE_ID: 'kinetra_device_instance_id',
  THEME_MODE: 'kinetra_theme_mode',
  ACCENT_COLOR: 'kinetra_accent_color',
  VISUAL_STYLE: 'kinetra_visual_style',
  SIDEBAR_COLLAPSED: 'kinetra_sidebar_collapsed',
  WORKSPACE_ROLE: 'kinetra_workspace_role',
} as const;

export function getStoredAuthToken(): string | null {
  try {
    const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN);
    return token && token.trim().length > 0 ? token : null;
  } catch {
    return null;
  }
}

export function getStoredExpiresAt(): string | null {
  try {
    return localStorage.getItem(STORAGE_KEYS.AUTH_EXPIRES_AT);
  } catch {
    return null;
  }
}

export function getStoredUser(): UserProfile | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.AUTH_USER);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as UserProfile;
    return parsed && typeof parsed.id === 'number' ? parsed : null;
  } catch {
    return null;
  }
}

export function persistAuthSession(
  token: string,
  expiresAt?: string | null,
  user?: UserProfile | null,
): void {
  try {
    localStorage.setItem(STORAGE_KEYS.AUTH_TOKEN, token);
    if (expiresAt) {
      localStorage.setItem(STORAGE_KEYS.AUTH_EXPIRES_AT, expiresAt);
    } else {
      localStorage.removeItem(STORAGE_KEYS.AUTH_EXPIRES_AT);
    }
    if (user) {
      localStorage.setItem(STORAGE_KEYS.AUTH_USER, JSON.stringify(user));
    }
  } catch {
    // Ignore restricted storage errors.
  }
}

export function clearAuthSession(): void {
  try {
    localStorage.removeItem(STORAGE_KEYS.AUTH_TOKEN);
    localStorage.removeItem(STORAGE_KEYS.AUTH_EXPIRES_AT);
    localStorage.removeItem(STORAGE_KEYS.AUTH_USER);
  } catch {
    // Ignore restricted storage errors.
  }
}

export function isSessionExpired(expiresAt: string | null): boolean {
  if (!expiresAt) return false;
  const isoCandidate = expiresAt.includes('T')
    ? expiresAt
    : expiresAt.replace(' ', 'T');
  const timestamp = Date.parse(isoCandidate);
  if (Number.isNaN(timestamp)) return false;
  return timestamp <= Date.now();
}

export function getDeviceInstanceId(): string {
  try {
    const existing = localStorage.getItem(STORAGE_KEYS.DEVICE_INSTANCE_ID);
    if (existing && existing.trim().length > 0) {
      return existing;
    }
    const created =
      typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
        ? crypto.randomUUID()
        : `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
    localStorage.setItem(STORAGE_KEYS.DEVICE_INSTANCE_ID, created);
    return created;
  } catch {
    return 'web-ephemeral';
  }
}

export function getDeviceLabel(): string {
  const shortId = getDeviceInstanceId().slice(0, 8);
  const platform =
    typeof navigator !== 'undefined' && navigator.platform
      ? navigator.platform
      : 'Web';
  return `KINETRA Web (${platform}) ${shortId}`.slice(0, 100);
}

export function readStorageValue(key: string): string | null {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}

export function writeStorageValue(key: string, value: string): void {
  try {
    localStorage.setItem(key, value);
  } catch {
    // Ignore restricted storage errors.
  }
}
