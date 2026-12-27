import React, { useMemo } from 'react';
import { ScrollView, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { SwitchRow } from '../components/SwitchRow';
import { useKeyboardSettings } from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import { useAppTheme, type AppTheme } from '../theme';

export function KeyPressScreen({ navigation }: ScreenProps<'KeyPress'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, updateSettings } = useKeyboardSettings();
  const styles = useMemo(
    () => makeStyles(theme, insets.top),
    [theme, insets.top],
  );

  return (
    <View style={styles.screen}>
      <AppBar title="Key press" onBack={navigation.goBack} />

      <ScrollView contentContainerStyle={styles.scrollContent}>
        <Text
          variant="bodyMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.intro}
        >
          Choose what happens when you press a key. You can turn on more than
          one.
        </Text>

        <SwitchRow
          label="Vibrate"
          subtitle="A short buzz on every key."
          checked={settings.keyVibrate}
          onToggle={() => updateSettings({ keyVibrate: !settings.keyVibrate })}
        />
        <SwitchRow
          label="Letter popup"
          subtitle="Shows the key you pressed above your finger."
          checked={settings.keyPopup}
          onToggle={() => updateSettings({ keyPopup: !settings.keyPopup })}
        />
        <SwitchRow
          label="Sound"
          subtitle="Your phone’s own key sound."
          checked={settings.keySound}
          onToggle={() => updateSettings({ keySound: !settings.keySound })}
        />

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.note}
        >
          These stay off in password and PIN boxes, so people nearby can’t
          follow what you type.
        </Text>
      </ScrollView>
    </View>
  );
}

const makeStyles = (theme: AppTheme, topInset: number) =>
  StyleSheet.create({
    screen: {
      flex: 1,
      backgroundColor: theme.colors.background,
      paddingTop: topInset,
    },
    scrollContent: {
      paddingHorizontal: 20,
      paddingTop: 6,
      paddingBottom: 12,
      gap: 13,
    },
    intro: {
      color: theme.colors.onSurfaceVariant,
    },
    note: {
      color: theme.colors.onBackground,
    },
  });
