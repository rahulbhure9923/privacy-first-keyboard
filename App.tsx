/**
 * Sample React Native App
 * https://github.com/facebook/react-native
 *
 * @format
 */

import React, { useMemo, useState } from 'react';
import { StatusBar, StyleSheet, useColorScheme, View } from 'react-native';
import {
  Card,
  PaperProvider,
  SegmentedButtons,
  Surface,
  Text,
} from 'react-native-paper';
import {
  SafeAreaProvider,
  useSafeAreaInsets,
} from 'react-native-safe-area-context';
import { getTheme, useAppTheme, type ThemeMode } from './src/theme';

function App() {
  const systemColorScheme = useColorScheme();
  const [themeMode, setThemeMode] = useState<ThemeMode>('system');

  const isDark =
    themeMode === 'system'
      ? systemColorScheme === 'dark'
      : themeMode === 'dark';

  const theme = useMemo(() => getTheme(isDark), [isDark]);

  return (
    <SafeAreaProvider>
      <PaperProvider theme={theme}>
        <StatusBar barStyle={isDark ? 'light-content' : 'dark-content'} />
        <AppContent
          isDark={isDark}
          themeMode={themeMode}
          onThemeModeChange={setThemeMode}
        />
      </PaperProvider>
    </SafeAreaProvider>
  );
}

type AppContentProps = {
  isDark: boolean;
  themeMode: ThemeMode;
  onThemeModeChange: (mode: ThemeMode) => void;
};

function AppContent({
  isDark,
  themeMode,
  onThemeModeChange,
}: AppContentProps) {
  const safeAreaInsets = useSafeAreaInsets();
  const theme = useAppTheme();

  return (
    <Surface
      style={[
        styles.container,
        {
          backgroundColor: theme.colors.background,
          paddingTop: safeAreaInsets.top + 24,
          paddingBottom: safeAreaInsets.bottom + 24,
          paddingLeft: safeAreaInsets.left + 20,
          paddingRight: safeAreaInsets.right + 20,
        },
      ]}
    >
      <View style={styles.header}>
        <Text variant="headlineMedium" style={{ color: theme.colors.onBackground }}>
          PrivacyFirstKeyboard
        </Text>
        <Text
          variant="bodyMedium"
          style={{ color: theme.colors.onSurfaceVariant }}
        >
          Source Serif 4 typography with Material Design 3 theming.
        </Text>
      </View>

      <Card mode="outlined" style={styles.card}>
        <Card.Content style={styles.cardContent}>
          <Text variant="titleMedium">Appearance</Text>
          <Text
            variant="bodyMedium"
            style={{ color: theme.colors.onSurfaceVariant }}
          >
            Active mode: {isDark ? 'Dark' : 'Light'} ({themeMode})
          </Text>
          <SegmentedButtons
            value={themeMode}
            onValueChange={value => onThemeModeChange(value as ThemeMode)}
            buttons={[
              { value: 'system', label: 'System' },
              { value: 'light', label: 'Light' },
              { value: 'dark', label: 'Dark' },
            ]}
          />
        </Card.Content>
      </Card>
    </Surface>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    gap: 24,
  },
  header: {
    gap: 8,
  },
  card: {
    borderRadius: 16,
  },
  cardContent: {
    gap: 12,
  },
});

export default App;
