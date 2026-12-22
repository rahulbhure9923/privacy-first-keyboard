import {
  MD3DarkTheme,
  MD3LightTheme,
  configureFonts,
  useTheme,
  type MD3Theme,
} from 'react-native-paper';
import type { MD3TypescaleKey } from 'react-native-paper/lib/typescript/types';

export const FontFamily = {
  regular: 'SourceSerif4-Regular',
  italic: 'SourceSerif4-It',
  extraLight: 'SourceSerif4-ExtraLight',
  extraLightItalic: 'SourceSerif4-ExtraLightIt',
  light: 'SourceSerif4-Light',
  lightItalic: 'SourceSerif4-LightIt',
  semibold: 'SourceSerif4-Semibold',
  semiboldItalic: 'SourceSerif4-SemiboldIt',
  bold: 'SourceSerif4-Bold',
  boldItalic: 'SourceSerif4-BoldIt',
  black: 'SourceSerif4-Black',
  blackItalic: 'SourceSerif4-BlackIt',
} as const;

const regularFont = {
  fontFamily: FontFamily.regular,
  fontWeight: 'normal' as const,
};

const semiboldFont = {
  fontFamily: FontFamily.semibold,
  fontWeight: 'normal' as const,
};

const fontConfig: Partial<Record<MD3TypescaleKey, { fontFamily: string; fontWeight: 'normal' }>> = {
  displayLarge: regularFont,
  displayMedium: regularFont,
  displaySmall: regularFont,
  headlineLarge: regularFont,
  headlineMedium: regularFont,
  headlineSmall: regularFont,
  titleLarge: regularFont,
  titleMedium: semiboldFont,
  titleSmall: semiboldFont,
  labelLarge: semiboldFont,
  labelMedium: semiboldFont,
  labelSmall: semiboldFont,
  bodyLarge: regularFont,
  bodyMedium: regularFont,
  bodySmall: regularFont,
};

const fonts = configureFonts({ config: fontConfig });

export const lightTheme: MD3Theme = {
  ...MD3LightTheme,
  fonts,
  colors: {
    ...MD3LightTheme.colors,
    primary: '#1E40AF',
    onPrimary: '#FFFFFF',
    primaryContainer: '#DBEAFE',
    onPrimaryContainer: '#1E3A8A',
    secondary: '#475569',
    onSecondary: '#FFFFFF',
    secondaryContainer: '#E2E8F0',
    onSecondaryContainer: '#0F172A',
    background: '#F8FAFC',
    onBackground: '#0F172A',
    surface: '#FFFFFF',
    onSurface: '#0F172A',
    surfaceVariant: '#F1F5F9',
    onSurfaceVariant: '#475569',
    outline: '#CBD5E1',
  },
};

export const darkTheme: MD3Theme = {
  ...MD3DarkTheme,
  fonts,
  colors: {
    ...MD3DarkTheme.colors,
    primary: '#93C5FD',
    onPrimary: '#0F172A',
    primaryContainer: '#1E3A8A',
    onPrimaryContainer: '#DBEAFE',
    secondary: '#94A3B8',
    onSecondary: '#0F172A',
    secondaryContainer: '#334155',
    onSecondaryContainer: '#F8FAFC',
    background: '#0B1120',
    onBackground: '#F8FAFC',
    surface: '#111827',
    onSurface: '#F8FAFC',
    surfaceVariant: '#1E293B',
    onSurfaceVariant: '#94A3B8',
    outline: '#334155',
  },
};

export type AppTheme = MD3Theme;
export type ThemeMode = 'system' | 'light' | 'dark';

export function useAppTheme(): AppTheme {
  return useTheme<AppTheme>();
}

export function getTheme(isDark: boolean): AppTheme {
  return isDark ? darkTheme : lightTheme;
}
