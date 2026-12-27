import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AppState,
  NativeModules,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Icon } from '../components/Icon';
import { MenuRow } from '../components/MenuRow';
import {
  useKeyboardSettings,
  type ShuffleMode,
} from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import { FontFamily, useAppTheme, type AppTheme } from '../theme';

const SHUFFLE_LABELS: Record<ShuffleMode, string> = {
  everyKey: 'Every key',
  onOpen: 'On open',
};

function capitalize(s: string): string {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

export function MenuScreen({ navigation }: ScreenProps<'Menu'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, setupCompleted } = useKeyboardSettings();
  const [systemActive, setSystemActive] = useState(false);

  const refreshSystemStatus = useCallback(async () => {
    if (Platform.OS !== 'android') {
      return;
    }
    const status = await NativeModules.KeyboardSystem?.getKeyboardStatus();
    setSystemActive(Boolean(status?.enabled && status?.selected));
  }, []);

  useEffect(() => {
    if (Platform.OS !== 'android') {
      return;
    }
    refreshSystemStatus();
    const unsubFocus = navigation.addListener('focus', refreshSystemStatus);
    const subAppState = AppState.addEventListener('change', state => {
      if (state === 'active') {
        refreshSystemStatus();
      }
    });
    return () => {
      unsubFocus();
      subAppState.remove();
    };
  }, [navigation, refreshSystemStatus]);

  const isKeyboardActive =
    Platform.OS === 'android' ? systemActive : setupCompleted;
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );

  const swapCount = Object.keys(settings.swaps).length;
  const swapsValue =
    settings.swapsEnabled && swapCount > 0 ? `${swapCount} on` : 'Off';

  return (
    <View style={styles.screen}>
      <View style={styles.header}>
        <Text
          variant="displaySmall"
          maxFontSizeMultiplier={1.2}
          style={styles.appTitle}
        >
          Privacy Keyboard
        </Text>
        {isKeyboardActive ? (
          <View style={styles.statusRow}>
            <Icon
              name="check"
              color={theme.colors.onBackground}
              size={20}
              strokeWidth={2.6}
            />
            <Text
              variant="titleMedium"
              maxFontSizeMultiplier={1.3}
              style={styles.statusText}
            >
              Keyboard is active
            </Text>
          </View>
        ) : (
          <Pressable
            onPress={() => navigation.navigate('Setup1')}
            accessibilityRole="button"
            accessibilityLabel="Keyboard is not active. Tap to open setup."
            style={styles.statusRow}
          >
            <Text
              variant="titleMedium"
              maxFontSizeMultiplier={1.3}
              style={styles.statusText}
            >
              Keyboard is not active
            </Text>
          </Pressable>
        )}
      </View>

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <View style={styles.navList}>
          <MenuRow
            icon="swap"
            title="Key swaps"
            subtitle="Choose which key types what"
            value={swapsValue}
            onPress={() => navigation.navigate('Swaps')}
          />
          <MenuRow
            icon="shuffle"
            title="How shuffle works"
            subtitle="Pick when the keys move"
            value={
              settings.shuffleEnabled
                ? SHUFFLE_LABELS[settings.shuffleMode]
                : 'Off'
            }
            onPress={() => navigation.navigate('Shuffle')}
          />
          <MenuRow
            icon="theme"
            title="Themes"
            subtitle="Colors and key size"
            value={capitalize(settings.theme)}
            onPress={() => navigation.navigate('Themes')}
          />
          <MenuRow
            icon="keyPress"
            title="Preferences"
            subtitle="Key press and shortcuts"
            onPress={() => navigation.navigate('Preferences')}
          />
          <MenuRow
            icon="guide"
            title="Setup guide"
            subtitle="Turn the keyboard on again"
            onPress={() => navigation.navigate('Setup1')}
          />
          <MenuRow
            icon="keyboard"
            title="Try the keyboard"
            subtitle="Test shuffle and remap"
            showDivider={false}
            onPress={() => navigation.navigate('Try')}
          />
        </View>

        <View style={styles.footer}>
          <Icon
            name="lock"
            color={theme.colors.onSurfaceVariant}
            size={20}
            strokeWidth={2}
          />
          <Text
            variant="bodySmall"
            maxFontSizeMultiplier={1.3}
            style={styles.footerText}
          >
            No internet permission. What you type stays on this phone.
          </Text>
        </View>
      </ScrollView>
    </View>
  );
}

const makeStyles = (theme: AppTheme, topInset: number, bottomInset: number) =>
  StyleSheet.create({
    screen: {
      flex: 1,
      backgroundColor: theme.colors.background,
    },
    header: {
      backgroundColor: theme.colors.headerBackground,
      paddingTop: topInset + 24,
      paddingHorizontal: 20,
      paddingBottom: 30,
      gap: 14,
    },
    appTitle: {
      color: theme.colors.onBackground,
    },
    statusRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 8,
    },
    statusText: {
      color: theme.colors.onBackground,
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
    },
    scroll: {
      flex: 1,
    },
    scrollContent: {
      flexGrow: 1,
      justifyContent: 'space-between',
      paddingHorizontal: 20,
      paddingTop: 10,
      paddingBottom: Math.max(bottomInset, 12) + 12,
    },
    navList: {
      flexDirection: 'column',
    },
    footer: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingTop: 16,
    },
    footerText: {
      flex: 1,
      color: theme.colors.onSurfaceVariant,
    },
  });
