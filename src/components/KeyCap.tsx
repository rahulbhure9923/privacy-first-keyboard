import React from 'react';
import { Animated, Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { FontFamily } from '../theme';

export type KeyOpacity = number | Animated.AnimatedInterpolation<number>;

type KeyCapProps = {
  label?: string;
  children?: React.ReactNode;
  width: number;
  height: number;
  backgroundColor: string;
  /** Fades only the key's background, so its letter stays solid. */
  backgroundOpacity?: KeyOpacity;
  textColor: string;
  edgeColor?: string;
  rimColor?: string;
  fontSize?: number;
  dotColor?: string;
  swapTarget?: string;
  swapTargetColor?: string;
  accessibilityLabel: string;
  onPress: () => void;
};

type KeyBackgroundProps = {
  color: string;
  opacity: KeyOpacity;
  radius?: number;
  rimColor?: string;
};

export function KeyBackground({
  color,
  opacity,
  radius = 7,
  rimColor,
}: KeyBackgroundProps) {
  return (
    <>
      <Animated.View
        // A new view, or it would keep the last opacity the slider gave it.
        key={typeof opacity === 'number' ? 'still' : 'live'}
        pointerEvents="none"
        style={[
          StyleSheet.absoluteFill,
          { backgroundColor: color, opacity, borderRadius: radius },
        ]}
      />
      {rimColor ? (
        <View
          pointerEvents="none"
          style={[
            styles.rim,
            { borderColor: rimColor, borderRadius: radius },
          ]}
        />
      ) : null}
    </>
  );
}

export function KeyCap({
  label,
  children,
  width,
  height,
  backgroundColor,
  backgroundOpacity = 1,
  textColor,
  edgeColor = 'rgba(107,95,85,0.42)',
  rimColor,
  fontSize = 21,
  dotColor,
  swapTarget,
  swapTargetColor,
  accessibilityLabel,
  onPress,
}: KeyCapProps) {
  return (
    <View style={styles.wrapper}>
      <View
        style={[
          styles.edge,
          { width, backgroundColor: edgeColor },
        ]}
      >
        <Pressable
          onPress={onPress}
          accessibilityRole="button"
          accessibilityLabel={accessibilityLabel}
          style={[
            styles.key,
            {
              width,
              height,
            },
          ]}
        >
          <KeyBackground
            color={backgroundColor}
            opacity={backgroundOpacity}
            rimColor={rimColor}
          />
          {children ?? (
            <Text
              maxFontSizeMultiplier={1.1}
              style={[
                styles.label,
                { color: textColor, fontSize },
              ]}
            >
              {label}
            </Text>
          )}
          {dotColor ? (
            <View
              pointerEvents="none"
              style={[styles.dot, { backgroundColor: dotColor }]}
            />
          ) : null}
          {swapTarget ? (
            <Text
              maxFontSizeMultiplier={1.0}
              pointerEvents="none"
              style={[styles.swapTarget, { color: swapTargetColor ?? textColor }]}
            >
              {swapTarget}
            </Text>
          ) : null}
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrapper: {
    position: 'relative',
  },
  edge: {
    borderRadius: 7,
    paddingBottom: 2,
  },
  key: {
    borderRadius: 7,
    alignItems: 'center',
    justifyContent: 'center',
    position: 'relative',
  },
  rim: {
    ...StyleSheet.absoluteFill,
    borderWidth: 1,
  },
  label: {
    fontFamily: FontFamily.medium,
    fontWeight: 'normal',
    lineHeight: 24,
  },
  dot: {
    position: 'absolute',
    top: 4,
    right: 4,
    width: 6,
    height: 6,
    borderRadius: 3,
  },
  swapTarget: {
    position: 'absolute',
    top: 3,
    right: 4,
    fontFamily: FontFamily.bold,
    fontWeight: 'normal',
    fontSize: 12,
    lineHeight: 14,
  },
});
