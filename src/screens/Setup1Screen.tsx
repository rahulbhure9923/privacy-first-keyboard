import React, { useEffect, useMemo } from 'react';
import {
  AppState,
  NativeModules,
  Platform,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { PrimaryButton } from '../components/Buttons';
import { StepProgress } from '../components/StepProgress';
import type { ScreenProps } from '../navigation/types';
import { FontFamily, useAppTheme, type AppTheme } from '../theme';

const DECOR_ROWS = [
  'qwertyuiop'.split(''),
  'asdfghjkl'.split(''),
  'zxcvbnm'.split(''),
];

function StaticSwitch({
  on,
  theme,
  styles,
}: {
  on: boolean;
  theme: AppTheme;
  styles: ReturnType<typeof makeStyles>;
}) {
  if (on) {
    return (
      <View
        style={[
          styles.switchTrackOn,
          { backgroundColor: theme.colors.tertiary },
        ]}
      >
        <View
          style={[
            styles.switchKnobOn,
            { backgroundColor: theme.colors.onTertiary },
          ]}
        />
      </View>
    );
  }
  return (
    <View
      style={[
        styles.switchTrackOff,
        { borderColor: theme.colors.onSurfaceVariant },
      ]}
    >
      <View
        style={[
          styles.switchKnobOff,
          { backgroundColor: theme.colors.onSurfaceVariant },
        ]}
      />
    </View>
  );
}

export function Setup1Screen({ navigation }: ScreenProps<'Setup1'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );

  useEffect(() => {
    if (Platform.OS !== 'android') {
      return;
    }
    const sub = AppState.addEventListener('change', async state => {
      if (state !== 'active') {
        return;
      }
      const status = await NativeModules.KeyboardSystem?.getKeyboardStatus();
      if (status?.enabled && navigation.isFocused()) {
        navigation.navigate('Setup2');
      }
    });
    return () => sub.remove();
  }, [navigation]);

  const handleOpenSettings = () => {
    if (Platform.OS === 'android') {
      NativeModules.KeyboardSystem?.openKeyboardSettings();
      return;
    }
    navigation.navigate('Setup2');
  };

  return (
    <View style={styles.screen}>
      {navigation.canGoBack() ? (
        <AppBar title="Setup guide" onBack={navigation.goBack} />
      ) : null}
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <StepProgress currentStep={1} />

        <Text
          variant="headlineLarge"
          maxFontSizeMultiplier={1.2}
          style={styles.title}
        >
          Turn on Privacy Keyboard
        </Text>

        <Text
          variant="bodyLarge"
          maxFontSizeMultiplier={1.3}
          style={styles.intro}
        >
          Android asks you to switch a keyboard on before you can use it. It
          takes about 30 seconds.
        </Text>

        <Text
          variant="titleSmall"
          maxFontSizeMultiplier={1.3}
          style={styles.previewLabel}
        >
          What you’ll see in Settings
        </Text>

        <View
          accessible={false}
          importantForAccessibility="no-hide-descendants"
          style={styles.card}
        >
          <View style={styles.cardRow}>
            <Text variant="bodyLarge" style={styles.mutedRowText}>
              Gboard
            </Text>
            <StaticSwitch on={false} theme={theme} styles={styles} />
          </View>

          <View style={styles.cardRowActive}>
            <View style={styles.activeTextCol}>
              <Text variant="bodyLarge" style={styles.activeTitle}>
                Privacy Keyboard
              </Text>
              <Text variant="bodySmall" style={styles.activeSub}>
                Turn this one on
              </Text>
            </View>
            <StaticSwitch on theme={theme} styles={styles} />
          </View>

          <View style={styles.cardRow}>
            <Text variant="bodyLarge" style={styles.mutedRowText}>
              Samsung Keyboard
            </Text>
            <StaticSwitch on={false} theme={theme} styles={styles} />
          </View>
        </View>

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.warning}
        >
          <Text style={styles.warningBold}>Android will show a warning</Text>{' '}
          that keyboards can read what you type. It appears for every keyboard.
          Ours has no internet permission, so nothing can leave your phone.
        </Text>
      </ScrollView>

      <View style={styles.tray}>
        <View
          accessible={false}
          importantForAccessibility="no-hide-descendants"
          style={styles.decorRows}
        >
          {DECOR_ROWS.map((row, idx) => (
            <View key={idx} style={styles.decorRow}>
              {row.map(k => (
                <View key={k} style={styles.decorKey} />
              ))}
            </View>
          ))}
        </View>

        <PrimaryButton
          label="Open keyboard settings"
          onPress={handleOpenSettings}
        />
      </View>
    </View>
  );
}

const makeStyles = (theme: AppTheme, topInset: number, bottomInset: number) =>
  StyleSheet.create({
    screen: {
      flex: 1,
      backgroundColor: theme.colors.background,
      paddingTop: topInset,
    },
    scroll: {
      flex: 1,
    },
    scrollContent: {
      paddingTop: 28,
      paddingHorizontal: 20,
      paddingBottom: 16,
    },
    title: {
      marginTop: 24,
      color: theme.colors.onBackground,
    },
    intro: {
      marginTop: 10,
      color: theme.colors.onSurfaceVariant,
    },
    previewLabel: {
      marginTop: 20,
      color: theme.colors.onSurfaceVariant,
    },
    card: {
      marginTop: 8,
      backgroundColor: theme.colors.surface,
      borderRadius: 14,
      borderWidth: 1,
      borderColor: theme.colors.outline,
      overflow: 'hidden',
    },
    cardRow: {
      height: 46,
      paddingHorizontal: 14,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
    },
    cardRowActive: {
      height: 58,
      paddingHorizontal: 14,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      backgroundColor: theme.colors.surfaceVariant,
    },
    mutedRowText: {
      color: theme.colors.onSurfaceVariant,
    },
    activeTextCol: {
      gap: 2,
    },
    activeTitle: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    activeSub: {
      fontSize: 13,
      lineHeight: 16,
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      color: theme.colors.secondary,
    },
    warning: {
      marginTop: 14,
      color: theme.colors.onBackground,
    },
    warningBold: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    tray: {
      backgroundColor: theme.colors.headerBackground,
      paddingTop: 14,
      paddingHorizontal: 5,
      paddingBottom: Math.max(bottomInset, 18),
      gap: 9,
    },
    decorRows: {
      gap: 9,
    },
    decorRow: {
      flexDirection: 'row',
      justifyContent: 'center',
      gap: 5.5,
    },
    decorKey: {
      width: 33,
      height: 40,
      borderRadius: 7,
      backgroundColor: theme.colors.surfaceVariant,
    },
    switchTrackOn: {
      width: 44,
      height: 26,
      borderRadius: 13,
      padding: 3,
      alignItems: 'flex-end',
      justifyContent: 'center',
    },
    switchKnobOn: {
      width: 20,
      height: 20,
      borderRadius: 10,
    },
    switchTrackOff: {
      width: 44,
      height: 26,
      borderRadius: 13,
      borderWidth: 2,
      paddingHorizontal: 4,
      justifyContent: 'center',
    },
    switchKnobOff: {
      width: 14,
      height: 14,
      borderRadius: 7,
    },
  });
