import React, { useMemo } from 'react';
import { FlatList, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { Icon, type IconName } from '../components/Icon';
import { SwitchRow } from '../components/SwitchRow';
import { useKeyboardSettings } from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import { useAppTheme, type AppTheme } from '../theme';

const SHORTCUTS: {
  keyText?: string;
  keyIcon?: IconName;
  keyHint?: string;
  action: string;
  result: string;
}[] = [
  {
    keyText: 'space',
    action: 'Double-tap space',
    result: 'Types a full stop and a space.',
  },
  {
    keyText: '‹ space ›',
    action: 'Slide on space',
    result: 'Moves the cursor.',
  },
  {
    keyText: 'q',
    keyHint: '1',
    action: 'Hold a top-row letter',
    result: 'Types its number.',
  },
  {
    keyIcon: 'backspace',
    action: 'Hold backspace',
    result: 'Keeps deleting, then deletes whole words.',
  },
  {
    keyIcon: 'shift',
    action: 'Double-tap shift',
    result: 'Turns on caps lock.',
  },
  {
    keyText: '12\n34',
    action: 'Tap 123, then the 12/34 key',
    result: 'Opens the number pad.',
  },
];

export function PreferencesScreen({ navigation }: ScreenProps<'Preferences'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, updateSettings } = useKeyboardSettings();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );

  return (
    <View style={styles.screen}>
      <AppBar title="Preferences" onBack={navigation.goBack} />

      <FlatList
        data={SHORTCUTS}
        keyExtractor={item => item.action}
        contentContainerStyle={styles.scrollContent}
        ListHeaderComponent={
          <>
            <Text
              variant="titleSmall"
              accessibilityRole="header"
              maxFontSizeMultiplier={1.3}
              style={styles.sectionLabel}
            >
              Key press
            </Text>
            <View style={[styles.cardRow, styles.cardTop]}>
              <SwitchRow
                label="Vibrate"
                subtitle="A short buzz on every key."
                checked={settings.keyVibrate}
                onToggle={() =>
                  updateSettings({ keyVibrate: !settings.keyVibrate })
                }
              />
            </View>
            <View style={styles.cardRow}>
              <SwitchRow
                label="Letter popup"
                subtitle="Shows the key you pressed above your finger."
                checked={settings.keyPopup}
                onToggle={() =>
                  updateSettings({ keyPopup: !settings.keyPopup })
                }
              />
            </View>
            <View style={[styles.cardRow, styles.cardBottom]}>
              <SwitchRow
                label="Sound"
                subtitle="Your phone’s own key sound."
                checked={settings.keySound}
                onToggle={() =>
                  updateSettings({ keySound: !settings.keySound })
                }
              />
            </View>
            <Text
              variant="bodySmall"
              maxFontSizeMultiplier={1.3}
              style={styles.note}
            >
              These stay off in password and PIN boxes, so people nearby can’t
              follow what you type.
            </Text>

            <Text
              variant="titleSmall"
              accessibilityRole="header"
              maxFontSizeMultiplier={1.3}
              style={[styles.sectionLabel, styles.nextSection]}
            >
              Shortcuts
            </Text>
          </>
        }
        renderItem={({ item, index }) => (
          <View
            accessible
            accessibilityLabel={`${item.action}. ${item.result}`}
            style={[
              styles.cardRow,
              styles.shortcut,
              index === 0 && styles.cardTop,
              index === SHORTCUTS.length - 1 && styles.cardBottom,
            ]}
          >
            <View style={styles.keyEdge}>
              <View style={styles.key}>
                {item.keyIcon ? (
                  <Icon
                    name={item.keyIcon}
                    color={theme.colors.onSurface}
                    size={20}
                  />
                ) : (
                  <Text
                    variant="labelSmall"
                    maxFontSizeMultiplier={1}
                    style={styles.keyText}
                  >
                    {item.keyText}
                  </Text>
                )}
                {item.keyHint ? (
                  <Text maxFontSizeMultiplier={1} style={styles.keyHint}>
                    {item.keyHint}
                  </Text>
                ) : null}
              </View>
            </View>
            <View style={styles.textCol}>
              <Text
                variant="labelMedium"
                maxFontSizeMultiplier={1.3}
                style={styles.action}
              >
                {item.action}
              </Text>
              <Text
                variant="bodySmall"
                maxFontSizeMultiplier={1.3}
                style={styles.result}
              >
                {item.result}
              </Text>
            </View>
          </View>
        )}
        ListFooterComponent={
          <Text
            variant="bodySmall"
            maxFontSizeMultiplier={1.3}
            style={styles.note}
          >
            In password and PIN boxes, double-tap space, hold for a number and
            whole-word delete are off.
          </Text>
        }
      />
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
    scrollContent: {
      paddingHorizontal: 20,
      paddingTop: 10,
      paddingBottom: bottomInset + 12,
    },
    sectionLabel: {
      color: theme.colors.secondary,
      paddingBottom: 8,
    },
    nextSection: {
      paddingTop: 24,
    },
    cardRow: {
      backgroundColor: theme.colors.surface,
      borderColor: theme.colors.outline,
      borderWidth: 1,
      borderTopWidth: 0,
      paddingHorizontal: 14,
      paddingVertical: 11,
    },
    cardTop: {
      borderTopWidth: 1,
      borderTopLeftRadius: 16,
      borderTopRightRadius: 16,
    },
    cardBottom: {
      borderBottomLeftRadius: 16,
      borderBottomRightRadius: 16,
    },
    shortcut: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 14,
    },
    keyEdge: {
      borderRadius: 7,
      backgroundColor: 'rgba(107,95,85,0.42)',
      paddingBottom: 2,
    },
    key: {
      width: 68,
      height: 40,
      borderRadius: 7,
      backgroundColor: theme.colors.surfaceVariant,
      alignItems: 'center',
      justifyContent: 'center',
    },
    keyText: {
      color: theme.colors.onSurface,
      lineHeight: 16,
      textAlign: 'center',
    },
    keyHint: {
      position: 'absolute',
      top: 2,
      left: 6,
      color: theme.colors.secondary,
      fontSize: 11,
      lineHeight: 14,
    },
    textCol: {
      flex: 1,
      gap: 2,
    },
    action: {
      color: theme.colors.onSurface,
    },
    result: {
      color: theme.colors.onSurfaceVariant,
    },
    note: {
      color: theme.colors.onSurfaceVariant,
      paddingTop: 10,
    },
  });
