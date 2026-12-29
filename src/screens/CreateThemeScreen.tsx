import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Alert,
  Animated,
  Image,
  NativeModules,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  useWindowDimensions,
  View,
} from 'react-native';
import { usePreventRemove } from '@react-navigation/native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { AppBar } from '../components/AppBar';
import { PrimaryButton } from '../components/Buttons';
import { ColorPicker, DragArea } from '../components/ColorPicker';
import { Icon } from '../components/Icon';
import { KeyboardPreview } from '../components/KeyboardPreview';
import { SwitchRow } from '../components/SwitchRow';
import { useKeyboardSettings } from '../hooks/useKeyboardSettings';
import type { ScreenProps } from '../navigation/types';
import {
  contrast,
  GLASS_GLOW,
  mix,
  keyboardThemes,
  themeLabel,
  useAppTheme,
  type AppTheme,
  type KeyboardColorName,
  type KeyboardTheme,
} from '../theme';

const PARTS: {
  key: Exclude<KeyboardColorName, 'activeText'>;
  label: string;
  where: string;
}[] = [
  { key: 'tray', label: 'Background', where: 'Behind the keys' },
  { key: 'key', label: 'Letter keys', where: 'Letters and space' },
  { key: 'specialKey', label: 'Side keys', where: 'Backspace, 123 and globe' },
  { key: 'text', label: 'Letters', where: 'Text and icons on the keys' },
  { key: 'activeKey', label: 'Highlight', where: 'Enter, and Shift when on' },
];

// The usual minimum for text that is easy to read.
const EASY_TO_READ = 4.5;
const MIN_KEY_OPACITY = 0.2;
// On shorter screens the preview scrolls away, to leave room for the colors.
const TALL_SCREEN = 720;
const CLEAR_KEYS = 0.4;

type PhotoSliderProps = {
  label: string;
  value: number;
  live: Animated.Value;
  warningAbove?: number;
  styles: ReturnType<typeof makeStyles>;
  onDone: (value: number) => void;
};

/** Moves `live` during the drag, and reports the value once at the end. */
function PhotoSlider({
  label,
  value,
  live,
  warningAbove = 1,
  styles,
  onDone,
}: PhotoSliderProps) {
  const [percent, setPercent] = useState(Math.round(value * 100));
  const latest = useRef(value);

  useEffect(() => {
    latest.current = value;
    live.setValue(value);
    setPercent(Math.round(value * 100));
  }, [value, live]);

  const slide = (next: number) => {
    latest.current = next;
    live.setValue(next);
    setPercent(Math.round(next * 100));
  };
  const hard = percent > warningAbove * 100;

  return (
    <View>
      <View style={styles.sliderHeader}>
        <Text
          variant="labelMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.label}
        >
          {label}
        </Text>
        <Text
          variant="labelSmall"
          maxFontSizeMultiplier={1.3}
          accessibilityLiveRegion="polite"
          style={hard ? styles.warning : styles.intro}
        >
          {hard ? 'Hard to read  ' : ''}
          {percent}%
        </Text>
      </View>
      <DragArea
        height={44}
        label={label}
        valueText={`${percent}%`}
        onDrag={slide}
        onEnd={() => onDone(latest.current)}
        onStep={d => onDone(Math.min(1, Math.max(0, value + d * 0.1)))}
      >
        {width => (
          <>
            <View style={styles.track}>
              <Animated.View
                style={[
                  styles.trackOn,
                  {
                    transform: [
                      {
                        translateX: live.interpolate({
                          inputRange: [0, 1],
                          outputRange: [-width, 0],
                        }),
                      },
                    ],
                  },
                ]}
              />
            </View>
            <Animated.View
              style={[
                styles.knob,
                {
                  transform: [
                    { translateX: Animated.multiply(live, width - 24) },
                  ],
                },
              ]}
            />
          </>
        )}
      </DragArea>
    </View>
  );
}

