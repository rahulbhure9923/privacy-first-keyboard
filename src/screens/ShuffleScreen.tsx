import React, { useMemo, useState } from 'react';
import {
  KeyboardAvoidingView,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { KeyboardPreview } from '../components/KeyboardPreview';
import { RadioRow } from '../components/RadioRow';
import { SwitchRow } from '../components/SwitchRow';
import { TryField } from '../components/TryField';
import {
  DEFAULT_KEY_ORDER,
  shuffleLetters,
  useKeyboardSettings,
  type ShuffleMode,
} from '../hooks/useKeyboardSettings';
import { useRealKeyboard } from '../hooks/useRealKeyboard';
import type { ScreenProps } from '../navigation/types';
import {
  FontFamily,
  keyboardThemes,
  useAppTheme,
  type AppTheme,
} from '../theme';

const SHUFFLE_OPTIONS: {
  mode: ShuffleMode;
  title: string;
  subtitle: string;
}[] = [
  {
    mode: 'everyKey',
    title: 'After every key',
    subtitle: 'Strongest. Best for passwords.',
  },
  {
    mode: 'onOpen',
    title: 'Once, when the keyboard opens',
    subtitle: 'Lighter. Easier for everyday typing.',
  },
];

export function ShuffleScreen({ navigation }: ScreenProps<'Shuffle'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, keyboardTheme, updateSettings } = useKeyboardSettings();
  const realKeyboard = useRealKeyboard();
  const styles = useMemo(
    () => makeStyles(theme, insets.top),
    [theme, insets.top],
  );

  const [beforeOrder, setBeforeOrder] = useState(DEFAULT_KEY_ORDER);
  const [currentOrder, setCurrentOrder] = useState('podwlcqkmsxvrngfazhutjyeib');
  const [lastKey, setLastKey] = useState<string | null>('e');

  const moveKeys = (tapped?: string) => {
    const next = shuffleLetters(currentOrder, tapped);
    setBeforeOrder(currentOrder);
    setCurrentOrder(next);
    setLastKey(tapped ?? null);
  };

  const handleSelectMode = (mode: ShuffleMode) => {
    updateSettings({ shuffleMode: mode });
    setLastKey(null);
    if (mode === 'onOpen') {
      moveKeys();
    }
  };

  const toggleShuffle = () => {
    updateSettings({ shuffleEnabled: !settings.shuffleEnabled });
    setBeforeOrder(DEFAULT_KEY_ORDER);
    setCurrentOrder(shuffleLetters(DEFAULT_KEY_ORDER));
    setLastKey(null);
  };

  const idleHint: Record<ShuffleMode, string> = {
    everyKey: 'Tap any key below',
    onOpen: 'Moved, as if you reopened it',
  };

  const trail =
    settings.shuffleMode === 'everyKey' && lastKey
      ? `You tapped ${lastKey}. See where it went.`
      : idleHint[settings.shuffleMode];

  const beforeRows = [
    beforeOrder.slice(0, 10).split(''),
    beforeOrder.slice(10, 19).split(''),
    beforeOrder.slice(19).split(''),
  ];

  const kbTray = keyboardThemes[keyboardTheme].tray;

  return (
    <KeyboardAvoidingView behavior="padding" style={styles.screen}>
      <AppBar title="How shuffle works" onBack={navigation.goBack} />

      <ScrollView
        keyboardShouldPersistTaps="handled"
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <Text
          variant="bodyMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.intro}
        >
          The letters move to new spots, so finger positions can’t be turned
          back into letters.
        </Text>

        {realKeyboard ? <TryField /> : null}

        <SwitchRow
          label={settings.shuffleEnabled ? 'Shuffle is on' : 'Shuffle is off'}
          subtitle="Password and PIN boxes always start shuffled."
          checked={settings.shuffleEnabled}
          accessibilityLabel="Shuffle"
          onToggle={toggleShuffle}
        />

        {settings.shuffleEnabled ? (
          <>
            {realKeyboard === false ? (
              <View style={styles.beforeBand}>
                <View style={styles.beforeHeader}>
                  <Text
                    variant="titleSmall"
                    maxFontSizeMultiplier={1.3}
                    style={styles.beforeTitle}
                  >
                    Before
                  </Text>
                  <Text
                    variant="labelSmall"
                    accessibilityLiveRegion="polite"
                    maxFontSizeMultiplier={1.3}
                    style={styles.trailText}
                  >
                    {trail}
                  </Text>
                </View>

                <View
                  accessible={false}
                  importantForAccessibility="no-hide-descendants"
                  style={styles.miniRows}
                >
                  {beforeRows.map((row, idx) => (
                    <View key={idx} style={styles.miniRow}>
                      {row.map(ch => {
                        const hot = ch === lastKey;
                        return (
                          <View
                            key={ch}
                            style={[
                              styles.miniKey,
                              {
                                backgroundColor: hot
                                  ? theme.colors.primary
                                  : theme.colors.surface,
                              },
                            ]}
                          >
                            <Text
                              maxFontSizeMultiplier={1.0}
                              style={[
                                styles.miniKeyText,
                                {
                                  color: hot
                                    ? theme.colors.onPrimary
                                    : theme.colors.onSurface,
                                },
                              ]}
                            >
                              {ch}
                            </Text>
                          </View>
                        );
                      })}
                    </View>
                  ))}
                </View>
              </View>
            ) : null}

            <View
              accessibilityRole="radiogroup"
              accessibilityLabel="When to shuffle"
              style={styles.radioGroup}
            >
              <Text
                variant="titleSmall"
                maxFontSizeMultiplier={1.3}
                style={styles.sectionLabel}
              >
                When to shuffle
              </Text>
              {SHUFFLE_OPTIONS.map(opt => (
                <RadioRow
                  key={opt.mode}
                  title={opt.title}
                  subtitle={opt.subtitle}
                  selected={settings.shuffleMode === opt.mode}
                  onPress={() => handleSelectMode(opt.mode)}
                />
              ))}
            </View>
          </>
        ) : null}

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.note}
        >
          <Text style={styles.noteBold}>What it can’t hide.</Text> A clear
          video of your screen still shows the letters. Shuffle protects against
          people who only see your thumbs, motion or sound.
        </Text>
      </ScrollView>

      {realKeyboard === false ? (
        <View style={{ backgroundColor: kbTray, paddingBottom: insets.bottom }}>
          <KeyboardPreview
            order={settings.shuffleEnabled ? currentOrder : DEFAULT_KEY_ORDER}
            shuffleOn={settings.shuffleEnabled}
            swapsOn={false}
            swaps={settings.swaps}
            highlightedKey={settings.shuffleEnabled ? lastKey : null}
            theme={keyboardTheme}
            keyHeight={settings.keyHeight}
            onKey={ch => {
              if (
                settings.shuffleEnabled &&
                settings.shuffleMode === 'everyKey' &&
                /^[a-z]$/.test(ch)
              ) {
                moveKeys(ch);
              }
            }}
            onToggleShuffle={toggleShuffle}
            onToggleSwaps={() => {}}
          />
        </View>
      ) : null}
    </KeyboardAvoidingView>
  );
}

const makeStyles = (theme: AppTheme, topInset: number) =>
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
      paddingTop: 6,
      paddingBottom: 12,
      gap: 13,
    },
    intro: {
      color: theme.colors.onSurfaceVariant,
    },
    beforeBand: {
      marginHorizontal: -20,
      backgroundColor: theme.colors.surfaceVariant,
      paddingTop: 11,
      paddingHorizontal: 20,
      paddingBottom: 13,
      gap: 9,
    },
    beforeHeader: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      minHeight: 20,
    },
    beforeTitle: {
      color: theme.colors.onBackground,
    },
    trailText: {
      color: theme.colors.secondary,
    },
    miniRows: {
      gap: 4,
    },
    miniRow: {
      flexDirection: 'row',
      justifyContent: 'center',
      gap: 4,
    },
    miniKey: {
      width: 30,
      height: 24,
      borderRadius: 5,
      alignItems: 'center',
      justifyContent: 'center',
    },
    miniKeyText: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 14,
      lineHeight: 16,
    },
    radioGroup: {
      flexDirection: 'column',
    },
    sectionLabel: {
      color: theme.colors.onSurfaceVariant,
      paddingBottom: 4,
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
