import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Animated,
  Easing,
  Pressable,
  StyleSheet,
  useWindowDimensions,
  View,
} from 'react-native';
import {
  DEFAULT_KEY_ORDER,
  KEY_HEIGHT_DP,
  type KeyHeight,
} from '../hooks/useKeyboardSettings';
import {
  FontFamily,
  glassRim,
  keyboardThemes,
  luminance,
  useAppTheme,
  type KeyboardTheme,
} from '../theme';
import { Icon } from './Icon';
import { KeyBackground, KeyCap, type KeyOpacity } from './KeyCap';
import { ThemePhoto } from './ThemePhoto';

const LETTERS = 'abcdefghijklmnopqrstuvwxyz'.split('');
const SYMBOLS = '1234567890@#₹_&-+()*"\':;!?'.split('');

const SIDE_PAD = 5.25;
const KEY_GAP = 5.5;
const ROW_GAP = 9;
const SPECIAL_W = 52;

type KeyboardPreviewProps = {
  order?: string;
  shuffleOn: boolean;
  swapsOn: boolean;
  swaps: Record<string, string>;
  showSwapLetters?: boolean;
  highlightedKey?: string | null;
  theme?: KeyboardTheme;
  keyHeight?: KeyHeight;
  /** Follow a slider during a drag, without drawing every key again. */
  livePhotoPosition?: Animated.Value;
  liveKeyOpacity?: KeyOpacity;
  onKey: (tapped: string, output: string) => void;
  onToggleShuffle: () => void;
  onToggleSwaps: () => void;
};

function getSpot(
  index: number,
  width: number,
  keyW: number,
  step: number,
): { x: number; y: number } {
  if (index < 10) {
    return { x: SIDE_PAD + index * (keyW + KEY_GAP), y: 0 };
  }
  if (index < 19) {
    const row1W = 9 * keyW + 8 * KEY_GAP;
    const row1Left = (width - row1W) / 2;
    return { x: row1Left + (index - 10) * (keyW + KEY_GAP), y: step };
  }
  const row2W = 7 * keyW + 6 * KEY_GAP;
  const row2Left = (width - row2W) / 2;
  return { x: row2Left + (index - 19) * (keyW + KEY_GAP), y: 2 * step };
}

