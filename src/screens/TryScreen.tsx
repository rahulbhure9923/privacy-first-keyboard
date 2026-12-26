import React, { useEffect, useMemo, useState } from 'react';
import {
  AppState,
  NativeModules,
  Platform,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { Icon } from '../components/Icon';
import { KeyboardPreview } from '../components/KeyboardPreview';
import {
  DEFAULT_KEY_ORDER,
  shuffleLetters,
  useKeyboardSettings,
} from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import {
  FontFamily,
  keyboardThemes,
  useAppTheme,
  type AppTheme,
} from '../theme';

type KeyLogEntry = {
  ch: string;
  out: string;
};

const DEMO_SWAPS: Record<string, string> = { r: 'a', t: 'm', e: 'k' };

export function TryScreen({ navigation }: ScreenProps<'Try'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings } = useKeyboardSettings();
  const styles = useMemo(
    () => makeStyles(theme, insets.top),
    [theme, insets.top],
  );

  const [shuffleOn, setShuffleOn] = useState(true);
  const [remapsOn, setRemapsOn] = useState(true);
  const [order, setOrder] = useState('podwlcqkmsxvrngfazhutjyeib');
  const [log, setLog] = useState<KeyLogEntry[]>([]);
  const [realKeyboard, setRealKeyboard] = useState(false);
  const [typed, setTyped] = useState('');

  useEffect(() => {
    if (Platform.OS !== 'android') {
      return;
    }
    const refresh = async () => {
      const status = await NativeModules.KeyboardSystem?.getKeyboardStatus();
      setRealKeyboard(Boolean(status?.enabled && status?.selected));
    };
    refresh();
    const sub = AppState.addEventListener('focus', refresh);
    return () => sub.remove();
  }, []);

  const activeSwaps =
    Object.keys(settings.swaps).length > 0 ? settings.swaps : DEMO_SWAPS;

  const handleKey = (ch: string, out: string) => {
    if (ch === 'enter') {
      return;
    }
    if (ch === 'back') {
      setLog(prev => prev.slice(0, -1));
      return;
    }
    const entry: KeyLogEntry = {
      ch: ch === ' ' ? '␣' : ch,
      out: out === ' ' ? '␣' : out,
    };
    setLog(prev => [...prev, entry]);
    if (shuffleOn && /^[a-z]$/.test(ch)) {
      setOrder(prev => shuffleLetters(prev, ch));
    }
  };

  const recent = realKeyboard
    ? typed
        .slice(-8)
        .split('')
        .map(ch => ({ ch, out: ch === ' ' ? '␣' : ch }))
    : log.slice(-8);
  const dots = '•'.repeat(Math.min(log.length, 20));
  const kbTray = keyboardThemes[settings.theme].tray;

  return (
    <View style={styles.screen}>
      <AppBar title="Try the keyboard" onBack={navigation.goBack} />

      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <View style={styles.fieldGroup}>
          <Text
            variant="labelSmall"
            maxFontSizeMultiplier={1.3}
            style={styles.fieldLabel}
          >
            Email
          </Text>
          <View style={styles.emailBox}>
            <Text
              variant="bodyLarge"
              maxFontSizeMultiplier={1.3}
              style={styles.emailText}
            >
              rahul@example.com
            </Text>
          </View>
        </View>

        <View style={styles.fieldGroup}>
          <Text
            variant="labelSmall"
            maxFontSizeMultiplier={1.3}
            style={styles.fieldLabel}
          >
            Password
          </Text>
          {realKeyboard ? (
            <TextInput
              autoFocus
              secureTextEntry
              autoCorrect={false}
              autoCapitalize="none"
              autoComplete="off"
              importantForAutofill="no"
              accessibilityLabel="Password"
              value={typed}
              onChangeText={setTyped}
              style={[styles.passwordBox, styles.dotsText]}
            />
          ) : (
            <View
              accessibilityRole="text"
              accessibilityLabel="Password"
              style={styles.passwordBox}
            >
              <Text maxFontSizeMultiplier={1.2} style={styles.dotsText}>
                {dots}
              </Text>
              <View style={styles.cursor} />
            </View>
          )}
        </View>

        <View style={styles.demoSection}>
          <Text
            variant="titleSmall"
            maxFontSizeMultiplier={1.3}
            style={styles.demoTitle}
          >
            Demo only: what the app receives
          </Text>

          {recent.length === 0 ? (
            <Text
              variant="bodyMedium"
              maxFontSizeMultiplier={1.3}
              style={styles.demoEmpty}
            >
              {realKeyboard
                ? 'Type in the password box. Apps only get the final letter, never the key you tapped.'
                : 'Tap some keys below. Try r, t or e to see a swap: r types a, t types m, e types k.'}
            </Text>
          ) : (
            <View style={styles.logRows}>
              {realKeyboard ? null : (
                <View style={styles.logRow}>
                  <Text
                    variant="labelSmall"
                    maxFontSizeMultiplier={1.2}
                    style={styles.logLabel}
                  >
                    You tapped
                  </Text>
                  <View style={styles.chipsRow}>
                    {recent.map((item, idx) => (
                      <View key={`in-${idx}`} style={styles.tappedChip}>
                        <Text
                          maxFontSizeMultiplier={1.1}
                          style={styles.tappedChipText}
                        >
                          {item.ch}
                        </Text>
                      </View>
                    ))}
                  </View>
                </View>
              )}
              <View style={styles.logRow}>
                <Text
                  variant="labelSmall"
                  maxFontSizeMultiplier={1.2}
                  style={styles.logLabel}
                >
                  App receives
                </Text>
                <View style={styles.chipsRow}>
                  {recent.map((item, idx) => (
                    <View key={`out-${idx}`} style={styles.receivedChip}>
                      <Text
                        maxFontSizeMultiplier={1.1}
                        style={styles.receivedChipText}
                      >
                        {item.out}
                      </Text>
                    </View>
                  ))}
                </View>
              </View>
            </View>
          )}
        </View>

        {realKeyboard ? null : (
          <View style={styles.statusList}>
            <View style={styles.statusItem}>
              <Icon
                name="shuffle"
                color={theme.colors.secondary}
                size={22}
                strokeWidth={2.1}
              />
              <Text
                variant="bodyMedium"
                maxFontSizeMultiplier={1.3}
                style={styles.statusText}
              >
                <Text style={styles.statusBold}>
                  Shuffle is {shuffleOn ? 'on' : 'off'}.
                </Text>{' '}
                {shuffleOn
                  ? 'Letters move after every key.'
                  : 'Letters stay in place.'}
              </Text>
            </View>
            <View style={styles.statusItem}>
              <Icon
                name="swap"
                color={theme.colors.secondary}
                size={22}
                strokeWidth={2.1}
              />
              <Text
                variant="bodyMedium"
                maxFontSizeMultiplier={1.3}
                style={styles.statusText}
              >
                <Text style={styles.statusBold}>
                  Remap is {remapsOn ? 'on' : 'off'}.
                </Text>{' '}
                {remapsOn
                  ? 'A dot marks swapped keys.'
                  : 'Keys type what they show.'}
              </Text>
            </View>
          </View>
        )}

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.hint}
        >
          Use the two icons at the top left of the keyboard. A dark icon with a
          line under it means on.
        </Text>
      </ScrollView>

      {realKeyboard ? null : (
        <View style={{ backgroundColor: kbTray, paddingBottom: insets.bottom }}>
          <KeyboardPreview
            order={shuffleOn ? order : DEFAULT_KEY_ORDER}
            shuffleOn={shuffleOn}
            swapsOn={remapsOn}
            swaps={activeSwaps}
            theme={settings.theme}
            keyHeight={settings.keyHeight}
            onKey={handleKey}
            onToggleShuffle={() => {
              setShuffleOn(prev => !prev);
              setOrder(prev => shuffleLetters(prev));
            }}
            onToggleSwaps={() => setRemapsOn(prev => !prev)}
          />
        </View>
      )}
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
    scroll: {
      flex: 1,
    },
    scrollContent: {
      paddingHorizontal: 20,
      paddingTop: 10,
      paddingBottom: 14,
      gap: 14,
    },
    fieldGroup: {
      gap: 6,
    },
    fieldLabel: {
      color: theme.colors.onSurfaceVariant,
    },
    emailBox: {
      height: 50,
      borderRadius: 12,
      borderWidth: 1,
      borderColor: theme.colors.outline,
      backgroundColor: theme.colors.surface,
      paddingHorizontal: 14,
      justifyContent: 'center',
    },
    emailText: {
      color: theme.colors.onSurface,
    },
    passwordBox: {
      height: 50,
      borderRadius: 12,
      borderWidth: 2,
      borderColor: theme.colors.secondary,
      backgroundColor: theme.colors.surface,
      paddingHorizontal: 14,
      flexDirection: 'row',
      alignItems: 'center',
      overflow: 'hidden',
    },
    dotsText: {
      fontSize: 22,
      letterSpacing: 3,
      color: theme.colors.onSurface,
    },
    cursor: {
      width: 2,
      height: 24,
      backgroundColor: theme.colors.tertiary,
      marginLeft: 2,
    },
    demoSection: {
      borderTopWidth: 1,
      borderBottomWidth: 1,
      borderColor: theme.colors.outline,
      paddingVertical: 12,
      gap: 8,
    },
    demoTitle: {
      color: theme.colors.onBackground,
    },
    demoEmpty: {
      minHeight: 68,
      color: theme.colors.onSurfaceVariant,
    },
    logRows: {
      gap: 8,
    },
    logRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      minHeight: 34,
    },
    logLabel: {
      width: 92,
      color: theme.colors.onSurfaceVariant,
    },
    chipsRow: {
      flexDirection: 'row',
      gap: 4,
      flexWrap: 'wrap',
    },
    tappedChip: {
      width: 27,
      height: 32,
      borderRadius: 6,
      backgroundColor: theme.colors.surfaceVariant,
      alignItems: 'center',
      justifyContent: 'center',
    },
    tappedChipText: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 17,
      color: theme.colors.onSurface,
    },
    receivedChip: {
      width: 27,
      height: 32,
      borderRadius: 6,
      backgroundColor: theme.colors.primary,
      alignItems: 'center',
      justifyContent: 'center',
    },
    receivedChipText: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 17,
      color: theme.colors.onPrimary,
    },
    statusList: {
      gap: 9,
    },
    statusItem: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
    },
    statusText: {
      flex: 1,
      color: theme.colors.onBackground,
    },
    statusBold: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    hint: {
      color: theme.colors.onSurfaceVariant,
    },
  });
