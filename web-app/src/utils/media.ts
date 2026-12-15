import { envConfig } from './env';

const ABSOLUTE_OR_INLINE_PATTERN = /^(https?:\/\/|data:|blob:)/i;

/**
 * Derives the backend root base path from VITE_API_BASE_URL (stripping trailing /api).
 * Example: "/kinetra-backend/api" -> "/kinetra-backend"
 */
export function getBackendOriginBase(): string {
  return envConfig.apiBaseUrl.replace(/\/api\/?$/i, '').replace(/\/+$/, '');
}

/**
 * Resolves profile photos and club image URLs returned by PHP/MySQL into browser-loadable URLs.
 * Note: Current PHP endpoints store profile_photo and image_url as strings.
 */
export function resolveMediaUrl(rawPath?: string | null): string | null {
  if (!rawPath) return null;
  const trimmed = rawPath.trim();
  if (!trimmed) return null;

  if (ABSOLUTE_OR_INLINE_PATTERN.test(trimmed)) {
    return trimmed;
  }

  const base = getBackendOriginBase();
  if (trimmed.startsWith('/')) {
    if (base && trimmed.startsWith(base)) {
      return trimmed;
    }
    return base ? `${base}${trimmed}` : trimmed;
  }

  return base ? `${base}/${trimmed}` : `/${trimmed}`;
}