export function KeyboardPreview({
  order = DEFAULT_KEY_ORDER,
  shuffleOn,
  swapsOn,
  swaps,
  showSwapLetters = false,
  highlightedKey = null,
  theme = keyboardThemes.classic,
  keyHeight = 'normal',
  livePhotoPosition,
  liveKeyOpacity,
  onKey,
  onToggleShuffle,
  onToggleSwaps,
}: KeyboardPreviewProps) {
  const appTheme = useAppTheme();
  const { width: windowWidth } = useWindowDimensions();
  const [measuredWidth, setMeasuredWidth] = useState(windowWidth);
  const width = measuredWidth > 0 ? measuredWidth : windowWidth;

  const [shift, setShift] = useState(false);
  const [sym, setSym] = useState(false);
  const [downKey, setDownKey] = useState<string | null>(null);
  const downTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  const h = KEY_HEIGHT_DP[keyHeight];
  const step = h + ROW_GAP;
  const totalHeight = 56 + 4 * h + 3 * ROW_GAP + 12;
  const keyW = (width - 2 * SIDE_PAD - 9 * KEY_GAP) / 10;
  const isSeeThrough = theme.photo || theme.glass;
  const keyOpacity = isSeeThrough
    ? liveKeyOpacity ?? theme.keyOpacity ?? 0.6
    : 1;
  const t = theme;
  const solidEdge =
    luminance(theme.key) < 0.2
      ? 'rgba(0,0,0,0.75)'
      : luminance(t.tray) < 0.3
        ? 'rgba(36,27,20,0.45)'
        : 'rgba(107,95,85,0.42)';
  // The edge lies under the whole key, so it would show through.
  const edgeColor = isSeeThrough ? 'transparent' : solidEdge;
  const rimColor = theme.glass ? glassRim(theme.text) : undefined;

  const positions = useRef<Record<string, Animated.ValueXY>>({});
  if (Object.keys(positions.current).length === 0) {
    LETTERS.forEach(ch => {
      const idx = order.indexOf(ch);
      const spot = getSpot(idx >= 0 ? idx : 0, width, keyW, step);
      positions.current[ch] = new Animated.ValueXY({ x: spot.x, y: spot.y });
    });
  }

  useEffect(() => {
    if (sym) {
      return;
    }
    const anims = LETTERS.map(ch => {
      const idx = order.indexOf(ch);
      const spot = getSpot(idx >= 0 ? idx : 0, width, keyW, step);
      return Animated.timing(positions.current[ch], {
        toValue: { x: spot.x, y: spot.y },
        duration: 260,
        easing: Easing.bezier(0.3, 0.8, 0.3, 1),
        useNativeDriver: true,
      });
    });
    Animated.parallel(anims).start();
  }, [order, width, keyW, step, sym]);

  useEffect(() => {
    return () => {
      if (downTimer.current) {
        clearTimeout(downTimer.current);
      }
    };
  }, []);

  const handlePressChar = (ch: string) => {
    let out = !sym && swapsOn && swaps[ch] ? swaps[ch] : ch;
    if (shift && !sym) {
      out = out.toUpperCase();
    }
    setShift(false);
    setDownKey(ch);
    if (downTimer.current) {
      clearTimeout(downTimer.current);
    }
    downTimer.current = setTimeout(() => setDownKey(null), 130);
    onKey(ch, out);
  };

  const y3 = 2 * step;
  const y4 = 3 * step;

  const commaX = SIDE_PAD + SPECIAL_W + KEY_GAP;
  const globeX = commaX + keyW + KEY_GAP;
  const spaceX = globeX + keyW + KEY_GAP;
  const dotX = width - SIDE_PAD - SPECIAL_W - KEY_GAP - keyW;
  const spaceW = Math.max(60, dotX - KEY_GAP - spaceX);
  const rightSpecialX = width - SIDE_PAD - SPECIAL_W;

  const styles = useMemo(() => makeStyles(totalHeight), [totalHeight]);

  return (
    <View
      onLayout={e => {
        const w = e.nativeEvent.layout.width;
        if (w > 0 && Math.abs(w - measuredWidth) > 0.5) {
          setMeasuredWidth(w);
        }
      }}
      style={[styles.container, { backgroundColor: t.tray }]}
    >
      <ThemePhoto
        theme={theme}
        width={width}
        height={totalHeight}
        livePosition={livePhotoPosition}
      />
      <View style={styles.topBar}>
        <Pressable
          onPress={onToggleShuffle}
          accessibilityRole="button"
          accessibilityLabel="Shuffle keys"
          accessibilityState={{ selected: shuffleOn }}
          style={styles.topBtn}
        >
          <KeyBackground
            color={shuffleOn ? t.activeKey : t.specialKey}
            opacity={shuffleOn ? 1 : keyOpacity}
            radius={9}
            rimColor={rimColor}
          />
          <Icon
            name="shuffle"
            color={shuffleOn ? t.activeText : t.text}
            size={22}
            strokeWidth={2.1}
          />
          {shuffleOn ? (
            <View
              style={[styles.topBtnBar, { backgroundColor: t.activeText }]}
            />
          ) : null}
        </Pressable>

        <Pressable
          onPress={onToggleSwaps}
          accessibilityRole="button"
          accessibilityLabel="Key swaps"
          accessibilityState={{ selected: swapsOn }}
          style={styles.topBtn}
        >
          <KeyBackground
            color={swapsOn ? t.activeKey : t.specialKey}
            opacity={swapsOn ? 1 : keyOpacity}
            radius={9}
            rimColor={rimColor}
          />
          <Icon
            name="swap"
            color={swapsOn ? t.activeText : t.text}
            size={22}
            strokeWidth={2.1}
          />
          {swapsOn ? (
            <View
              style={[styles.topBtnBar, { backgroundColor: t.activeText }]}
            />
          ) : null}
        </Pressable>
      </View>

      <View style={styles.keysArea}>
        {sym
          ? SYMBOLS.map((ch, i) => {
              const spot = getSpot(i, width, keyW, step);
              return (
                <View
                  key={ch}
                  style={[
                    styles.absKey,
                    { transform: [{ translateX: spot.x }, { translateY: spot.y }] },
                  ]}
                >
                  <KeyCap
                    label={ch}
                    width={keyW}
                    height={h}
                    backgroundColor={downKey === ch ? t.specialKey : t.key}
                    backgroundOpacity={keyOpacity}
                    textColor={t.text}
                    edgeColor={edgeColor}
                    rimColor={rimColor}
                    accessibilityLabel={ch}
                    onPress={() => handlePressChar(ch)}
                  />
                </View>
              );
            })
          : LETTERS.map(ch => {
              const swapTo = swapsOn ? swaps[ch] : undefined;
              const isHot = highlightedKey === ch;
              const isDown = downKey === ch;
              const label = shift ? ch.toUpperCase() : ch;
              return (
                <Animated.View
                  key={ch}
                  style={[
                    styles.absKey,
                    isDown ? styles.raisedKey : null,
                    { transform: positions.current[ch].getTranslateTransform() },
                  ]}
                >
                  <KeyCap
                    label={label}
                    width={keyW}
                    height={h}
                    backgroundColor={
                      isHot ? t.activeKey : isDown ? t.specialKey : t.key
                    }
                    backgroundOpacity={isHot ? 1 : keyOpacity}
                    textColor={isHot ? t.activeText : t.text}
                    edgeColor={edgeColor}
                    rimColor={rimColor}
                    dotColor={
                      swapTo && !showSwapLetters
                        ? appTheme.colors.tertiary
                        : undefined
                    }
                    swapTarget={showSwapLetters ? swapTo : undefined}
                    swapTargetColor={
                      isHot ? t.activeText : appTheme.colors.secondary
                    }
                    accessibilityLabel={
                      swapTo ? `${ch}, types ${swapTo}` : ch
                    }
                    onPress={() => handlePressChar(ch)}
                  />
                </Animated.View>
              );
            })}

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: SIDE_PAD }, { translateY: y3 }] },
          ]}
        >
          <KeyCap
            width={SPECIAL_W}
            height={h}
            backgroundColor={shift ? t.activeKey : t.specialKey}
            backgroundOpacity={shift ? 1 : keyOpacity}
            textColor={shift ? t.activeText : t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            accessibilityLabel="Shift"
            onPress={() => setShift(s => !s)}
          >
            <Icon
              name="shift"
              color={shift ? t.activeText : t.text}
              size={22}
              strokeWidth={1.9}
            />
          </KeyCap>
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: rightSpecialX }, { translateY: y3 }] },
          ]}
        >
          <KeyCap
            width={SPECIAL_W}
            height={h}
            backgroundColor={t.specialKey}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            accessibilityLabel="Backspace"
            onPress={() => onKey('back', 'back')}
          >
            <Icon
              name="backspace"
              color={t.text}
              size={23}
              strokeWidth={1.9}
            />
          </KeyCap>
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: SIDE_PAD }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            label={sym ? 'abc' : '123'}
            width={SPECIAL_W}
            height={h}
            backgroundColor={t.specialKey}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            fontSize={15}
            accessibilityLabel="Switch between letters and numbers"
            onPress={() => {
              setSym(s => !s);
              setShift(false);
            }}
          />
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: commaX }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            label=","
            width={keyW}
            height={h}
            backgroundColor={t.specialKey}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            fontSize={20}
            accessibilityLabel="Comma"
            onPress={() => onKey(',', ',')}
          />
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: globeX }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            width={keyW}
            height={h}
            backgroundColor={t.specialKey}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            accessibilityLabel="Switch keyboard"
            onPress={() => {}}
          >
            <Icon name="globe" color={t.text} size={20} strokeWidth={1.9} />
          </KeyCap>
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: spaceX }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            label="English"
            width={spaceW}
            height={h}
            backgroundColor={t.key}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            fontSize={15}
            accessibilityLabel="Space"
            onPress={() => onKey(' ', ' ')}
          />
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: dotX }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            label="."
            width={keyW}
            height={h}
            backgroundColor={t.specialKey}
            backgroundOpacity={keyOpacity}
            textColor={t.text}
            edgeColor={edgeColor}
            rimColor={rimColor}
            fontSize={20}
            accessibilityLabel="Period"
            onPress={() => onKey('.', '.')}
          />
        </View>

        <View
          style={[
            styles.absKey,
            { transform: [{ translateX: rightSpecialX }, { translateY: y4 }] },
          ]}
        >
          <KeyCap
            width={SPECIAL_W}
            height={h}
            backgroundColor={t.activeKey}
            textColor={t.activeText}
            edgeColor={edgeColor}
            rimColor={rimColor}
            accessibilityLabel="Enter"
            onPress={() => onKey('enter', 'enter')}
          >
            <Icon
              name="enter"
              color={t.activeText}
              size={22}
              strokeWidth={2.1}
            />
          </KeyCap>
        </View>
      </View>
    </View>
  );
}

const makeStyles = (totalHeight: number) =>
  StyleSheet.create({
    container: {
      width: '100%',
      height: totalHeight,
      position: 'relative',
    },
    topBar: {
      position: 'absolute',
      left: 5,
      top: 5,
      flexDirection: 'row',
      gap: 6,
      zIndex: 2,
    },
    topBtn: {
      width: 48,
      height: 44,
      borderRadius: 9,
      alignItems: 'center',
      justifyContent: 'center',
      paddingBottom: 3,
      position: 'relative',
    },
    topBtnBar: {
      position: 'absolute',
      bottom: 5,
      left: 17,
      width: 14,
      height: 3,
      borderRadius: 2,
    },
    keysArea: {
      position: 'absolute',
      left: 0,
      right: 0,
      top: 56,
    },
    absKey: {
      position: 'absolute',
      left: 0,
      top: 0,
    },
    raisedKey: {
      zIndex: 20,
    },
    label: {
      fontFamily: FontFamily.medium,
      fontWeight: 'normal',
    },
  });
