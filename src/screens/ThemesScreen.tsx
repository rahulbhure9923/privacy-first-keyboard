import React, { useMemo, useState } from 'react';
import {
  KeyboardAvoidingView,
  Pressable,
  ScrollView,
  StyleSheet,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { SecondaryButton } from '../components/Buttons';
import { Icon } from '../components/Icon';
import { KeyboardPreview } from '../components/KeyboardPreview';
import { SwitchRow } from '../components/SwitchRow';
import { ThemePhoto } from '../components/ThemePhoto';
import { TryField } from '../components/TryField';
import {
  DEFAULT_KEY_ORDER,
  useKeyboardSettings,
  type KeyHeight,
} from '../hooks/useKeyboardSettings';
import { useRealKeyboard } from '../hooks/useRealKeyboard';
import type { ScreenProps } from '../navigation/types';
import {
  FontFamily,
  keyboardThemes,
  themeLabel,
  useAppTheme,
  type AppTheme,
  type KeyboardTheme,
  type KeyboardThemeName,
} from '../theme';

const THEME_LIST: { key: KeyboardThemeName; label: string }[] = [
  { key: 'classic', label: 'Classic' },
  { key: 'paper', label: 'Paper' },
  { key: 'amber', label: 'Amber' },
  { key: 'cocoa', label: 'Cocoa' },
  { key: 'night', label: 'Night' },
  { key: 'contrast', label: 'Contrast' },
  { key: 'graphite', label: 'Graphite' },
  { key: 'black', label: 'Black' },
];

const KEY_HEIGHTS: { key: KeyHeight; label: string }[] = [
  { key: 'compact', label: 'Compact' },
  { key: 'normal', label: 'Normal' },
  { key: 'tall', label: 'Tall' },
];

export function ThemesScreen({ navigation }: ScreenProps<'Themes'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { settings, keyboardTheme, updateSettings } = useKeyboardSettings();
  const realKeyboard = useRealKeyboard();
  const [tileWidths, setTileWidths] = useState({ glass: 0, custom: 0 });
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );

  const renderKeys = (kt: KeyboardTheme) => {
    // Two more hex digits make the key half see-through.
    const keyColor = (hex: string) => (kt.glass ? `${hex}80` : hex);
    return (
      <>
        <View
          style={[
            styles.miniKey,
            { backgroundColor: keyColor(kt.key) },
          ]}
        >
          <Text
            maxFontSizeMultiplier={1.0}
            style={[styles.miniKeyText, { color: kt.text }]}
          >
            a
          </Text>
        </View>
        <View style={[styles.miniKey, { backgroundColor: keyColor(kt.specialKey) }]} />
        <View style={[styles.miniKey, { backgroundColor: kt.activeKey }]} />
      </>
    );
  };

  const renderThemeLabel = (label: string, selected: boolean) => (
    <View style={styles.themeLabelRow}>
      {selected ? (
        <Icon
          name="check"
          color={theme.colors.secondary}
          size={15}
          strokeWidth={3}
        />
      ) : null}
      <Text
        variant="labelSmall"
        maxFontSizeMultiplier={1.3}
        style={[styles.themeLabel, selected && styles.themeLabelSelected]}
      >
        {label}
      </Text>
    </View>
  );

  // Tiles that can show a photo or glass, on their own row below the plain ones.
  const renderBackgroundTile = (
    choice: 'glass' | 'custom',
    kt: KeyboardTheme,
  ) => {
    const selected = settings.theme === choice;
    return (
      <Pressable
        onPress={() => updateSettings({ theme: choice })}
        accessibilityRole="radio"
        accessibilityState={{ checked: selected }}
        accessibilityLabel={themeLabel(choice)}
        style={choice === 'custom' ? styles.myThemeItem : styles.glassItem}
      >
        <View
          style={[styles.swatchOuter, selected && styles.swatchOuterSelected]}
        >
          <View
            onLayout={e => {
              const { width } = e.nativeEvent.layout;
              setTileWidths(prev => ({ ...prev, [choice]: width }));
            }}
            style={[
              styles.swatchBox,
              { backgroundColor: kt.tray },
              !selected && styles.swatchUnselectedBorder,
            ]}
          >
            <ThemePhoto theme={kt} width={tileWidths[choice]} height={58} />
            {renderKeys(kt)}
          </View>
        </View>
        {renderThemeLabel(themeLabel(choice), selected)}
      </Pressable>
    );
  };

  return (
    <KeyboardAvoidingView behavior="padding" style={styles.screen}>
      <AppBar title="Themes" onBack={navigation.goBack} />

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
          <Text style={styles.introBold}>{themeLabel(settings.theme)} is on.</Text>{' '}
          {settings.theme === 'system'
            ? 'It follows your phone’s light or dark mode.'
            : 'Tap a theme and your keyboard changes right away.'}
        </Text>

        {realKeyboard ? <TryField /> : null}

        <View
          accessibilityRole="radiogroup"
          accessibilityLabel="Colors"
          style={styles.themeGrid}
        >
          <Pressable
            onPress={() => updateSettings({ theme: 'system' })}
            accessibilityRole="radio"
            accessibilityState={{ checked: settings.theme === 'system' }}
            accessibilityLabel="System, follows your phone"
            style={styles.themeItem}
          >
            <View
              style={[
                styles.swatchOuter,
                settings.theme === 'system' && styles.swatchOuterSelected,
              ]}
            >
              <View style={styles.systemSwatch}>
                {[keyboardThemes.classic, keyboardThemes.night].map(kt => (
                  <View
                    key={kt.tray}
                    style={[styles.systemHalf, { backgroundColor: kt.tray }]}
                  >
                    <View style={[styles.miniKey, { backgroundColor: kt.key }]}>
                      <Text
                        maxFontSizeMultiplier={1.0}
                        style={[styles.miniKeyText, { color: kt.text }]}
                      >
                        a
                      </Text>
                    </View>
                  </View>
                ))}
              </View>
            </View>
            {renderThemeLabel('System', settings.theme === 'system')}
          </Pressable>
          {THEME_LIST.map(item => {
            const kt = keyboardThemes[item.key];
            const selected = settings.theme === item.key;
            return (
              <Pressable
                key={item.key}
                onPress={() => updateSettings({ theme: item.key })}
                accessibilityRole="radio"
                accessibilityState={{ checked: selected }}
                accessibilityLabel={item.label}
                style={styles.themeItem}
              >
                <View
                  style={[
                    styles.swatchOuter,
                    selected && styles.swatchOuterSelected,
                  ]}
                >
                  <View
                    style={[
                      styles.swatchBox,
                      { backgroundColor: kt.tray },
                      !selected && styles.swatchUnselectedBorder,
                    ]}
                  >
                    {renderKeys(kt)}
                  </View>
                </View>

                {renderThemeLabel(item.label, selected)}
              </Pressable>
            );
          })}
          {renderBackgroundTile('glass', keyboardThemes.glass)}
          {settings.customTheme
            ? renderBackgroundTile('custom', settings.customTheme)
            : null}
        </View>

        <SecondaryButton
          label={
            settings.theme === 'custom'
              ? 'Edit my theme'
              : 'Create your own theme'
          }
          onPress={() => navigation.navigate('CreateTheme')}
        />

        <View style={styles.section}>
          <Text
            variant="titleSmall"
            maxFontSizeMultiplier={1.3}
            style={styles.sectionLabel}
          >
            Key height
          </Text>
          <View
            accessibilityRole="radiogroup"
            accessibilityLabel="Key height"
            style={styles.sizeRow}
          >
            {KEY_HEIGHTS.map(sz => {
              const selected = settings.keyHeight === sz.key;
              return (
                <View key={sz.key} style={styles.sizeEdge}>
                  <Pressable
                    onPress={() => updateSettings({ keyHeight: sz.key })}
                    accessibilityRole="radio"
                    accessibilityState={{ checked: selected }}
                    accessibilityLabel={sz.label}
                    style={[
                      styles.sizeBtn,
                      {
                        backgroundColor: selected
                          ? theme.colors.primary
                          : theme.colors.surface,
                      },
                    ]}
                  >
                    <Text
                      variant="labelMedium"
                      maxFontSizeMultiplier={1.3}
                      style={[
                        styles.sizeText,
                        {
                          color: selected
                            ? theme.colors.onPrimary
                            : theme.colors.onSurface,
                        },
                      ]}
                    >
                      {sz.label}
                    </Text>
                  </Pressable>
                </View>
              );
            })}
          </View>
        </View>

        <SwitchRow
          label="Number row"
          subtitle="Shows 1 to 0 above the letters."
          checked={settings.numberRow}
          onToggle={() => updateSettings({ numberRow: !settings.numberRow })}
        />
      </ScrollView>

      {realKeyboard === false ? (
        <View
          style={[
            styles.kbWrap,
            { backgroundColor: keyboardTheme.tray },
          ]}
        >
          <KeyboardPreview
            order={DEFAULT_KEY_ORDER}
            shuffleOn={false}
            swapsOn={false}
            swaps={settings.swaps}
            theme={keyboardTheme}
            keyHeight={settings.keyHeight}
            onKey={() => {}}
            onToggleShuffle={() => {}}
            onToggleSwaps={() => {}}
          />
        </View>
      ) : null}
    </KeyboardAvoidingView>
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
      paddingHorizontal: 20,
      paddingTop: 10,
      paddingBottom: 14,
      gap: 18,
    },
    intro: {
      color: theme.colors.onSurfaceVariant,
    },
    introBold: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
      color: theme.colors.onBackground,
    },
    themeGrid: {
      flexDirection: 'row',
      flexWrap: 'wrap',
      rowGap: 12,
      columnGap: 9,
    },
    themeItem: {
      width: '31.4%',
      alignItems: 'stretch',
      gap: 6,
    },
    // Side by side, or full width when Glass is alone.
    glassItem: {
      flexGrow: 1,
      flexBasis: '31.4%',
      gap: 6,
    },
    myThemeItem: {
      flexGrow: 2,
      flexBasis: '60%',
      gap: 6,
    },
    systemSwatch: {
      height: 58,
      borderRadius: 11,
      flexDirection: 'row',
      overflow: 'hidden',
    },
    systemHalf: {
      flex: 1,
      alignItems: 'center',
      justifyContent: 'center',
    },
    swatchOuter: {
      borderRadius: 14,
      padding: 2,
      borderWidth: 2,
      borderColor: 'transparent',
    },
    swatchOuterSelected: {
      borderColor: theme.colors.secondary,
    },
    swatchBox: {
      height: 58,
      borderRadius: 11,
      overflow: 'hidden',
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 5,
    },
    swatchUnselectedBorder: {
      borderWidth: 1,
      borderColor: theme.colors.outline,
    },
    miniKey: {
      width: 22,
      height: 28,
      borderRadius: 5,
      alignItems: 'center',
      justifyContent: 'center',
    },
    miniKeyText: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 15,
      lineHeight: 18,
    },
    themeLabelRow: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 4,
    },
    themeLabel: {
      color: theme.colors.onBackground,
    },
    themeLabelSelected: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
    },
    section: {
      gap: 7,
    },
    sectionLabel: {
      color: theme.colors.onSurfaceVariant,
    },
    sizeRow: {
      flexDirection: 'row',
      gap: 6,
    },
    sizeEdge: {
      flex: 1,
      borderRadius: 9,
      backgroundColor: 'rgba(107,95,85,0.42)',
      paddingBottom: 2,
    },
    sizeBtn: {
      height: 46,
      borderRadius: 9,
      alignItems: 'center',
      justifyContent: 'center',
    },
    sizeText: {
      fontFamily: FontFamily.semibold,
      fontWeight: 'normal',
    },
    kbWrap: {
      paddingBottom: bottomInset,
    },
  });
