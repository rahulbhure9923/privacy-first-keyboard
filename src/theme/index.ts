import {
  MD3DarkTheme,
  MD3LightTheme,
  configureFonts,
  useTheme,
  type MD3Theme,
} from 'react-native-paper';
import type { MD3TypescaleKey } from 'react-native-paper/lib/typescript/types';

/**
 * Names must match the .ttf file names in android/app/src/main/assets/fonts
 * e.g. Inter-Regular.ttf, SpaceGrotesk-Bold.ttf
 */
export const FontFamily = {
  regular: 'Inter-Regular',
  medium: 'Inter-Medium',
  semibold: 'Inter-SemiBold',
  bold: 'Inter-Bold',
  heading: 'SpaceGrotesk-Bold',
} as const;

/** Every color in the design, light mode. */
export const palette = {
  bg: '#F8F5F0',
  surface: '#FFFFFF',
  surfaceAlt: '#F1EAE0',
  border: '#E3DACC', // also the keyboard tray and the menu header
  text: '#241B14',
  muted: '#6B5F55',
  accentText: '#7A4A1D',
  accent: '#B9731F',
  buttonBg: '#2A1E16',
  buttonText: '#FFF8EE',
  successBg: '#E6F0E4',
  successText: '#2F5A36',
  danger: '#B4363A',
} as const;

type TypeStyle = {
  fontFamily: string;
  fontWeight: 'normal';
  fontSize: number;
  lineHeight: number;
  letterSpacing: number;
};

const type = (
  fontFamily: string,
  fontSize: number,
  lineHeight: number,
  letterSpacing = 0,
): TypeStyle => ({
  fontFamily,
  fontWeight: 'normal',
  fontSize,
  lineHeight,
  letterSpacing,
});

const { regular, semibold, medium, heading } = FontFamily;

const fontConfig: Record<MD3TypescaleKey, TypeStyle> = {
  displayLarge: type(heading, 46, 50, -1.6),
  displayMedium: type(heading, 42, 46, -1.4),
  displaySmall: type(heading, 38, 42, -1.3), // app name on the menu
  headlineLarge: type(heading, 34, 38, -1), // setup titles
  headlineMedium: type(heading, 28, 32, -0.8), // page titles
  headlineSmall: type(heading, 26, 30, -0.8), // splash name
  titleLarge: type(semibold, 18, 24),
  titleMedium: type(semibold, 17, 22), // menu rows
  titleSmall: type(semibold, 14, 20), // small section labels
  labelLarge: type(semibold, 17, 22), // buttons
  labelMedium: type(medium, 15, 20),
  labelSmall: type(medium, 14, 18), // "3 on", "Classic"
  bodyLarge: type(regular, 16, 23),
  bodyMedium: type(regular, 15, 22),
  bodySmall: type(regular, 14, 20), // descriptions and notes
};

const fonts = configureFonts({ config: fontConfig });

/** Paper's own colors, plus the ones it has no slot for. */
type ExtraColors = {
  success: string;
  successContainer: string;
  headerBackground: string;
};

export type AppTheme = Omit<MD3Theme, 'colors'> & {
  colors: MD3Theme['colors'] & ExtraColors;
};
export type ThemeMode = 'system' | 'light' | 'dark';

export const lightTheme: AppTheme = {
  ...MD3LightTheme,
  fonts,
  colors: {
    ...MD3LightTheme.colors,
    // Main buttons
    primary: palette.buttonBg,
    onPrimary: palette.buttonText,
    primaryContainer: palette.surfaceAlt,
    onPrimaryContainer: palette.text,
    // Icons, links and values
    secondary: palette.accentText,
    onSecondary: palette.buttonText,
    secondaryContainer: palette.surfaceAlt,
    onSecondaryContainer: palette.accentText,
    // Switches and radio buttons
    tertiary: palette.accent,
    onTertiary: palette.surface,
    tertiaryContainer: palette.surfaceAlt,
    onTertiaryContainer: palette.accentText,
    background: palette.bg,
    onBackground: palette.text,
    surface: palette.surface,
    onSurface: palette.text,
    surfaceVariant: palette.surfaceAlt,
    onSurfaceVariant: palette.muted,
    outline: palette.border,
    outlineVariant: palette.border,
    error: palette.danger,
    onError: palette.surface,
    inverseSurface: palette.buttonBg,
    inverseOnSurface: palette.buttonText,
    inversePrimary: palette.border,
    // Paper tints raised surfaces purple by default, so set them all
    elevation: {
      level0: 'transparent',
      level1: palette.surface,
      level2: palette.surface,
      level3: palette.surface,
      level4: palette.surface,
      level5: palette.surface,
    },
    success: palette.successText,
    successContainer: palette.successBg,
    headerBackground: palette.border,
  },
};

/**
 * Only background, surface, onSurface and tertiary come from the project's
 * dark tokens. The lines marked "proposed" are not designed yet.
 */
