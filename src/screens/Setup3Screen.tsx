import React, { useMemo, useState } from 'react';
import {
  KeyboardAvoidingView,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { PrimaryButton, SecondaryButton } from '../components/Buttons';
import { Icon } from '../components/Icon';
import { KeyboardPreview } from '../components/KeyboardPreview';
import { StepProgress } from '../components/StepProgress';
import { TryField } from '../components/TryField';
import {
  DEFAULT_KEY_ORDER,
  shuffleLetters,
  useKeyboardSettings,
} from '../hooks/useKeyboardSettings';
import { useRealKeyboard } from '../hooks/useRealKeyboard';
import type { ScreenProps } from '../navigation/types';
import { keyboardThemes, useAppTheme, type AppTheme } from '../theme';

const DEMO_SWAPS: Record<string, string> = { r: 'a', t: 'm', e: 'k' };

export function Setup3Screen({ navigation }: ScreenProps<'Setup3'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, keyboardTheme, markSetupCompleted } = useKeyboardSettings();
  const realKeyboard = useRealKeyboard();
  const styles = useMemo(
    () => makeStyles(theme, insets.top),
    [theme, insets.top],
  );

  const [text, setText] = useState('');
  const [shuffleOn, setShuffleOn] = useState(false);
  const [swapsOn, setSwapsOn] = useState(false);
  const [order, setOrder] = useState(DEFAULT_KEY_ORDER);

  const handleKey = (ch: string, out: string) => {
    if (ch === 'enter') {
      return;
    }
    if (ch === 'back') {
      setText(prev => prev.slice(0, -1));
      return;
    }
    setText(prev => prev + out);
    if (shuffleOn && /^[a-z]$/.test(ch)) {
      setOrder(prev => shuffleLetters(prev, ch));
    }
  };

  const displayText = text.slice(-30);
  const kbTray = keyboardThemes[keyboardTheme].tray;

  return (
    <KeyboardAvoidingView behavior="padding" style={styles.screen}>
      <ScrollView
        keyboardShouldPersistTaps="handled"
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <StepProgress currentStep={3} />

        <Text
          variant="headlineLarge"
          maxFontSizeMultiplier={1.2}
          style={styles.title}
        >
          You’re all set
        </Text>

        <View style={styles.checkList}>
          {[
            'Keyboard turned on',
            'Chosen as your keyboard',
            'No internet permission',
          ].map(item => (
            <View key={item} style={styles.checkRow}>
              <Icon
                name="check"
                color={theme.colors.success}
                size={19}
                strokeWidth={2.6}
              />
              <Text
                variant="bodyLarge"
                maxFontSizeMultiplier={1.3}
                style={styles.checkText}
              >
                {item}
              </Text>
            </View>
          ))}
        </View>

        <Text
          variant="titleSmall"
          maxFontSizeMultiplier={1.3}
          style={styles.tryLabel}
        >
          Try it. Nothing you type here leaves your phone.
        </Text>

        {realKeyboard ? <TryField /> : null}
        {realKeyboard === false ? (
          <View
            accessibilityRole="text"
            accessibilityLabel="Try typing"
            style={styles.inputBox}
          >
            {displayText.length === 0 ? (
              <Text maxFontSizeMultiplier={1.2} style={styles.placeholder}>
                Type here
              </Text>
            ) : (
              <Text maxFontSizeMultiplier={1.2} style={styles.typedText}>
                {displayText}
              </Text>
            )}
            <View style={styles.cursor} />
          </View>
        ) : null}

        <View style={styles.featuresRow}>
          <View style={styles.featureCol}>
            <View style={styles.featureHead}>
              <Icon
                name="shuffle"
                color={theme.colors.secondary}
                size={20}
                strokeWidth={2.1}
              />
              <Text
                variant="titleSmall"
                maxFontSizeMultiplier={1.3}
                style={styles.featureTitle}
              >
                Shuffle
              </Text>
            </View>
            <Text
              variant="bodySmall"
              maxFontSizeMultiplier={1.3}
              style={styles.featureDesc}
            >
              Moves the keys to new spots after each tap.
            </Text>
          </View>

          <View style={styles.featureCol}>
            <View style={styles.featureHead}>
              <Icon
                name="swap"
                color={theme.colors.secondary}
                size={20}
                strokeWidth={2.1}
              />
              <Text
                variant="titleSmall"
                maxFontSizeMultiplier={1.3}
                style={styles.featureTitle}
              >
                Remap
              </Text>
            </View>
            <Text
              variant="bodySmall"
              maxFontSizeMultiplier={1.3}
              style={styles.featureDesc}
            >
              Types the letter you chose instead of the one you tap.
            </Text>
          </View>
        </View>

        <View style={styles.btnRow}>
          <SecondaryButton
            label="Choose a theme"
            height={52}
            onPress={() => {
              markSetupCompleted();
              navigation.navigate('Themes');
            }}
            style={styles.halfBtn}
          />
          <PrimaryButton
            label="Open the app menu"
            height={52}
            onPress={() => {
              markSetupCompleted();
              navigation.reset({ index: 0, routes: [{ name: 'Menu' }] });
            }}
            style={styles.halfBtn}
          />
        </View>
      </ScrollView>

      {realKeyboard === false ? (
        <View style={{ backgroundColor: kbTray, paddingBottom: insets.bottom }}>
          <KeyboardPreview
            order={shuffleOn ? order : DEFAULT_KEY_ORDER}
            shuffleOn={shuffleOn}
            swapsOn={swapsOn}
            swaps={DEMO_SWAPS}
            theme={keyboardTheme}
            keyHeight={settings.keyHeight}
            onKey={handleKey}
            onToggleShuffle={() => {
              setShuffleOn(prev => !prev);
              setOrder(prev => shuffleLetters(prev));
            }}
            onToggleSwaps={() => setSwapsOn(prev => !prev)}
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
      flexGrow: 1,
      paddingTop: 28,
      paddingHorizontal: 20,
      paddingBottom: 18,
    },
    title: {
      marginTop: 22,
      color: theme.colors.onBackground,
    },
    checkList: {
      marginTop: 14,
      gap: 7,
    },
    checkRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 9,
    },
    checkText: {
      color: theme.colors.onBackground,
    },
    tryLabel: {
      marginTop: 18,
      color: theme.colors.onSurfaceVariant,
    },
    inputBox: {
      marginTop: 8,
      height: 52,
      borderRadius: 12,
      borderWidth: 2,
      borderColor: theme.colors.secondary,
      backgroundColor: theme.colors.surface,
      paddingHorizontal: 14,
      flexDirection: 'row',
      alignItems: 'center',
      overflow: 'hidden',
    },
    placeholder: {
      fontSize: 18,
      color: theme.colors.onSurfaceVariant,
    },
    typedText: {
      fontSize: 18,
      color: theme.colors.onSurface,
    },
    cursor: {
      width: 2,
      height: 24,
      backgroundColor: theme.colors.tertiary,
      marginLeft: 1,
    },
    featuresRow: {
      marginTop: 16,
      flexDirection: 'row',
      gap: 18,
    },
    featureCol: {
      flex: 1,
      gap: 5,
    },
    featureHead: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 7,
    },
    featureTitle: {
      fontSize: 15,
      color: theme.colors.onBackground,
    },
    featureDesc: {
      color: theme.colors.onSurfaceVariant,
    },
    btnRow: {
      marginTop: 'auto',
      paddingTop: 16,
      flexDirection: 'row',
      gap: 8,
    },
    halfBtn: {
      flex: 1,
    },
  });
