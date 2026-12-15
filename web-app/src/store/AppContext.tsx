import {
  createContext,
  useCallback,
  useEffect,
  useMemo,
  useReducer,
  useState,
  type ReactNode,
} from 'react';
import { profileService } from '../services/profileService';
import {
  DARK_SURFACES,
  DEFAULT_APPEARANCE,
  getAccentPalette,
  getVisualStyle,
  hexToRgbTriplet,
  LIGHT_SURFACES,
} from '../theme/designTokens';
import type {
  AccentPaletteId,
  AppearanceSettings,
  ThemeMode,
  ToastItem,
  VisualStyleId,
  WorkspaceRole,
} from '../types/common';
import {
  getStoredAuthToken,
  getStoredUser,
  readStorageValue,
  STORAGE_KEYS,
  writeStorageValue,
} from '../utils/storage';

interface AppState {
  appearance: AppearanceSettings;
  sidebarCollapsed: boolean;
  mobileDrawerOpen: boolean;
  workspaceRole: WorkspaceRole;
  toasts: ToastItem[];
}

type AppAction =
  | { type: 'SET_THEME_MODE'; payload: ThemeMode }
  | { type: 'SET_ACCENT_COLOR'; payload: AccentPaletteId }
  | { type: 'SET_VISUAL_STYLE'; payload: VisualStyleId }
  | { type: 'TOGGLE_SIDEBAR' }
  | { type: 'SET_MOBILE_DRAWER'; payload: boolean }
  | { type: 'SET_WORKSPACE_ROLE'; payload: WorkspaceRole }
  | { type: 'ADD_TOAST'; payload: ToastItem }
  | { type: 'REMOVE_TOAST'; payload: string };

export interface AppContextValue {
  state: AppState;
  isDark: boolean;
  setThemeMode: (mode: ThemeMode) => void;
  toggleLightDark: () => void;
  setAccentColor: (palette: AccentPaletteId) => void;
  setVisualStyle: (style: VisualStyleId) => void;
  syncAppearanceForUser: (userId: number) => Promise<void>;
  resetAppearanceOnLogout: () => void;
  toggleSidebar: () => void;
  setMobileDrawerOpen: (open: boolean) => void;
  setWorkspaceRole: (role: WorkspaceRole) => void;
  enqueueToast: (toast: Omit<ToastItem, 'id'>) => string;
  dismissToast: (id: string) => void;
}

function readInitialAppearance(): AppearanceSettings {
  const mode = readStorageValue(STORAGE_KEYS.THEME_MODE);
  const accent = readStorageValue(STORAGE_KEYS.ACCENT_COLOR);
  const style = readStorageValue(STORAGE_KEYS.VISUAL_STYLE);

  return {
    themeMode:
      mode === 'DARK' || mode === 'SYSTEM' || mode === 'LIGHT'
        ? mode
        : DEFAULT_APPEARANCE.themeMode,
    accentColor: (accent as AccentPaletteId) || DEFAULT_APPEARANCE.accentColor,
    visualStyle:
      style === 'ROUNDED_SOFT' ||
      style === 'ENERGETIC_VIBRANT' ||
      style === 'CLEAN_MINIMAL'
        ? style
        : DEFAULT_APPEARANCE.visualStyle,
  };
}

function readInitialRole(): WorkspaceRole {
  return readStorageValue(STORAGE_KEYS.WORKSPACE_ROLE) === 'organizer'
    ? 'organizer'
    : 'athlete';
}

function readInitialSidebarCollapsed(): boolean {
  return readStorageValue(STORAGE_KEYS.SIDEBAR_COLLAPSED) === 'true';
}

function appReducer(state: AppState, action: AppAction): AppState {
  switch (action.type) {
    case 'SET_THEME_MODE':
      return {
        ...state,
        appearance: { ...state.appearance, themeMode: action.payload },
      };
    case 'SET_ACCENT_COLOR':
      return {
        ...state,
        appearance: { ...state.appearance, accentColor: action.payload },
      };
    case 'SET_VISUAL_STYLE':
      return {
        ...state,
        appearance: { ...state.appearance, visualStyle: action.payload },
      };
    case 'TOGGLE_SIDEBAR':
      return { ...state, sidebarCollapsed: !state.sidebarCollapsed };
    case 'SET_MOBILE_DRAWER':
      return { ...state, mobileDrawerOpen: action.payload };
    case 'SET_WORKSPACE_ROLE':
      return { ...state, workspaceRole: action.payload };
    case 'ADD_TOAST':
      return { ...state, toasts: [...state.toasts.slice(-3), action.payload] };
    case 'REMOVE_TOAST':
      return {
        ...state,
        toasts: state.toasts.filter((t) => t.id !== action.payload),
      };
    default:
      return state;
  }
}