export const darkTheme: AppTheme = {
  ...MD3DarkTheme,
  fonts,
  colors: {
    ...MD3DarkTheme.colors,
    primary: '#F4ECE2',
    onPrimary: '#17120E',
    primaryContainer: '#3A2C20', // proposed
    onPrimaryContainer: '#F4ECE2',
    secondary: '#E3B071', // proposed
    onSecondary: '#17120E',
    secondaryContainer: '#3A2C20', // proposed
    onSecondaryContainer: '#E3B071', // proposed
    tertiary: '#C27A26',
    onTertiary: '#17120E',
    tertiaryContainer: '#3A2C20', // proposed
    onTertiaryContainer: '#E3B071', // proposed
    background: '#17120E',
    onBackground: '#F4ECE2',
    surface: '#211A15',
    onSurface: '#F4ECE2',
    surfaceVariant: '#2A1E16',
    onSurfaceVariant: '#B8A999', // proposed
    outline: '#3A2C20', // proposed
    outlineVariant: '#3A2C20', // proposed
    error: '#F2A6A0', // proposed
    onError: '#17120E',
    inverseSurface: '#F4ECE2',
    inverseOnSurface: '#17120E',
    inversePrimary: '#7A4A1D',
    elevation: {
      level0: 'transparent',
      level1: '#211A15',
      level2: '#211A15',
      level3: '#2A1E16',
      level4: '#2A1E16',
      level5: '#2A1E16',
    },
    success: '#A8CFAD', // proposed
    successContainer: '#1F3323', // proposed
    headerBackground: '#2A1E16', // proposed
  },
};

export function useAppTheme(): AppTheme {
  return useTheme<AppTheme>();
}

export function getTheme(isDark: boolean): AppTheme {
  return isDark ? darkTheme : lightTheme;
}

/** The keyboard themes on the Themes page. */
type KeyboardColors = {
  tray: string;
  key: string;
  text: string;
  specialKey: string;
  activeKey: string;
  activeText: string;
};

export type KeyboardTheme = KeyboardColors & {
  /** Path of the background photo, only in the user's own theme. */
  photo?: string;
  /** Photo width divided by its height. */
  photoRatio?: number;
  /** Which part of the photo stays when it is cropped, from 0 to 1. */
  photoPosition?: number;
  /** How solid the keys are over a photo or on glass, from 0 to 1. */
  keyOpacity?: number;
  /** Glass keys over a soft blend of the colors, or over a blurred photo. */
  glass?: boolean;
};

export type KeyboardColorName = keyof KeyboardColors;

export const keyboardThemes = {
  classic: { tray: '#E3DACC', key: '#FFFFFF', text: '#241B14', specialKey: '#F1EAE0', activeKey: '#2A1E16', activeText: '#FFF8EE' },
  paper: { tray: '#F8F5F0', key: '#FFFFFF', text: '#241B14', specialKey: '#E3DACC', activeKey: '#7A4A1D', activeText: '#FFF8EE' },
  amber: { tray: '#B9731F', key: '#FFF8EE', text: '#241B14', specialKey: '#E3DACC', activeKey: '#2A1E16', activeText: '#FFF8EE' },
  cocoa: { tray: '#7A4A1D', key: '#F1EAE0', text: '#241B14', specialKey: '#E3DACC', activeKey: '#2A1E16', activeText: '#FFF8EE' },
  night: { tray: '#17120E', key: '#2A1E16', text: '#F4ECE2', specialKey: '#211A15', activeKey: '#E3DACC', activeText: '#17120E' },
  contrast: { tray: '#241B14', key: '#FFFFFF', text: '#241B14', specialKey: '#E3DACC', activeKey: '#C27A26', activeText: '#17120E' },
  graphite: { tray: '#1E1F22', key: '#35373B', text: '#F1F2F4', specialKey: '#2A2C30', activeKey: '#A8C7FA', activeText: '#10213D' },
  black: { tray: '#000000', key: '#1C1C1C', text: '#FFFFFF', specialKey: '#101010', activeKey: '#FFFFFF', activeText: '#000000' },
  glass: { tray: '#A9C4F5', key: '#FFFFFF', text: '#14192B', specialKey: '#DCE6FA', activeKey: '#5B3FA0', activeText: '#FFFFFF', glass: true, keyOpacity: 0.45 },
} as const satisfies Record<string, KeyboardTheme>;

export type KeyboardThemeName = keyof typeof keyboardThemes;

/** 'system' follows the phone, 'custom' is the user's own theme. */
export type KeyboardThemeChoice = KeyboardThemeName | 'system' | 'custom';

export function themeLabel(choice: KeyboardThemeChoice): string {
  return choice === 'custom'
    ? 'My theme'
    : choice.charAt(0).toUpperCase() + choice.slice(1);
}

/** How bright a color looks, from 0 (black) to 1 (white). */
export function luminance(hex: string): number {
  const [r, g, b] = [1, 3, 5].map(i => {
    const c = parseInt(hex.slice(i, i + 2), 16) / 255;
    return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

/** Lays a see-through color over another one. */
export function mix(over: string, under: string, opacity: number): string {
  const parts = [1, 3, 5].map(i => {
    const [a, b] = [over, under].map(hex => parseInt(hex.slice(i, i + 2), 16));
    return Math.round(a * opacity + b * (1 - opacity))
      .toString(16)
      .padStart(2, '0');
  });
  return `#${parts.join('')}`;
}

/** How strong the highlight color glows behind glass keys. */
export const GLASS_GLOW = 0.45;

/** The bright line around a glass key. */
export function glassRim(text: string): string {
  return luminance(text) > 0.5
    ? 'rgba(255,255,255,0.25)'
    : 'rgba(255,255,255,0.6)';
}

/** The WCAG contrast score of two colors, from 1 to 21. */
export function contrast(a: string, b: string): number {
  const [dark, light] = [luminance(a), luminance(b)].sort((x, y) => x - y);
  return (light + 0.05) / (dark + 0.05);
}
