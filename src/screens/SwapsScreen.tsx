import React, { useMemo, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { Icon } from '../components/Icon';
import { KeyboardPreview } from '../components/KeyboardPreview';
import { SwitchRow } from '../components/SwitchRow';
import {
  DEFAULT_KEY_ORDER,
  useKeyboardSettings,
} from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import {
  FontFamily,
  keyboardThemes,
  useAppTheme,
  type AppTheme,
} from '../theme';

export function SwapsScreen({ navigation }: ScreenProps<'Swaps'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, updateSettings } = useKeyboardSettings();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );

  const [fromKey, setFromKey] = useState<string | null>(null);
  const [toKey, setToKey] = useState<string | null>(null);
  const [note, setNote] = useState<string | null>(null);

  const handleKeyPress = (ch: string) => {
    if (!/^[a-z]$/.test(ch)) {
      return;
    }
    if (!fromKey || toKey) {
      setFromKey(ch);
      setToKey(null);
      setNote(null);
      return;
    }
    if (fromKey === ch) {
      setNote(`Pick a different letter from ${ch}`);
      return;
    }
    setToKey(ch);
    setNote(null);
    updateSettings({
      swapsEnabled: true,
      swaps: { ...settings.swaps, [fromKey]: ch },
    });
  };

  const removeSwap = (key: string) => {
    const next = { ...settings.swaps };
    delete next[key];
    setFromKey(null);
    setToKey(null);
    setNote(null);
    updateSettings({ swaps: next });
  };

  const entries = Object.entries(settings.swaps);
  const count = entries.length;
  const stateText = `${count} ${count === 1 ? 'key swap' : 'key swaps'}, ${
    settings.swapsEnabled ? 'on' : 'off'
  }`;

  const hintText =
    note ??
    (toKey
      ? `Added. Tap ${fromKey}, the field gets ${toKey}`
      : fromKey
        ? 'Now tap the letter it should type'
        : 'Tap a key below to add a swap');

  const getBoxStyle = (val: string | null, isNext: boolean) => {
    if (val) {
      return {
        backgroundColor: theme.colors.primary,
        borderColor: theme.colors.primary,
        borderStyle: 'solid' as const,
        textColor: theme.colors.onPrimary,
      };
    }
    if (isNext) {
      return {
        backgroundColor: theme.colors.surfaceVariant,
        borderColor: theme.colors.tertiary,
        borderStyle: 'solid' as const,
        textColor: theme.colors.onSurface,
      };
    }
    return {
      backgroundColor: theme.colors.surface,
      borderColor: theme.colors.onSurfaceVariant,
      borderStyle: 'dashed' as const,
      textColor: theme.colors.onSurface,
    };
  };

  const fromBox = getBoxStyle(fromKey, true);
  const toBox = getBoxStyle(toKey, Boolean(fromKey));
  const kbTray = keyboardThemes[settings.theme].tray;

  return (
    <View style={styles.screen}>
      <AppBar title="Key swaps" onBack={navigation.goBack} />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <Text
          variant="bodyMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.intro}
        >
          The swap happens inside the keyboard, so apps only see the result.
        </Text>

        <View style={styles.card}>
          <View style={styles.pairRow}>
            <View style={styles.slotCol}>
              <Text
                variant="labelSmall"
                maxFontSizeMultiplier={1.3}
                style={styles.slotLabel}
              >
                You tap
              </Text>
              <View
                style={[
                  styles.letterBox,
                  {
                    backgroundColor: fromBox.backgroundColor,
                    borderColor: fromBox.borderColor,
                    borderStyle: fromBox.borderStyle,
                  },
                ]}
              >
                <Text
                  maxFontSizeMultiplier={1.2}
                  style={[styles.slotLetter, { color: fromBox.textColor }]}
                >
                  {fromKey ?? ''}
                </Text>
              </View>
            </View>

            <View style={styles.arrowWrap}>
              <Icon
                name="arrowRight"
                color={theme.colors.secondary}
                size={28}
                strokeWidth={2.2}
              />
            </View>

            <View style={styles.slotCol}>
              <Text
                variant="labelSmall"
                maxFontSizeMultiplier={1.3}
                style={styles.slotLabel}
              >
                It types
              </Text>
              <View
                style={[
                  styles.letterBox,
                  {
                    backgroundColor: toBox.backgroundColor,
                    borderColor: toBox.borderColor,
                    borderStyle: toBox.borderStyle,
                  },
                ]}
              >
                <Text
                  maxFontSizeMultiplier={1.2}
                  style={[styles.slotLetter, { color: toBox.textColor }]}
                >
                  {toKey ?? ''}
                </Text>
              </View>
            </View>
          </View>

          <Text
            variant="bodyMedium"
            accessibilityLiveRegion="polite"
            maxFontSizeMultiplier={1.3}
            style={styles.hint}
          >
            {hintText}
          </Text>
        </View>

        <SwitchRow
          label={stateText}
          checked={settings.swapsEnabled}
          accessibilityLabel="Key swaps"
          onToggle={() =>
            updateSettings({ swapsEnabled: !settings.swapsEnabled })
          }
        />

        {entries.length > 0 ? (
          <View style={styles.chipsGrid}>
            {entries.map(([a, b]) => (
              <Pressable
                key={a}
                onPress={() => removeSwap(a)}
                accessibilityRole="button"
                accessibilityLabel={`Remove swap ${a} to ${b}`}
                style={({ pressed }) => [
                  styles.chip,
                  pressed && styles.chipPressed,
                ]}
              >
                <View style={styles.chipPair}>
                  <Text maxFontSizeMultiplier={1.2} style={styles.chipLetter}>
                    {a}
                  </Text>
                  <Icon
                    name="arrowRight"
                    color={theme.colors.secondary}
                    size={16}
                    strokeWidth={2.4}
                  />
                  <Text maxFontSizeMultiplier={1.2} style={styles.chipLetter}>
                    {b}
                  </Text>
                </View>
                <Icon
                  name="close"
                  color={theme.colors.onSurfaceVariant}
                  size={16}
                  strokeWidth={2.4}
                />
              </Pressable>
            ))}
          </View>
        ) : null}

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.note}
        >
          <Text style={styles.noteBold}>Heads up.</Text> A password typed with
          swaps on only works when swaps are on.
        </Text>
      </ScrollView>

      <View style={{ backgroundColor: kbTray, paddingBottom: insets.bottom }}>
        <KeyboardPreview
          order={DEFAULT_KEY_ORDER}
          shuffleOn={false}
          swapsOn={settings.swapsEnabled}
          swaps={settings.swaps}
          showSwapLetters
          highlightedKey={fromKey}
          theme={settings.theme}
          keyHeight={settings.keyHeight}
          popups={settings.keyPopups}
          onKey={ch => handleKeyPress(ch)}
          onToggleShuffle={() => {}}
          onToggleSwaps={() =>
            updateSettings({ swapsEnabled: !settings.swapsEnabled })
          }
        />
      </View>
    </View>
  );
}

