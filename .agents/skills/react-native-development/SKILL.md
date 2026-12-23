
---
name: react-native-development
description: Develop and maintain React Native applications using TypeScript, reusable components, clean architecture, and established project conventions. Use when creating features, modifying screens, fixing bugs, refactoring, or building UI.
---

# React Native Development Skill


## 1. General Development Rules

- Use TypeScript.
- Prefer functional components and React hooks.
- Write reusable and maintainable code.
- Follow the existing project architecture.
- Do not introduce unnecessary dependencies.
- Do not duplicate existing functionality.
- Do not make assumptions about existing implementations.
- Inspect relevant files before modifying code.

## 2. Component Standards

- Keep components small and reusable.
- Use meaningful component and variable names.
- Define interfaces or types for component props.
- Avoid unnecessary useEffect hooks.
- Avoid unnecessary state updates.
- Use useMemo and useCallback only when beneficial.
- Keep business logic separate from UI components.

## 3. Styling Standards

- Keep styles in separate style files.
- Avoid inline styles.
- Use reusable design tokens.
- Maintain consistent spacing and typography.
- Support different screen sizes.
- Follow existing design conventions.
- The app uses React Native Paper. Read colours and fonts from the Paper theme via `useAppTheme()` (from `src/theme`), never raw hex values or hand-set font families.
- Style files should be theme-aware, for example a `makeStyles(theme)` factory used with `useMemo`, so they follow light and dark mode.

## 4. UI Development

For any UI work (new screens, restyling, theming, dark mode, fonts, layout), read these skills first and follow them:

- `rn-theme-and-typography`: Paper theme, token mapping, dark mode, fonts, contrast.
- `rn-screen-ui-rules`: layout, back vs close navigation, touch targets, accessibility, simplicity.

When a design reference exists, open the matching screen before building and match its layout, spacing and copy. If no reference exists for a screen, say so and propose a layout that follows the same rules.

Build UI in this order: theme and fonts, shared components (buttons, cards, list rows, sheet, header with back arrow), then screens. Reuse shared components instead of repeating markup.

## 5. TypeScript Standards

- Avoid using any.
- Define proper interfaces and types.
- Avoid unnecessary type assertions.
- Handle nullable values safely.
- Use strict typing for API responses.

## 6. Performance

- Optimize FlatList rendering.
- Avoid unnecessary component re-renders.
- Use stable keys.
- Optimize image loading.
- Clean up subscriptions and event listeners.
- Avoid memory leaks.

## 7. Implementation Process

Before implementing a feature:

1. Inspect the existing project structure.
2. Identify reusable components.
3. Understand existing architecture.
4. Identify dependencies and existing libraries.
5. Propose the implementation approach.
6. Implement the feature.
7. Run relevant tests and type checks.
8. Summarize modified files and potential issues.

For UI work, also check the result in light and dark mode and at font scale 1.3 before reporting it done.

## 8. Important Restrictions

- Do not rewrite existing architecture without approval.
- Do not change unrelated files.
- Do not install dependencies without explaining why.
- Do not remove existing functionality.
- Do not claim that tests pass unless they were executed.
- Do not claim the UI looks correct unless it was actually run or viewed.