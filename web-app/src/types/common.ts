export type ThemeMode = 'LIGHT' | 'DARK' | 'SYSTEM';

export type AccentPaletteId =
  | 'KINETRA_MAROON'
  | 'OBSIDIAN_CRIMSON'
  | 'DEEP_WINE'
  | 'ELECTRIC_CYAN'
  | 'OCEAN_BREEZE'
  | 'FRESH_MINT'
  | 'SUNSET_GLOW'
  | 'ATHLETIC_RED'
  | 'ATHLETIC_PURPLE';

export type VisualStyleId =
  | 'CLEAN_MINIMAL'
  | 'ROUNDED_SOFT'
  | 'ENERGETIC_VIBRANT';

export interface AppearanceSettings {
  themeMode: ThemeMode;
  accentColor: AccentPaletteId;
  visualStyle: VisualStyleId;
}

export type WorkspaceRole = 'athlete' | 'organizer';

export type ToastTone = 'success' | 'error' | 'warning' | 'info';

export interface ToastItem {
  id: string;
  title: string;
  description?: string;
  tone: ToastTone;
  durationMs?: number;
}

export interface EnvConfig {
  appName: string;
  apiBaseUrl: string;
  googleClientId: string;
  mode: string;
  isDev: boolean;
}

export interface DirectoryEntry {
  folder: string;
  purpose: string;
  exampleFile: string;
}

export type BackendSupportStatus = 'verified' | 'simulated' | 'design-system';

export interface RouteScreenMeta {
  path: string;
  title: string;
  eyebrow: string;
  description: string;
  role: 'public' | 'athlete' | 'organizer';
  backendStatus: BackendSupportStatus;
  endpoints?: string[];
}