function getSystemPrefersDark(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  return window.matchMedia('(prefers-color-scheme: dark)').matches;
}

export const AppContext = createContext<AppContextValue | null>(null);

export function AppProvider({ children }: { children: ReactNode }) {
  const [systemDark, setSystemDark] = useState<boolean>(getSystemPrefersDark);
  const [state, dispatch] = useReducer(appReducer, undefined, () => ({
    appearance: readInitialAppearance(),
    sidebarCollapsed: readInitialSidebarCollapsed(),
    mobileDrawerOpen: false,
    workspaceRole: readInitialRole(),
    toasts: [],
  }));

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return;
    }
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (event: MediaQueryListEvent) => setSystemDark(event.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  const isDark =
    state.appearance.themeMode === 'DARK' ||
    (state.appearance.themeMode === 'SYSTEM' && systemDark);

  useEffect(() => {
    const surface = isDark ? DARK_SURFACES : LIGHT_SURFACES;
    const palette = getAccentPalette(state.appearance.accentColor);
    const style = getVisualStyle(state.appearance.visualStyle);

    const root = document.documentElement;
    if (isDark) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }

    const primary = isDark ? palette.primaryDark : palette.primaryLight;
    const secondary = isDark ? palette.secondaryDark : palette.secondaryLight;
    const onPrimary = isDark ? palette.onPrimaryDark : palette.onPrimaryLight;
    const tint = isDark ? palette.tintDark : palette.tintLight;

    const colorTokens: Record<string, string> = {
      '--k-bg': surface.bg,
      '--k-surface': surface.surface,
      '--k-card': surface.card,
      '--k-elevated': surface.elevated,
      '--k-nav-bg': surface.navBg,
      '--k-input-bg': surface.inputBg,
      '--k-border': surface.border,
      '--k-border-subtle': surface.borderSubtle,
      '--k-text-primary': surface.textPrimary,
      '--k-text-secondary': surface.textSecondary,
      '--k-text-gray': surface.textGray,
      '--k-text-muted': surface.textMuted,
      '--k-green': surface.green,
      '--k-amber': surface.amber,
      '--k-red': surface.red,
      '--k-primary': primary,
      '--k-secondary': secondary,
      '--k-on-primary': onPrimary,
      '--k-tint': tint,
    };

    for (const [varName, hex] of Object.entries(colorTokens)) {
      root.style.setProperty(`${varName}-rgb`, hexToRgbTriplet(hex));
    }

    root.style.setProperty('--k-radius-card', `${style.cardRadiusPx}px`);
    root.style.setProperty('--k-radius-button', `${style.buttonRadiusPx}px`);
    root.style.setProperty('--k-radius-chip', `${style.chipRadiusPx}px`);
    root.style.setProperty('--k-shadow-card', surface.shadowCard);
    root.style.setProperty('--k-shadow-elevated', surface.shadowElevated);

    writeStorageValue(STORAGE_KEYS.THEME_MODE, state.appearance.themeMode);
    writeStorageValue(STORAGE_KEYS.ACCENT_COLOR, state.appearance.accentColor);
    writeStorageValue(STORAGE_KEYS.VISUAL_STYLE, state.appearance.visualStyle);
  }, [isDark, state.appearance]);

  useEffect(() => {
    writeStorageValue(STORAGE_KEYS.SIDEBAR_COLLAPSED, String(state.sidebarCollapsed));
  }, [state.sidebarCollapsed]);

  useEffect(() => {
    writeStorageValue(STORAGE_KEYS.WORKSPACE_ROLE, state.workspaceRole);
  }, [state.workspaceRole]);

  const syncAppearanceToServer = useCallback((next: AppearanceSettings) => {
    const token = getStoredAuthToken();
    const user = getStoredUser();
    if (!token || !user?.id) return;

    void profileService
      .updateAppearance({
        user_id: user.id,
        theme_mode: next.themeMode,
        accent_color: next.accentColor,
        visual_style: next.visualStyle,
        theme_palette: next.accentColor,
      })
      .catch(() => undefined);
  }, []);

  const setThemeMode = useCallback(
    (mode: ThemeMode) => {
      dispatch({ type: 'SET_THEME_MODE', payload: mode });
      syncAppearanceToServer({ ...state.appearance, themeMode: mode });
    },
    [state.appearance, syncAppearanceToServer],
  );

  const toggleLightDark = useCallback(() => {
    const nextMode: ThemeMode = isDark ? 'LIGHT' : 'DARK';
    dispatch({
      type: 'SET_THEME_MODE',
      payload: nextMode,
    });
    syncAppearanceToServer({ ...state.appearance, themeMode: nextMode });
  }, [isDark, state.appearance, syncAppearanceToServer]);

  const setAccentColor = useCallback(
    (palette: AccentPaletteId) => {
      dispatch({ type: 'SET_ACCENT_COLOR', payload: palette });
      syncAppearanceToServer({ ...state.appearance, accentColor: palette });
    },
    [state.appearance, syncAppearanceToServer],
  );

  const setVisualStyle = useCallback(
    (style: VisualStyleId) => {
      dispatch({ type: 'SET_VISUAL_STYLE', payload: style });
      syncAppearanceToServer({ ...state.appearance, visualStyle: style });
    },
    [state.appearance, syncAppearanceToServer],
  );

  const syncAppearanceForUser = useCallback(async (userId: number) => {
    if (!getStoredAuthToken()) return;
    try {
      const res = await profileService.getAppearance(userId);
      if (!res.success || !res.appearance) return;
      const rawMode = (res.appearance.theme_mode ?? '').toUpperCase();
      const rawAccent = (
        res.appearance.accent_color ||
        res.appearance.theme_palette ||
        ''
      ).toUpperCase();
      const rawStyle = (res.appearance.visual_style ?? '').toUpperCase();

      if (rawMode === 'LIGHT' || rawMode === 'DARK' || rawMode === 'SYSTEM') {
        dispatch({ type: 'SET_THEME_MODE', payload: rawMode });
      }
      if (rawAccent) {
        const mappedAccent: Record<string, AccentPaletteId> = {
          FOREST_ENDURANCE: 'FRESH_MINT',
          WARM_BRONZE: 'SUNSET_GLOW',
          MIDNIGHT_ATHLETIC: 'KINETRA_MAROON',
        };
        const candidate = mappedAccent[rawAccent] ?? (rawAccent as AccentPaletteId);
        if (getAccentPalette(candidate).id === candidate) {
          dispatch({ type: 'SET_ACCENT_COLOR', payload: candidate });
        }
      }
      if (rawStyle) {
        const mappedStyle: Record<string, VisualStyleId> = {
          MINIMALIST: 'CLEAN_MINIMAL',
          GLASSMORPHISM: 'ROUNDED_SOFT',
          MODERN_ATHLETIC: 'ENERGETIC_VIBRANT',
          HIGH_CONTRAST: 'ENERGETIC_VIBRANT',
        };
        const candidateStyle = mappedStyle[rawStyle] ?? (rawStyle as VisualStyleId);
        if (
          candidateStyle === 'CLEAN_MINIMAL' ||
          candidateStyle === 'ROUNDED_SOFT' ||
          candidateStyle === 'ENERGETIC_VIBRANT'
        ) {
          dispatch({ type: 'SET_VISUAL_STYLE', payload: candidateStyle });
        }
      }
    } catch {
      // Keep local appearance if backend sync fails.
    }
  }, []);

  const resetAppearanceOnLogout = useCallback(() => {
    dispatch({ type: 'SET_THEME_MODE', payload: DEFAULT_APPEARANCE.themeMode });
    dispatch({ type: 'SET_ACCENT_COLOR', payload: DEFAULT_APPEARANCE.accentColor });
    dispatch({ type: 'SET_VISUAL_STYLE', payload: DEFAULT_APPEARANCE.visualStyle });
  }, []);

  const toggleSidebar = useCallback(() => {
    dispatch({ type: 'TOGGLE_SIDEBAR' });
  }, []);

  const setMobileDrawerOpen = useCallback((open: boolean) => {
    dispatch({ type: 'SET_MOBILE_DRAWER', payload: open });
  }, []);

  const setWorkspaceRole = useCallback((role: WorkspaceRole) => {
    dispatch({ type: 'SET_WORKSPACE_ROLE', payload: role });
  }, []);

  const dismissToast = useCallback((id: string) => {
    dispatch({ type: 'REMOVE_TOAST', payload: id });
  }, []);

  const enqueueToast = useCallback((toast: Omit<ToastItem, 'id'>): string => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
    dispatch({ type: 'ADD_TOAST', payload: { ...toast, id } });
    return id;
  }, []);

  const value = useMemo<AppContextValue>(
    () => ({
      state,
      isDark,
      setThemeMode,
      toggleLightDark,
      setAccentColor,
      setVisualStyle,
      syncAppearanceForUser,
      resetAppearanceOnLogout,
      toggleSidebar,
      setMobileDrawerOpen,
      setWorkspaceRole,
      enqueueToast,
      dismissToast,
    }),
    [
      state,
      isDark,
      setThemeMode,
      toggleLightDark,
      setAccentColor,
      setVisualStyle,
      syncAppearanceForUser,
      resetAppearanceOnLogout,
      toggleSidebar,
      setMobileDrawerOpen,
      setWorkspaceRole,
      enqueueToast,
      dismissToast,
    ],
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}