export function CreateThemeScreen({ navigation }: ScreenProps<'CreateTheme'>) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const { height } = useWindowDimensions();
  const { settings, keyboardTheme, updateSettings } = useKeyboardSettings();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );
  const [colors, setColors] = useState<KeyboardTheme>(keyboardTheme);
  const [startColors] = useState(colors);
  const [saved, setSaved] = useState(false);
  const [editing, setEditing] = useState<(typeof PARTS)[number] | null>(null);

  const opacity = colors.keyOpacity ?? 0.6;
  // On glass the letters lie on a blend of the key and the colors behind it.
  const isHardToRead = (key: string) => {
    const { text, tray, activeKey } = colors;
    const behind =
      colors.glass && !colors.photo
        ? [tray, mix(activeKey, tray, GLASS_GLOW)].map(c =>
            mix(key, c, opacity),
          )
        : [key];
    return behind.some(color => contrast(text, color) < EASY_TO_READ);
  };
  const letterKeysBad = isHardToRead(colors.key);
  const sideKeysBad = isHardToRead(colors.specialKey);
  let badKeys = '';
  if (letterKeysBad && sideKeysBad) {
    badKeys = 'Letter keys and Side keys';
  } else if (letterKeysBad) {
    badKeys = 'Letter keys';
  } else if (sideKeysBad) {
    badKeys = 'Side keys';
  }
  const problems: Partial<Record<KeyboardColorName, string>> = {
    text: badKeys ? `Too close to ${badKeys}` : undefined,
    key: letterKeysBad ? 'Too close to Letters' : undefined,
    specialKey: sideKeysBad ? 'Too close to Letters' : undefined,
  };

  const setColor = (key: (typeof PARTS)[number]['key'], hex: string) =>
    setColors(prev => {
      const next = { ...prev, [key]: hex };
      if (key === 'activeKey') {
        next.activeText =
          contrast('#000000', hex) > contrast('#FFFFFF', hex)
            ? '#000000'
            : '#FFFFFF';
      }
      return next;
    });

  const position = colors.photoPosition ?? 0.5;
  const seeThrough = (1 - opacity) / (1 - MIN_KEY_OPACITY);
  const [livePosition] = useState(
    () => new Animated.Value(position, { useNativeDriver: true }),
  );
  const [liveSeeThrough] = useState(
    () => new Animated.Value(seeThrough, { useNativeDriver: true }),
  );
  const liveKeyOpacity = useMemo(
    () =>
      liveSeeThrough.interpolate({
        inputRange: [0, 1],
        outputRange: [1, MIN_KEY_OPACITY],
      }),
    [liveSeeThrough],
  );

  const choosePhoto = async () => {
    try {
      const picked = await NativeModules.KeyboardSystem.pickPhoto();
      if (picked) {
        setColors(prev => ({ ...prev, ...picked, photoPosition: 0.5 }));
      }
    } catch {
      Alert.alert('Photo not added', 'Try a different photo.');
    }
  };

  const removePhoto = () =>
    Alert.alert(
      'Remove background photo?',
      'Your colors stay the same. You can add a photo again later.',
      [
        { text: 'Cancel', style: 'cancel' },
        {
          text: 'Remove',
          style: 'destructive',
          onPress: () =>
            setColors(prev => ({
              ...prev,
              photo: undefined,
              photoRatio: undefined,
              photoPosition: undefined,
              keyOpacity: prev.glass ? prev.keyOpacity : undefined,
            })),
        },
      ],
    );

  const toggleGlass = () =>
    setColors(prev => ({
      ...prev,
      glass: !prev.glass,
      keyOpacity: prev.keyOpacity ?? keyboardThemes.glass.keyOpacity,
    }));

  usePreventRemove(colors !== startColors && !saved, ({ data }) => {
    Alert.alert('Discard your changes?', 'Your theme is not saved yet.', [
      { text: 'Keep editing', style: 'cancel' },
      {
        text: 'Discard',
        style: 'destructive',
        onPress: () => navigation.dispatch(data.action),
      },
    ]);
  });

  // Leave only after the check above knows that the theme is saved.
  useEffect(() => {
    if (saved) {
      navigation.goBack();
    }
  }, [saved, navigation]);

  const save = () => {
    updateSettings({ customTheme: colors, theme: 'custom' });
    setSaved(true);
  };

  const handleSave = () => {
    if (!settings.customTheme || settings.theme === 'custom') {
      save();
      return;
    }
    Alert.alert(
      'Replace My theme?',
      'You already saved your own theme. These colors will replace it.',
      [
        { text: 'Cancel', style: 'cancel' },
        { text: 'Replace', style: 'destructive', onPress: save },
      ],
    );
  };

  return (
    <View style={styles.screen}>
      <AppBar title="Create your theme" onBack={navigation.goBack} />

      <ScrollView stickyHeaderIndices={height >= TALL_SCREEN ? [0] : undefined}>
        <View style={styles.preview}>
          <KeyboardPreview
            shuffleOn={false}
            swapsOn={false}
            swaps={settings.swaps}
            theme={colors}
            keyHeight="compact"
            livePhotoPosition={livePosition}
            liveKeyOpacity={liveKeyOpacity}
            onKey={() => {}}
            onToggleShuffle={() => {}}
            onToggleSwaps={() => {}}
          />
        </View>

        <View style={styles.list}>
          <Text
            variant="bodyMedium"
            maxFontSizeMultiplier={1.3}
            style={styles.intro}
          >
            Starting from {themeLabel(settings.theme)}. Tap a color to change
            it.
          </Text>

          {PARTS.map(part => (
            <Pressable
              key={part.key}
              onPress={() => setEditing(part)}
              accessibilityRole="button"
              accessibilityLabel={`${part.label}, ${
                problems[part.key] ?? part.where
              }, ${colors[part.key]}`}
              style={({ pressed }) => [styles.row, pressed && styles.pressed]}
            >
              <View
                style={[styles.swatch, { backgroundColor: colors[part.key] }]}
              />
              <View style={styles.textCol}>
                <Text
                  variant="titleMedium"
                  maxFontSizeMultiplier={1.3}
                  style={styles.label}
                >
                  {part.label}
                </Text>
                <Text
                  variant="bodySmall"
                  maxFontSizeMultiplier={1.3}
                  style={problems[part.key] ? styles.warning : styles.intro}
                >
                  {problems[part.key] ?? part.where}
                </Text>
              </View>
              <Text
                variant="labelSmall"
                maxFontSizeMultiplier={1.2}
                style={styles.intro}
              >
                {colors[part.key]}
              </Text>
              <Icon
                name="chevronRight"
                color={theme.colors.onSurfaceVariant}
                size={18}
                strokeWidth={2.2}
              />
            </Pressable>
          ))}

          {Platform.OS === 'android' ? (
            <View style={styles.row}>
              <Pressable
                onPress={choosePhoto}
                accessibilityRole="button"
                accessibilityLabel={
                  colors.photo
                    ? 'Change background photo'
                    : 'Add background photo'
                }
                style={({ pressed }) => [
                  styles.photoBtn,
                  pressed && styles.pressed,
                ]}
              >
                {colors.photo ? (
                  <Image
                    source={{ uri: `file://${colors.photo}` }}
                    style={styles.swatch}
                  />
                ) : (
                  <View style={[styles.swatch, styles.noPhoto]}>
                    <Icon
                      name="photo"
                      color={theme.colors.secondary}
                      size={20}
                    />
                  </View>
                )}
                <View style={styles.textCol}>
                  <Text
                    variant="titleMedium"
                    maxFontSizeMultiplier={1.3}
                    style={styles.label}
                  >
                    Background photo
                  </Text>
                  <Text
                    variant="bodySmall"
                    maxFontSizeMultiplier={1.3}
                    style={styles.intro}
                  >
                    {colors.photo
                      ? 'Tap to change it'
                      : 'Only the photo you pick is shared'}
                  </Text>
                </View>
              </Pressable>
              {colors.photo ? (
                <Pressable
                  onPress={removePhoto}
                  accessibilityRole="button"
                  accessibilityLabel="Remove background photo"
                  style={({ pressed }) => [
                    styles.removeBtn,
                    pressed && styles.pressed,
                  ]}
                >
                  <Text
                    variant="labelMedium"
                    maxFontSizeMultiplier={1.3}
                    style={styles.warning}
                  >
                    Remove
                  </Text>
                </Pressable>
              ) : (
                <Icon
                  name="chevronRight"
                  color={theme.colors.onSurfaceVariant}
                  size={18}
                  strokeWidth={2.2}
                />
              )}
            </View>
          ) : null}

          <SwitchRow
            label="Glass keys"
            subtitle={
              colors.photo
                ? 'See-through keys over your blurred photo'
                : 'See-through keys over your colors'
            }
            checked={!!colors.glass}
            onToggle={toggleGlass}
          />

          {colors.photo || colors.glass ? (
            <View style={styles.sliders}>
              {colors.photo ? (
                <PhotoSlider
                  label="Photo position"
                  value={position}
                  live={livePosition}
                  styles={styles}
                  onDone={photoPosition =>
                    setColors(prev => ({ ...prev, photoPosition }))
                  }
                />
              ) : null}
              <PhotoSlider
                label="See-through keys"
                value={seeThrough}
                live={liveSeeThrough}
                warningAbove={
                  // Without a photo, the colors themselves are checked.
                  colors.photo
                    ? (1 - CLEAR_KEYS) / (1 - MIN_KEY_OPACITY)
                    : undefined
                }
                styles={styles}
                onDone={amount =>
                  setColors(prev => ({
                    ...prev,
                    keyOpacity: 1 - amount * (1 - MIN_KEY_OPACITY),
                  }))
                }
              />
            </View>
          ) : null}
        </View>
      </ScrollView>

      <View style={styles.bottomBar}>
        {badKeys ? (
          <Text
            variant="labelSmall"
            accessibilityLiveRegion="polite"
            maxFontSizeMultiplier={1.3}
            style={styles.warning}
          >
            {letterKeysBad && sideKeysBad
              ? 'Letters are hard to read on all keys. Change the Letters color.'
              : `Letters are hard to read on the ${badKeys.toLowerCase()}. Change Letters or ${badKeys}.`}
          </Text>
        ) : null}
        <PrimaryButton label="Save" onPress={handleSave} />
      </View>

      {editing ? (
        <ColorPicker
          title={editing.label}
          value={colors[editing.key]}
          warning={problems[editing.key]}
          onChange={hex => setColor(editing.key, hex)}
          onClose={() => setEditing(null)}
        />
      ) : null}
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
    preview: {
      marginTop: 8,
      borderTopWidth: 1,
      borderBottomWidth: 1,
      borderColor: theme.colors.outline,
    },
    list: {
      paddingHorizontal: 20,
      paddingTop: 12,
      paddingBottom: 12,
    },
    intro: {
      color: theme.colors.onSurfaceVariant,
    },
    row: {
      minHeight: 62,
      paddingVertical: 6,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
    },
    pressed: {
      opacity: 0.72,
    },
    swatch: {
      width: 40,
      height: 40,
      borderRadius: 10,
      borderWidth: 1,
      borderColor: theme.colors.onSurfaceVariant,
    },
    textCol: {
      flex: 1,
    },
    photoBtn: {
      flex: 1,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
    },
    noPhoto: {
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: theme.colors.surface,
    },
    removeBtn: {
      minHeight: 44,
      justifyContent: 'center',
      paddingLeft: 12,
    },
    // Clear of the screen edges, where a drag would start Android's back gesture.
    sliders: {
      paddingHorizontal: 24,
      paddingTop: 14,
      gap: 6,
    },
    sliderHeader: {
      flexDirection: 'row',
      justifyContent: 'space-between',
      alignItems: 'center',
    },
    track: {
      position: 'absolute',
      top: 19,
      left: 0,
      right: 0,
      height: 6,
      borderRadius: 3,
      overflow: 'hidden',
      backgroundColor: theme.colors.outline,
    },
    trackOn: {
      position: 'absolute',
      top: 0,
      left: 0,
      right: 0,
      height: 6,
      borderRadius: 3,
      backgroundColor: theme.colors.tertiary,
    },
    knob: {
      position: 'absolute',
      top: 10,
      width: 24,
      height: 24,
      borderRadius: 12,
      backgroundColor: theme.colors.tertiary,
      borderWidth: 3,
      borderColor: theme.colors.surface,
      elevation: 3,
    },
    label: {
      color: theme.colors.onBackground,
    },
    bottomBar: {
      paddingHorizontal: 20,
      paddingTop: 12,
      paddingBottom: bottomInset + 12,
      gap: 10,
      borderTopWidth: 1,
      borderTopColor: theme.colors.outline,
    },
    warning: {
      color: theme.colors.error,
    },
  });
