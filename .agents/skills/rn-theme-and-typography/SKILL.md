---
name: rn-theme-and-typography
description: Use when building or reviewing React Native UI that needs colours, dark mode or fonts with React Native Paper: theme objects, token mapping, font loading, contrast checks.
---

# React Native theme and typography (React Native Paper)

The app uses React Native Paper (MD3) for theming. Apply this to every screen and component so light mode, dark mode and fonts stay consistent.

## Theme setup
- Build `lightTheme` and `darkTheme` from `MD3LightTheme` and `MD3DarkTheme`, spreading the base and overriding `colors` and `fonts`.
- Keep both themes in `src/theme/index.ts`. Light and dark themes must have identical keys.
- Wrap the app in `<PaperProvider theme={theme}>`. Choose the theme from the user's mode: System, Light or Dark. Persist the mode in MMKV.
- Resolve System with `useColorScheme()`. Apply a manual choice with `Appearance.setColorScheme` as well, so native UI follows.
- In components, call `useAppTheme()` from `src/theme` (which wraps `useTheme<AppTheme>()` from `react-native-paper`). Never hardcode hex values, and never import the theme objects directly into components.
- Use `StyleSheet` factories like `makeStyles(theme)` with `useMemo`, so styles update when the theme changes.
- Set the status bar and navigation bar style from the resolved theme.
- Set `android:forceDarkAllowed=false` so Android does not auto-darken the UI.

## Token mapping (design token to Paper key)
- bg: `background`
- surface: `surface`
- surfaceAlt: `surfaceVariant`
- border: `outline` (and `outlineVariant` for hairlines)
- text: `onSurface` (and `onBackground`)
- muted: `onSurfaceVariant`
- accent: `primary`; text on accent: `onPrimary`
- buttonBg / buttonText: `inverseSurface` / `inverseOnSurface`, or custom keys if the contrast is wrong
- danger: `error`; text on it: `onError`
- scrim: `backdrop`
- Keys Paper has no name for (`accentText`, `tagText`, `selectedBg`, `success`, `successBg`, `buttonBg`, `buttonText`, `knob`) go in as extra keys on `colors` via `AppColors` / `AppTheme` in `src/theme/theme.ts`, accessed via `useAppTheme()`.

## Colour values (defaults, replace with the values in the project theme file)
- Light: bg #F8F5F0, surface #FFFFFF, surfaceAlt #F1EAE0, border #E3DACC, text #241B14, muted #6B5F55, accent #B9731F, accentText #7A4A1D, buttonBg #2A1E16, buttonText #FFF8EE, danger #B4363A, scrim rgba(36,27,20,.45).
- Dark: bg #17120E, surface #211A15, surfaceAlt #2B221B, border #3A2F26, text #F4ECE2, muted #B5A798, accent #C27A26, accentText #E3A55B, selectedBg #33281F, buttonBg #F4ECE2, buttonText #1E1610, danger #F08A85, scrim rgba(0,0,0,.6).
- If the project theme file already has colour codes, those win over this list. Read the file first.
- Dark mode is a re-mapped palette, not inverted colours. Keep the warm brown tint. Avoid pure black and pure white.
- Use `accentText` for small amber text. Use `accent` only for fills, toggles and icons.
- Check contrast by computing WCAG ratios: 4.5:1 for body text, 3:1 for large text and UI components. Re-compute when a colour changes.

## Fonts
- Use the bundled **Source Serif 4** static TTFs (`assets/fonts/SourceSerif4-*.ttf`) across the UI: `SourceSerif4-Bold` for display/headline, `SourceSerif4-Semibold` for `displaySmall`, titles, and labels, `SourceSerif4-Regular` for body and default text, and `SourceSerif4-It` / `SourceSerif4-SemiboldIt` / `SourceSerif4-BoldIt` for quotes and italic emphasis.
- Load static TTFs per weight and name each family explicitly (matching the font filename, for example `SourceSerif4-Semibold`), keeping `fontWeight: 'normal'` in typography configs. On Android, `fontWeight` does not select custom weights.
- Use `configureFonts({ config })` in `src/theme/typography.ts` to map each Paper variant (`displayLarge`, `headlineMedium`, `titleLarge`, `bodyMedium`, `labelLarge` and so on) to the appropriate `SourceSerif4-*` family.
- Use `<Text variant="titleLarge">` from Paper instead of setting font families by hand. Do not set `fontFamily` in screen styles (except when a quote or editorial accent explicitly uses `theme.fontFamilies.italic` / `semiboldItalic`).
- Set `maxFontSizeMultiplier={1.3}` on headings and fixed-size UI so large system fonts do not break layouts.
- Only use fonts under the SIL OFL or another licence that allows app embedding.

## Checklist before finishing
1. No raw hex in component files. Colours come from `useAppTheme()`.
2. The screen looks right in light and dark.
3. Contrast ratios pass.
4. Text uses Paper variants, not hand-set font families.
5. Layout survives font scale 1.3.