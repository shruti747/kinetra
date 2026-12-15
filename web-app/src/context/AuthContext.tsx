import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import {
  authService,
  normalizeAxiosError,
  registerUnauthorizedCallback,
} from '../services';
import type { UserProfile } from '../types/api';
import { useAppStore } from '../hooks/useAppStore';
import {
  clearAuthSession,
  getStoredAuthToken,
  getStoredExpiresAt,
  getStoredUser,
  isSessionExpired,
  persistAuthSession,
} from '../utils/storage';

export type AuthSessionState = 'checking' | 'unauthenticated' | 'authenticated';

interface AuthContextValue {
  sessionState: AuthSessionState;
  user: UserProfile | null;
  tokenExpiresAt: string | null;
  authNotice: string | null;
  offlineContinuity: boolean;
  isSigningOut: boolean;
  isRevalidating: boolean;
  signIn: (email: string, password: string) => Promise<void>;
  signUp: (name: string, email: string, password: string) => Promise<void>;
  signInWithGoogle: (idToken: string) => Promise<void>;
  signOut: () => Promise<void>;
  revalidateSession: () => Promise<boolean>;
  updateUserProfileState: (updated: UserProfile) => void;
  clearAuthNotice: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

const COLD_BOOT_SPLASH_MS = 450;
const SESSION_VALIDATE_TIMEOUT_MS = 4000;

export function AuthProvider({ children }: { children: ReactNode }) {
  const { syncAppearanceForUser, resetAppearanceOnLogout, enqueueToast } =
    useAppStore();

  const [sessionState, setSessionState] = useState<AuthSessionState>('checking');
  const [user, setUser] = useState<UserProfile | null>(null);
  const [tokenExpiresAt, setTokenExpiresAt] = useState<string | null>(null);
  const [authNotice, setAuthNotice] = useState<string | null>(null);
  const [offlineContinuity, setOfflineContinuity] = useState(false);
  const [isSigningOut, setIsSigningOut] = useState(false);
  const [isRevalidating, setIsRevalidating] = useState(false);

  const resetToUnauthenticated = useCallback(
    (notice: string | null) => {
      clearAuthSession();
      resetAppearanceOnLogout();
      setUser(null);
      setTokenExpiresAt(null);
      setOfflineContinuity(false);
      setAuthNotice(notice);
      setSessionState('unauthenticated');
    },
    [resetAppearanceOnLogout],
  );

  useEffect(() => {
    registerUnauthorizedCallback((reason) => {
      resetToUnauthenticated(
        reason || 'Your session expired or was revoked. Please sign in again.',
      );
    });
    return () => registerUnauthorizedCallback(null);
  }, [resetToUnauthenticated]);

  useEffect(() => {
    let cancelled = false;
    const minDelay = new Promise<void>((resolve) => {
      window.setTimeout(resolve, COLD_BOOT_SPLASH_MS);
    });

    async function bootstrapSession() {
      const token = getStoredAuthToken();
      const storedUser = getStoredUser();
      const storedExpires = getStoredExpiresAt();

      if (!token) {
        await minDelay;
        if (!cancelled) resetToUnauthenticated(null);
        return;
      }

      if (isSessionExpired(storedExpires)) {
        await minDelay;
        if (!cancelled) {
          resetToUnauthenticated('Your saved session expired. Please sign in again.');
        }
        return;
      }

      const controller = new AbortController();
      const timer = window.setTimeout(
        () => controller.abort(),
        SESSION_VALIDATE_TIMEOUT_MS,
      );

      try {
        const [res] = await Promise.all([
          authService.validateSession(controller.signal),
          minDelay,
        ]);
        if (cancelled) return;

        if (res.success && res.user) {
          persistAuthSession(token, storedExpires, res.user);
          setUser(res.user);
          setTokenExpiresAt(storedExpires);
          setOfflineContinuity(false);
          setAuthNotice(null);
          setSessionState('authenticated');
          void syncAppearanceForUser(res.user.id);
        } else {
          resetToUnauthenticated('Session could not be verified. Please sign in.');
        }
      } catch (err) {
        await minDelay;
        if (cancelled) return;
        const normalized = normalizeAxiosError(err);

        if (normalized.isUnauthorized) {
          resetToUnauthenticated(
            normalized.message || 'Your session expired. Please sign in again.',
          );
          return;
        }

        if (storedUser) {
          setUser(storedUser);
          setTokenExpiresAt(storedExpires);
          setOfflineContinuity(true);
          setSessionState('authenticated');
        } else {
          resetToUnauthenticated(
            'Unable to reach server for session verification. Please sign in.',
          );
        }
      } finally {
        window.clearTimeout(timer);
      }
    }

    void bootstrapSession();
    return () => {
      cancelled = true;
    };
  }, [resetToUnauthenticated, syncAppearanceForUser]);

  const signIn = useCallback(
    async (email: string, password: string) => {
      const res = await authService.login({ email, password });
      if (!res.success || !res.token || !res.user) {
        throw new Error(res.message ?? 'Sign in failed. Verify your credentials.');
      }
      persistAuthSession(res.token, res.expires_at, res.user);
      setUser(res.user);
      setTokenExpiresAt(res.expires_at ?? null);
      setOfflineContinuity(false);
      setAuthNotice(null);
      setSessionState('authenticated');
      void syncAppearanceForUser(res.user.id);
      enqueueToast({
        tone: 'success',
        title: `Welcome back, ${res.user.name}`,
        description: 'Session verified with KINETRA backend.',
      });
    },
    [enqueueToast, syncAppearanceForUser],
  );

  const signUp = useCallback(
    async (name: string, email: string, password: string) => {
      const res = await authService.register({ name, email, password });
      if (!res.success || !res.token || !res.user) {
        throw new Error(res.message ?? 'Registration failed. Please retry.');
      }
      persistAuthSession(res.token, res.expires_at, res.user);
      setUser(res.user);
      setTokenExpiresAt(res.expires_at ?? null);
      setOfflineContinuity(false);
      setAuthNotice(null);
      setSessionState('authenticated');
      void syncAppearanceForUser(res.user.id);
      enqueueToast({
        tone: 'success',
        title: 'Account created',
        description: `Signed in as ${res.user.name}.`,
      });
    },
    [enqueueToast, syncAppearanceForUser],
  );

  const signInWithGoogle = useCallback(
    async (idToken: string) => {
      const res = await authService.loginWithGoogle({ id_token: idToken });
      if (!res.success || !res.token || !res.user) {
        throw new Error(
          res.message ?? 'Google sign-in failed. Please try again.',
        );
      }
      persistAuthSession(res.token, res.expires_at, res.user);
      setUser(res.user);
      setTokenExpiresAt(res.expires_at ?? null);
      setOfflineContinuity(false);
      setAuthNotice(null);
      setSessionState('authenticated');
      void syncAppearanceForUser(res.user.id);
      enqueueToast({
        tone: 'success',
        title: res.is_new_user
          ? 'Account created with Google'
          : `Welcome back, ${res.user.name}`,
        description: 'Session verified with KINETRA backend.',
      });
    },
    [enqueueToast, syncAppearanceForUser],
  );

  const signOut = useCallback(async () => {
    setIsSigningOut(true);
    try {
      await authService.logout().catch(() => undefined);
    } finally {
      resetToUnauthenticated(null);
      setIsSigningOut(false);
      enqueueToast({
        tone: 'info',
        title: 'Signed out',
        description: 'Your session token has been cleared.',
      });
    }
  }, [enqueueToast, resetToUnauthenticated]);

  const revalidateSession = useCallback(async (): Promise<boolean> => {
    const token = getStoredAuthToken();
    const expires = getStoredExpiresAt();
    if (!token) {
      resetToUnauthenticated('No active session token.');
      return false;
    }

    setIsRevalidating(true);
    try {
      const res = await authService.validateSession();
      if (res.success && res.user) {
        persistAuthSession(token, expires, res.user);
        setUser(res.user);
        setOfflineContinuity(false);
        return true;
      }
      resetToUnauthenticated('Session invalid. Please sign in again.');
      return false;
    } catch (err) {
      const normalized = normalizeAxiosError(err);
      if (normalized.isUnauthorized) {
        resetToUnauthenticated(normalized.message);
        return false;
      }
      setOfflineContinuity(true);
      return false;
    } finally {
      setIsRevalidating(false);
    }
  }, [resetToUnauthenticated]);

  const updateUserProfileState = useCallback((updated: UserProfile) => {
    const token = getStoredAuthToken();
    const expires = getStoredExpiresAt();
    if (token) {
      persistAuthSession(token, expires, updated);
    }
    setUser(updated);
  }, []);

  const clearAuthNotice = useCallback(() => setAuthNotice(null), []);

  const value = useMemo<AuthContextValue>(
    () => ({
      sessionState,
      user,
      tokenExpiresAt,
      authNotice,
      offlineContinuity,
      isSigningOut,
      isRevalidating,
      signIn,
      signUp,
      signInWithGoogle,
      signOut,
      revalidateSession,
      updateUserProfileState,
      clearAuthNotice,
    }),
    [
      sessionState,
      user,
      tokenExpiresAt,
      authNotice,
      offlineContinuity,
      isSigningOut,
      isRevalidating,
      signIn,
      signUp,
      signInWithGoogle,
      signOut,
      revalidateSession,
      updateUserProfileState,
      clearAuthNotice,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider.');
  }
  return ctx;
}
