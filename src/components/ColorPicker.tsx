import React, { useMemo, useState } from 'react';
import {
  KeyboardAvoidingView,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
} from 'react-native';
import { Text } from 'react-native-paper';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Defs, LinearGradient, Rect, Stop } from 'react-native-svg';
import { FontFamily, useAppTheme, type AppTheme } from '../theme';
import { Icon } from './Icon';

type ColorPickerProps = {
  title: string;
  value: string;
  warning?: string;
  onChange: (hex: string) => void;
  onClose: () => void;
};

const TABS = ['Grid', 'Spectrum', 'Sliders'] as const;
const CHANNELS = ['Red', 'Green', 'Blue'] as const;
const AREA_HEIGHT = 220;

const READY_MADE = [
  '#FFFFFF',
  '#E3DACC',
  '#B9731F',
  '#7A4A1D',
  '#2A1E16',
  '#35373B',
  '#A8C7FA',
  '#2F5FD0',
  '#8FCF9B',
  '#5B3FA0',
];

const clamp = (n: number) => Math.min(1, Math.max(0, n));

function toHex(rgb: number[]): string {
  return `#${rgb
    .map(c => Math.round(c).toString(16).padStart(2, '0'))
    .join('')}`.toUpperCase();
}

function toRgb(hex: string): number[] {
  return [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
}

/** Hue is 0 to 360, saturation and lightness are 0 to 1. */
function hslToHex(h: number, s: number, l: number): string {
  const a = s * Math.min(l, 1 - l);
  return toHex(
    [0, 8, 4].map(n => {
      const k = (n + h / 30) % 12;
      return 255 * (l - a * Math.max(-1, Math.min(k - 3, 9 - k, 1)));
    }),
  );
}

/** Where a color sits on the spectrum: hue across, light to dark down. */
function spectrumSpot(hex: string): { x: number; y: number } {
  const [r, g, b] = toRgb(hex).map(c => c / 255);
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  const d = max - min;
  let h = 0;
  if (d > 0) {
    if (max === r) {
      h = ((g - b) / d + 6) % 6;
    } else if (max === g) {
      h = (b - r) / d + 2;
    } else {
      h = (r - g) / d + 4;
    }
  }
  return { x: h / 6, y: 1 - (max + min) / 2 };
}

const GRID_COLUMNS: { hue: number; saturation: number }[] = [
  { hue: 194, saturation: 1 },
  { hue: 217, saturation: 1 },
  { hue: 253, saturation: 0.85 },
  { hue: 286, saturation: 0.7 },
  { hue: 338, saturation: 0.7 },
  { hue: 10, saturation: 1 },
  { hue: 24, saturation: 1 },
  { hue: 37, saturation: 1 },
  { hue: 45, saturation: 1 },
  { hue: 57, saturation: 1 },
  { hue: 67, saturation: 0.8 },
  { hue: 96, saturation: 0.5 },
];
const GRID_LIGHTNESS = [0.14, 0.2, 0.27, 0.34, 0.42, 0.5, 0.63, 0.76, 0.89];
const GRID = [
  GRID_COLUMNS.map((_, i) => hslToHex(0, 0, 1 - i / 11)),
  ...GRID_LIGHTNESS.map(l =>
    GRID_COLUMNS.map(c => hslToHex(c.hue, c.saturation, l)),
  ),
];
const HUE_STOPS = [0, 60, 120, 180, 240, 300, 360];

type DragAreaProps = {
  height: number;
  label: string;
  onDrag: (x: number, y: number) => void;
  onEnd?: () => void;
  onStep?: (direction: 1 | -1) => void;
  valueText?: string;
  children: (width: number) => React.ReactNode;
};

/** Reports where the finger is, from 0 to 1 across and down. */
export function DragArea({
  height,
  label,
  onDrag,
  onEnd,
  onStep,
  valueText,
  children,
}: DragAreaProps) {
  const [width, setWidth] = useState(0);
  const report = (x: number, y: number) => {
    if (width > 0) {
      onDrag(clamp(x / width), clamp(y / height));
    }
  };

  return (
    <View
      accessible
      accessibilityLabel={label}
      accessibilityRole={onStep ? 'adjustable' : undefined}
      accessibilityValue={valueText ? { text: valueText } : undefined}
      accessibilityActions={
        onStep ? [{ name: 'increment' }, { name: 'decrement' }] : undefined
      }
      onAccessibilityAction={e =>
        onStep?.(e.nativeEvent.actionName === 'increment' ? 1 : -1)
      }
      onLayout={e => setWidth(e.nativeEvent.layout.width)}
      onStartShouldSetResponder={() => true}
      onResponderTerminationRequest={() => false}
      onResponderGrant={e => {
        report(e.nativeEvent.locationX, e.nativeEvent.locationY);
        // Keeps a list around it from scrolling during the drag.
        return true;
      }}
      onResponderMove={e =>
        report(e.nativeEvent.locationX, e.nativeEvent.locationY)
      }
      onResponderRelease={onEnd}
      onResponderTerminate={onEnd}
      style={{ height }}
    >
      <View pointerEvents="none" style={StyleSheet.absoluteFill}>
        {width > 0 ? children(width) : null}
      </View>
    </View>
  );
}

const GridColors = React.memo(({ width }: { width: number }) => {
  const cellW = width / 12;
  const cellH = AREA_HEIGHT / GRID.length;
  return (
    <Svg width={width} height={AREA_HEIGHT}>
      {GRID.map((row, y) =>
        row.map((color, x) => (
          <Rect
            key={`${x}-${y}`}
            x={x * cellW}
            y={y * cellH}
            width={cellW + 0.5}
            height={cellH + 0.5}
            fill={color}
          />
        )),
      )}
    </Svg>
  );
});

const SpectrumColors = React.memo(({ width }: { width: number }) => {
  return (
    <Svg width={width} height={AREA_HEIGHT}>
      <Defs>
        <LinearGradient id="hue" x1="0" y1="0" x2="1" y2="0">
          {HUE_STOPS.map(h => (
            <Stop key={h} offset={h / 360} stopColor={hslToHex(h, 1, 0.5)} />
          ))}
        </LinearGradient>
        <LinearGradient id="light" x1="0" y1="0" x2="0" y2="1">
          <Stop offset="0" stopColor="#FFFFFF" stopOpacity="1" />
          <Stop offset="0.5" stopColor="#FFFFFF" stopOpacity="0" />
          <Stop offset="0.5" stopColor="#000000" stopOpacity="0" />
          <Stop offset="1" stopColor="#000000" stopOpacity="1" />
        </LinearGradient>
      </Defs>
      <Rect width={width} height={AREA_HEIGHT} fill="url(#hue)" />
      <Rect width={width} height={AREA_HEIGHT} fill="url(#light)" />
    </Svg>
  );
});

/** A bottom sheet with a color grid, a spectrum and red, green and blue sliders. */
export function ColorPicker({
  title,
  value,
  warning,
  onChange,
  onClose,
}: ColorPickerProps) {
  const theme = useAppTheme();
  const insets = useSafeAreaInsets();
  const styles = useMemo(
    () => makeStyles(theme, insets.top, insets.bottom),
    [theme, insets.top, insets.bottom],
  );
  const [tab, setTab] = useState<(typeof TABS)[number]>('Grid');
  const [typed, setTyped] = useState<string | null>(null);
  // White, black and grays have no hue, so remember where the finger was.
  const [spot, setSpot] = useState({ hex: '', x: 0, y: 0 });

  const pick = (hex: string) => {
    setTyped(null);
    if (hex !== value) {
      onChange(hex);
    }
  };

  const typeCode = (text: string) => {
    setTyped(text);
    const code = text.replace('#', '');
    if (/^[0-9a-f]{6}$/i.test(code)) {
      onChange(`#${code.toUpperCase()}`);
    }
  };

  const renderGrid = () => (
    <DragArea
      height={AREA_HEIGHT}
      label="Color grid. With a screen reader, use the Sliders tab."
      onDrag={(x, y) =>
        pick(
          GRID[Math.min(GRID.length - 1, Math.floor(y * GRID.length))][
            Math.min(11, Math.floor(x * 12))
          ],
        )
      }
    >
      {width => {
        const row = GRID.findIndex(r => r.includes(value));
        const cellH = AREA_HEIGHT / GRID.length;
        return (
          <>
            <View style={styles.area}>
              <GridColors width={width} />
            </View>
            {row >= 0 ? (
              <View
                style={[
                  styles.cellMarker,
                  {
                    left: (GRID[row].indexOf(value) * width) / 12 - 3,
                    top: row * cellH - 3,
                    width: width / 12 + 6,
                    height: cellH + 6,
                    backgroundColor: value,
                  },
                ]}
              />
            ) : null}
          </>
        );
      }}
    </DragArea>
  );

  const renderSpectrum = () => {
    const at = spot.hex === value ? spot : spectrumSpot(value);
    return (
      <DragArea
        height={AREA_HEIGHT}
        label="Color spectrum. With a screen reader, use the Sliders tab."
        onDrag={(x, y) => {
          const hex = hslToHex(x * 360, 1, 1 - y);
          setSpot({ hex, x, y });
          pick(hex);
        }}
      >
        {width => (
          <>
            <View style={styles.area}>
              <SpectrumColors width={width} />
            </View>
            <View
              style={[
                styles.knob,
                {
                  left: at.x * width - 14,
                  top: at.y * AREA_HEIGHT - 14,
                  backgroundColor: value,
                },
              ]}
            />
          </>
        )}
      </DragArea>
    );
  };

  const renderSliders = () => {
    const rgb = toRgb(value);
    const withChannel = (i: number, amount: number) =>
      toHex(rgb.map((c, n) => (n === i ? amount : c)));
    return (
      <View style={styles.sliders}>
        {CHANNELS.map((name, i) => (
          <View key={name}>
            <View style={styles.sliderHeader}>
              <Text
                variant="labelSmall"
                maxFontSizeMultiplier={1.2}
                style={styles.sliderLabel}
              >
                {name}
              </Text>
              <Text
                variant="labelSmall"
                maxFontSizeMultiplier={1.2}
                style={styles.sliderLabel}
              >
                {rgb[i]}
              </Text>
            </View>
            <DragArea
              height={44}
              label={name}
              valueText={String(rgb[i])}
              onDrag={x => pick(withChannel(i, Math.round(x * 255)))}
              onStep={d =>
                pick(withChannel(i, clamp((rgb[i] + d * 5) / 255) * 255))
              }
            >
              {width => (
                <>
                  <View style={styles.track}>
                    <Svg width={width} height={28}>
                      <Defs>
                        <LinearGradient id={name} x1="0" y1="0" x2="1" y2="0">
                          <Stop offset="0" stopColor={withChannel(i, 0)} />
                          <Stop offset="1" stopColor={withChannel(i, 255)} />
                        </LinearGradient>
                      </Defs>
                      <Rect width={width} height={28} fill={`url(#${name})`} />
                    </Svg>
                  </View>
                  <View
                    style={[
                      styles.knob,
                      styles.sliderKnob,
                      {
                        left: (rgb[i] / 255) * (width - 28),
                        backgroundColor: value,
                      },
                    ]}
                  />
                </>
              )}
            </DragArea>
          </View>
        ))}
      </View>
    );
  };

  return (
    <Modal
      transparent
      animationType="slide"
      statusBarTranslucent
      navigationBarTranslucent
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView behavior="padding" style={styles.screen}>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Close color picker"
          onPress={onClose}
          style={styles.fill}
        />
        <ScrollView
          bounces={false}
          keyboardShouldPersistTaps="handled"
          style={styles.sheet}
          contentContainerStyle={styles.sheetContent}
        >
          <View style={styles.handle} />
          <View style={styles.header}>
            <Text
              variant="titleLarge"
              accessibilityRole="header"
              maxFontSizeMultiplier={1.3}
              style={styles.title}
            >
              {title}
            </Text>
            <Text
              variant="labelSmall"
              accessibilityLiveRegion="polite"
              maxFontSizeMultiplier={1.2}
              style={styles.warning}
            >
              {warning}
            </Text>
            <Pressable
              onPress={onClose}
              accessibilityRole="button"
              accessibilityLabel="Close"
              style={({ pressed }) => [
                styles.closeBtn,
                pressed && styles.pressed,
              ]}
            >
              <Icon
                name="close"
                color={theme.colors.onSurfaceVariant}
                size={20}
                strokeWidth={2.4}
              />
            </Pressable>
          </View>

          <View accessibilityRole="tablist" style={styles.tabs}>
            {TABS.map(name => {
              const selected = tab === name;
              return (
                <Pressable
                  key={name}
                  onPress={() => setTab(name)}
                  accessibilityRole="tab"
                  accessibilityState={{ selected }}
                  style={[styles.tab, selected && styles.tabSelected]}
                >
                  <Text
                    variant="labelMedium"
                    maxFontSizeMultiplier={1.2}
                    style={selected ? styles.tabTextSelected : styles.tabText}
                  >
                    {name}
                  </Text>
                </Pressable>
              );
            })}
          </View>

          <View style={styles.areaWrap}>
            {tab === 'Grid' ? renderGrid() : null}
            {tab === 'Spectrum' ? renderSpectrum() : null}
            {tab === 'Sliders' ? renderSliders() : null}
          </View>

          <View style={styles.bottomRow}>
            <View style={styles.currentCol}>
              <View style={[styles.current, { backgroundColor: value }]} />
              <TextInput
                value={typed ?? value}
                onChangeText={typeCode}
                onBlur={() => setTyped(null)}
                accessibilityLabel="Color code"
                autoCapitalize="characters"
                autoCorrect={false}
                maxLength={7}
                maxFontSizeMultiplier={1.2}
                returnKeyType="done"
                style={styles.code}
              />
            </View>
            <View style={styles.readyMade}>
              {READY_MADE.map(color => (
                <Pressable
                  key={color}
                  onPress={() => pick(color)}
                  accessibilityRole="button"
                  accessibilityLabel={`Color ${color}`}
                  accessibilityState={{ selected: color === value }}
                  style={styles.dotTarget}
                >
                  <View
                    style={[styles.dotRing, color === value && styles.dotOn]}
                  >
                    <View style={[styles.dot, { backgroundColor: color }]} />
                  </View>
                </Pressable>
              ))}
            </View>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const makeStyles = (theme: AppTheme, topInset: number, bottomInset: number) =>
  StyleSheet.create({
    screen: {
      flex: 1,
      paddingTop: topInset,
    },
    fill: {
      flex: 1,
    },
    sheet: {
      flexGrow: 0,
      backgroundColor: theme.colors.background,
      borderTopLeftRadius: 20,
      borderTopRightRadius: 20,
      borderWidth: 1,
      borderBottomWidth: 0,
      borderColor: theme.colors.outline,
    },
    sheetContent: {
      paddingHorizontal: 20,
      paddingTop: 8,
      paddingBottom: bottomInset + 12,
      gap: 12,
    },
    handle: {
      alignSelf: 'center',
      width: 36,
      height: 4,
      borderRadius: 2,
      backgroundColor: theme.colors.outline,
    },
    header: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
    },
    title: {
      color: theme.colors.onBackground,
    },
    warning: {
      flex: 1,
      color: theme.colors.error,
    },
    closeBtn: {
      width: 44,
      height: 44,
      marginRight: -10,
      alignItems: 'center',
      justifyContent: 'center',
    },
    pressed: {
      opacity: 0.6,
    },
    tabs: {
      flexDirection: 'row',
      borderRadius: 11,
      padding: 2,
      backgroundColor: theme.colors.surfaceVariant,
      borderWidth: 1,
      borderColor: theme.colors.outline,
    },
    tab: {
      flex: 1,
      height: 44,
      borderRadius: 9,
      alignItems: 'center',
      justifyContent: 'center',
    },
    tabSelected: {
      backgroundColor: theme.colors.primary,
    },
    tabText: {
      color: theme.colors.onSurfaceVariant,
    },
    tabTextSelected: {
      color: theme.colors.onPrimary,
    },
    areaWrap: {
      minHeight: AREA_HEIGHT,
      justifyContent: 'center',
    },
    area: {
      borderRadius: 12,
      overflow: 'hidden',
    },
    cellMarker: {
      position: 'absolute',
      borderRadius: 5,
      borderWidth: 3,
      borderColor: '#FFFFFF',
      elevation: 4,
    },
    knob: {
      position: 'absolute',
      width: 28,
      height: 28,
      borderRadius: 14,
      borderWidth: 3,
      borderColor: '#FFFFFF',
      elevation: 4,
    },
    sliderKnob: {
      top: 8,
    },
    sliders: {
      gap: 4,
    },
    sliderHeader: {
      flexDirection: 'row',
      justifyContent: 'space-between',
    },
    sliderLabel: {
      color: theme.colors.onSurfaceVariant,
    },
    track: {
      marginTop: 8,
      height: 28,
      borderRadius: 14,
      overflow: 'hidden',
    },
    bottomRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 14,
      paddingTop: 12,
      borderTopWidth: 1,
      borderTopColor: theme.colors.outline,
    },
    currentCol: {
      width: 100,
      gap: 6,
    },
    current: {
      height: 40,
      borderRadius: 10,
      borderWidth: 1,
      borderColor: theme.colors.outline,
    },
    code: {
      height: 44,
      paddingVertical: 0,
      paddingHorizontal: 8,
      textAlign: 'center',
      borderRadius: 10,
      borderWidth: 1,
      borderColor: theme.colors.outline,
      backgroundColor: theme.colors.surface,
      color: theme.colors.onSurface,
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
      fontSize: 15,
    },
    readyMade: {
      flex: 1,
      flexDirection: 'row',
      flexWrap: 'wrap',
    },
    dotTarget: {
      width: '20%',
      height: 45,
      alignItems: 'center',
      justifyContent: 'center',
    },
    dotRing: {
      padding: 3,
      borderRadius: 20,
      borderWidth: 2,
      borderColor: 'transparent',
    },
    dotOn: {
      borderColor: theme.colors.secondary,
    },
    dot: {
      width: 28,
      height: 28,
      borderRadius: 14,
      borderWidth: 1,
      borderColor: theme.colors.outline,
    },
  });
