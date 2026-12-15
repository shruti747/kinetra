import type {
  AccentPaletteId,
  AppearanceSettings,
  ThemeMode,
  VisualStyleId,
} from '../types/common';

export interface ThemeModeSpec {
  id: ThemeMode;
  label: string;
  description: string;
}

export interface VisualStyleSpec {
  id: VisualStyleId;
  label: string;
  description: string;
  cardRadiusPx: number;
  buttonRadiusPx: number;
  chipRadiusPx: number;
}

export interface AccentPaletteSpec {
  id: AccentPaletteId;
  displayName: string;
  tagline: string;
  primaryLight: string;
  secondaryLight: string;
  primaryDark: string;
  secondaryDark: string;
  onPrimaryLight: string;
  onPrimaryDark: string;
  tintLight: string;
  tintDark: string;
  swatches: [string, string, string];
}

export interface SurfacePalette {
  bg: string;
  surface: string;
  card: string;
  elevated: string;
  navBg: string;
  inputBg: string;
  border: string;
  borderSubtle: string;
  textPrimary: string;
  textSecondary: string;
  textGray: string;
  textMuted: string;
  green: string;
  amber: string;
  red: string;
  shadowCard: string;
  shadowElevated: string;
}

export const DEFAULT_APPEARANCE: AppearanceSettings = {
  themeMode: 'DARK',
  accentColor: 'KINETRA_MAROON',
  visualStyle: 'CLEAN_MINIMAL',
};

export const THEME_MODES: ThemeModeSpec[] = [
  { id: 'LIGHT', label: 'Light Mode', description: 'Crisp off-white canvas' },
  { id: 'DARK', label: 'Dark Mode', description: 'Matte black & charcoal' },
  { id: 'SYSTEM', label: 'System Default', description: 'Follows OS preference' },
];

export const VISUAL_STYLES: VisualStyleSpec[] = [
  {
    id: 'CLEAN_MINIMAL',
    label: 'Clean & Minimal',
    description: 'Crisp geometry & hairline borders',
    cardRadiusPx: 16,
    buttonRadiusPx: 26,
    chipRadiusPx: 12,
  },
  {
    id: 'ROUNDED_SOFT',
    label: 'Rounded & Soft',
    description: 'Smooth corners & gentle depth',
    cardRadiusPx: 20,
    buttonRadiusPx: 28,
    chipRadiusPx: 16,
  },
  {
    id: 'ENERGETIC_VIBRANT',
    label: 'Bold & Sporty',
    description: 'Tight athletic geometry',
    cardRadiusPx: 14,
    buttonRadiusPx: 22,
    chipRadiusPx: 10,
  },
];

