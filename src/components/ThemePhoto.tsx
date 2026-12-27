import React from 'react';
import { Animated, StyleSheet, View } from 'react-native';
import { luminance, type KeyboardTheme } from '../theme';

type ThemePhotoProps = {
  theme: KeyboardTheme;
  width: number;
  height: number;
  /** Moves the photo during a drag, without drawing everything again. */
  livePosition?: Animated.Value;
};

/** Fills the space with the theme's photo, the same way the real keyboard does. */
export function ThemePhoto({
  theme,
  width,
  height,
  livePosition,
}: ThemePhotoProps) {
  if (!theme.photo) {
    return null;
  }
  const ratio = theme.photoRatio ?? 1;
  const position = theme.photoPosition ?? 0.5;
  const imageWidth = Math.max(width, height * ratio);
  const imageHeight = Math.max(height, width / ratio);
  const shift = (room: number) =>
    livePosition
      ? livePosition.interpolate({ inputRange: [0, 1], outputRange: [0, room] })
      : room * position;
  const shade =
    luminance(theme.text) > 0.5 ? 'rgba(0,0,0,0.25)' : 'rgba(255,255,255,0.25)';

  return (
    <View pointerEvents="none" style={[styles.clip, { width, height }]}>
      <Animated.Image
        source={{ uri: `file://${theme.photo}` }}
        accessible={false}
        style={{
          width: imageWidth,
          height: imageHeight,
          transform: [
            { translateX: shift(width - imageWidth) },
            { translateY: shift(height - imageHeight) },
          ],
        }}
      />
      <View style={[StyleSheet.absoluteFill, { backgroundColor: shade }]} />
    </View>
  );
}

const styles = StyleSheet.create({
  clip: {
    position: 'absolute',
    left: 0,
    top: 0,
    overflow: 'hidden',
  },
});