const makeStyles = (theme: AppTheme, topInset: number, _bottomInset: number) =>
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
      paddingHorizontal: 20,
      paddingTop: 8,
      paddingBottom: 14,
      gap: 14,
    },
    intro: {
      color: theme.colors.onSurfaceVariant,
    },
    card: {
      backgroundColor: theme.colors.surface,
      borderWidth: 1,
      borderColor: theme.colors.outline,
      borderRadius: 16,
      paddingTop: 14,
      paddingHorizontal: 14,
      paddingBottom: 12,
    },
    pairRow: {
      flexDirection: 'row',
      alignItems: 'center',
    },
    slotCol: {
      flex: 1,
      alignItems: 'center',
      gap: 9,
    },
    slotLabel: {
      color: theme.colors.onSurfaceVariant,
    },
    letterBox: {
      width: 72,
      height: 72,
      borderRadius: 14,
      borderWidth: 2,
      alignItems: 'center',
      justifyContent: 'center',
    },
    slotLetter: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      fontSize: 34,
      lineHeight: 38,
    },
    arrowWrap: {
      marginTop: 26,
    },
    hint: {
      marginTop: 12,
      textAlign: 'center',
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    chipsGrid: {
      flexDirection: 'row',
      flexWrap: 'wrap',
      gap: 8,
    },
    chip: {
      width: '31.5%',
      height: 48,
      borderRadius: 10,
      backgroundColor: theme.colors.surfaceVariant,
      paddingLeft: 13,
      paddingRight: 10,
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
    },
    chipPressed: {
      opacity: 0.75,
    },
    chipPair: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 6,
    },
    chipLetter: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      fontSize: 18,
      lineHeight: 22,
      color: theme.colors.onBackground,
    },
    note: {
      color: theme.colors.onBackground,
    },
    noteBold: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
  });