export const ACCENT_PALETTES: AccentPaletteSpec[] = [
  {
    id: 'KINETRA_MAROON',
    displayName: 'KINETRA Maroon',
    tagline: 'Official deep wine & blush',
    primaryLight: '#85002B',
    secondaryLight: '#26000D',
    primaryDark: '#85002B',
    secondaryDark: '#D8799D',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#FFFFFF',
    tintLight: '#FFF0F4',
    tintDark: '#26000D',
    swatches: ['#85002B', '#26000D', '#D8799D'],
  },
  {
    id: 'OBSIDIAN_CRIMSON',
    displayName: 'Obsidian Dark',
    tagline: 'Charcoal & deep crimson',
    primaryLight: '#1C1E26',
    secondaryLight: '#85002B',
    primaryDark: '#85002B',
    secondaryDark: '#E07A90',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#FFFFFF',
    tintLight: '#F4F4F6',
    tintDark: '#1C1E26',
    swatches: ['#1C1E26', '#2A2D38', '#85002B'],
  },
  {
    id: 'DEEP_WINE',
    displayName: 'Deep Wine',
    tagline: 'Rich burgundy & matte maroon',
    primaryLight: '#5E0017',
    secondaryLight: '#85002B',
    primaryDark: '#85002B',
    secondaryDark: '#D65A75',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#FFFFFF',
    tintLight: '#FFF0F4',
    tintDark: '#26000D',
    swatches: ['#5E0017', '#85002B', '#26000D'],
  },
  {
    id: 'ELECTRIC_CYAN',
    displayName: 'Electric Cyan',
    tagline: 'Precision athletic cyan',
    primaryLight: '#0096B4',
    secondaryLight: '#0077B6',
    primaryDark: '#00E5FF',
    secondaryDark: '#00B4D8',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#0A0A0A',
    tintLight: '#E8F8FA',
    tintDark: '#04141E',
    swatches: ['#00E5FF', '#0096B4', '#0077B6'],
  },
  {
    id: 'OCEAN_BREEZE',
    displayName: 'Ocean Breeze',
    tagline: 'Deep azure & slate blue',
    primaryLight: '#0284C7',
    secondaryLight: '#0369A1',
    primaryDark: '#38BDF8',
    secondaryDark: '#0284C7',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#0A0A0A',
    tintLight: '#EBF6FD',
    tintDark: '#04111E',
    swatches: ['#0284C7', '#38BDF8', '#0C4A6E'],
  },
  {
    id: 'FRESH_MINT',
    displayName: 'Fresh Mint',
    tagline: 'Endurance emerald & mint',
    primaryLight: '#1B5E3F',
    secondaryLight: '#059669',
    primaryDark: '#10B981',
    secondaryDark: '#34D399',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#0A0A0A',
    tintLight: '#EDF7F2',
    tintDark: '#04140D',
    swatches: ['#10B981', '#1B5E3F', '#34D399'],
  },
  {
    id: 'SUNSET_GLOW',
    displayName: 'Sunset Glow',
    tagline: 'Warm bronze & amber',
    primaryLight: '#C2410C',
    secondaryLight: '#9A3412',
    primaryDark: '#FF6B00',
    secondaryDark: '#FBBF24',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#0A0A0A',
    tintLight: '#FFF4EC',
    tintDark: '#140A06',
    swatches: ['#FF6B00', '#C2410C', '#FBBF24'],
  },
  {
    id: 'ATHLETIC_RED',
    displayName: 'Athletic Red',
    tagline: 'Race-day racing crimson',
    primaryLight: '#B91C1C',
    secondaryLight: '#991B1B',
    primaryDark: '#EF4444',
    secondaryDark: '#F87171',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#FFFFFF',
    tintLight: '#FEF2F2',
    tintDark: '#240A0A',
    swatches: ['#EF4444', '#B91C1C', '#F87171'],
  },
  {
    id: 'ATHLETIC_PURPLE',
    displayName: 'Neon Purple',
    tagline: 'High-contrast violet',
    primaryLight: '#6D28D9',
    secondaryLight: '#5B21B6',
    primaryDark: '#8B5CF6',
    secondaryDark: '#A78BFA',
    onPrimaryLight: '#FFFFFF',
    onPrimaryDark: '#FFFFFF',
    tintLight: '#F5F3FF',
    tintDark: '#180A28',
    swatches: ['#8B5CF6', '#6D28D9', '#A78BFA'],
  },
];

export const LIGHT_SURFACES: SurfacePalette = {
  bg: '#FFF8FA',
  surface: '#FFFFFF',
  card: '#FFFFFF',
  elevated: '#FFF2F5',
  navBg: '#FFFFFF',
  inputBg: '#FFFDFD',
  border: '#F2E6E9',
  borderSubtle: '#F9EEF1',
  textPrimary: '#111111',
  textSecondary: '#222222',
  textGray: '#777777',
  textMuted: '#8E8E93',
  green: '#1F7A4C',
  amber: '#B4690E',
  red: '#B91C1C',
  shadowCard: '0 1px 3px rgba(17, 17, 17, 0.04), 0 6px 20px rgba(38, 0, 13, 0.04)',
  shadowElevated: '0 12px 32px rgba(17, 17, 17, 0.12)',
};

export const DARK_SURFACES: SurfacePalette = {
  bg: '#0F1015',
  surface: '#14151C',
  card: '#1C1C25',
  elevated: '#232430',
  navBg: '#12131A',
  inputBg: '#161720',
  border: '#2B2835',
  borderSubtle: '#211F2A',
  textPrimary: '#FFFFFF',
  textSecondary: '#EDE6EC',
  textGray: '#B7ADB6',
  textMuted: '#8B818B',
  green: '#2EA067',
  amber: '#D98B2B',
  red: '#DC4C4C',
  shadowCard: '0 2px 8px rgba(0, 0, 0, 0.28), 0 10px 28px rgba(15, 0, 8, 0.24)',
  shadowElevated: '0 16px 36px rgba(0, 0, 0, 0.45)',
};

export function getAccentPalette(id: AccentPaletteId): AccentPaletteSpec {
  return ACCENT_PALETTES.find((p) => p.id === id) ?? ACCENT_PALETTES[0];
}

export function getVisualStyle(id: VisualStyleId): VisualStyleSpec {
  return VISUAL_STYLES.find((v) => v.id === id) ?? VISUAL_STYLES[0];
}

export function hexToRgbTriplet(hex: string): string {
  const clean = hex.replace('#', '');
  const full =
    clean.length === 3
      ? clean
          .split('')
          .map((c) => c + c)
          .join('')
      : clean;
  const num = Number.parseInt(full, 16);
  if (Number.isNaN(num)) return '133 0 43';
  const r = (num >> 16) & 255;
  const g = (num >> 8) & 255;
  const b = num & 255;
  return `${r} ${g} ${b}`;
}
