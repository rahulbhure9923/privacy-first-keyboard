import React from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { FontFamily } from '../theme';

type KeyCapProps = {
  label?: string;
  children?: React.ReactNode;
  width: number;
  height: number;
  backgroundColor: string;
  textColor: string;
  edgeColor?: string;
  fontSize?: number;
  dotColor?: string;
  swapTarget?: string;
  swapTargetColor?: string;
  accessibilityLabel: string;
  onPress: () => void;
};

export function KeyCap({
  label,
  children,
  width,
  height,
  backgroundColor,
  textColor,
  edgeColor = 'rgba(107,95,85,0.42)',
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
              backgroundColor,
            },
          ]}
        >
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
