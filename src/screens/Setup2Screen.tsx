import React, { useCallback, useEffect, useMemo, useRef } from 'react';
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
import { PrimaryButton, SecondaryButton } from '../components/Buttons';
import { Icon } from '../components/Icon';
import { StepProgress } from '../components/StepProgress';
import type { ScreenProps } from '../navigation/types';
import { FontFamily, useAppTheme, type AppTheme } from '../theme';

const DECOR_ROWS = [
  'qwertyuiop'.split(''),
  'asdfghjkl'.split(''),
  'zxcvbnm'.split(''),
];

export function Setup2Screen({ navigation }: ScreenProps<'Setup2'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );
  const pollRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const checkAndAdvance = useCallback(async () => {
    if (Platform.OS !== 'android') {
      navigation.navigate('Setup3');
      return true;
    }
    const status = await NativeModules.KeyboardSystem?.getKeyboardStatus();
    if (status?.enabled && status?.selected && navigation.isFocused()) {
      if (pollRef.current) {
        clearInterval(pollRef.current);
        pollRef.current = null;
      }
      navigation.navigate('Setup3');
      return true;
    }
    return false;
  }, [navigation]);

  useEffect(() => {
    if (Platform.OS !== 'android') {
      return;
    }
    const sub = AppState.addEventListener('change', state => {
      if (state === 'active') {
        checkAndAdvance();
      }
    });
    return () => {
      sub.remove();
      if (pollRef.current) {
        clearInterval(pollRef.current);
      }
    };
  }, [checkAndAdvance]);

  const handleOpenPicker = () => {
    if (Platform.OS !== 'android') {
      navigation.navigate('Setup3');
      return;
    }
    NativeModules.KeyboardSystem?.showInputMethodPicker();
    if (pollRef.current) {
      clearInterval(pollRef.current);
    }
    let ticks = 0;
    pollRef.current = setInterval(async () => {
      ticks += 1;
      const done = await checkAndAdvance();
      if (done || ticks >= 30) {
        if (pollRef.current) {
          clearInterval(pollRef.current);
          pollRef.current = null;
        }
      }
    }, 500);
  };

  const handlePickedPress = async () => {
    const done = await checkAndAdvance();
    if (!done) {
      handleOpenPicker();
    }
  };

  return (
    <View style={styles.screen}>
      <ScrollView
        style={styles.scroll}
        contentContainerStyle={styles.scrollContent}
      >
        <StepProgress currentStep={2} />

        <Text
          variant="headlineLarge"
          maxFontSizeMultiplier={1.2}
          style={styles.title}
        >
          Pick it as your keyboard
        </Text>

        <View style={styles.stepsList}>
          <View style={styles.stepRow}>
            <Text maxFontSizeMultiplier={1.2} style={styles.stepNum}>
              1
            </Text>
            <Text
              variant="bodyLarge"
              maxFontSizeMultiplier={1.3}
              style={styles.stepText}
            >
              Tap any text box
            </Text>
          </View>

          <View style={styles.stepRow}>
            <Text maxFontSizeMultiplier={1.2} style={styles.stepNum}>
              2
            </Text>
            <View style={styles.step2Inline}>
              <Text
                variant="bodyLarge"
                maxFontSizeMultiplier={1.3}
                style={styles.stepText}
              >
                Tap the small keyboard icon{' '}
              </Text>
              <Icon
                name="keyboard"
                color={theme.colors.secondary}
                size={21}
                strokeWidth={2}
              />
              <Text
                variant="bodyLarge"
                maxFontSizeMultiplier={1.3}
                style={styles.stepText}
              >
                {' '}
                near the bottom of the screen
              </Text>
            </View>
          </View>

          <View style={styles.stepRow}>
            <Text maxFontSizeMultiplier={1.2} style={styles.stepNum}>
              3
            </Text>
            <Text
              variant="bodyLarge"
              maxFontSizeMultiplier={1.3}
              style={styles.stepText}
            >
              Choose Privacy Keyboard
            </Text>
          </View>
        </View>

        <View
          accessible={false}
          importantForAccessibility="no-hide-descendants"
          style={styles.card}
        >
          <Text variant="titleSmall" style={styles.cardHeader}>
            Choose input method
          </Text>

          <View style={styles.cardRow}>
            <View style={styles.radioOff} />
            <Text variant="bodyLarge" style={styles.mutedText}>
              Gboard
            </Text>
          </View>

          <View style={styles.cardRowSelected}>
            <View style={styles.radioOn} />
            <Text variant="bodyLarge" style={styles.selectedText}>
              Privacy Keyboard
            </Text>
          </View>

          <View style={styles.cardRow}>
            <View style={styles.radioOff} />
            <Text variant="bodyLarge" style={styles.mutedText}>
              Samsung Keyboard
            </Text>
          </View>
        </View>

        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.hint}
        >
          Can’t see the icon? Pull down the notification shade while typing and
          look for “Change keyboard”.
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
                <View key={k} style={styles.decorKey}>
                  <Text maxFontSizeMultiplier={1.0} style={styles.decorKeyText}>
                    {k}
                  </Text>
                </View>
              ))}
            </View>
          ))}
        </View>

        <PrimaryButton
          label="Choose keyboard"
          onPress={handleOpenPicker}
        />

        <View style={styles.btnRow}>
          <SecondaryButton
            label="Back"
            onPress={navigation.goBack}
            style={styles.backBtn}
          />
          <PrimaryButton
            label="I’ve picked it"
            onPress={handlePickedPress}
            style={styles.nextBtn}
          />
        </View>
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
      marginTop: 22,
      color: theme.colors.onBackground,
    },
    stepsList: {
      marginTop: 16,
      gap: 6,
    },
    stepRow: {
      flexDirection: 'row',
      alignItems: 'flex-start',
      gap: 10,
      minHeight: 26,
    },
    stepNum: {
      width: 18,
      fontFamily: FontFamily.heading,
      fontWeight: 'normal',
      fontSize: 17,
      lineHeight: 22,
      color: theme.colors.secondary,
    },
    stepText: {
      color: theme.colors.onBackground,
      lineHeight: 22,
    },
    step2Inline: {
      flex: 1,
      flexDirection: 'row',
      flexWrap: 'wrap',
      alignItems: 'center',
    },
    card: {
      marginTop: 16,
      backgroundColor: theme.colors.surface,
      borderWidth: 1,
      borderColor: theme.colors.outline,
      borderRadius: 14,
      overflow: 'hidden',
    },
    cardHeader: {
      paddingTop: 13,
      paddingHorizontal: 16,
      paddingBottom: 9,
      color: theme.colors.onSurfaceVariant,
    },
    cardRow: {
      height: 46,
      paddingHorizontal: 16,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
    },
    cardRowSelected: {
      height: 46,
      paddingHorizontal: 16,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
      backgroundColor: theme.colors.surfaceVariant,
    },
    radioOff: {
      width: 22,
      height: 22,
      borderRadius: 11,
      borderWidth: 2,
      borderColor: theme.colors.onSurfaceVariant,
    },
    radioOn: {
      width: 22,
      height: 22,
      borderRadius: 11,
      borderWidth: 7,
      borderColor: theme.colors.tertiary,
      backgroundColor: theme.colors.surface,
    },
    mutedText: {
      color: theme.colors.onSurfaceVariant,
    },
    selectedText: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    hint: {
      marginTop: 14,
      color: theme.colors.onSurfaceVariant,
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
      alignItems: 'center',
      justifyContent: 'center',
    },
    decorKeyText: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 20,
      color: theme.colors.onSurfaceVariant,
    },
    btnRow: {
      flexDirection: 'row',
      gap: 6,
    },
    backBtn: {
      width: 104,
    },
    nextBtn: {
      flex: 1,
    },
  });
