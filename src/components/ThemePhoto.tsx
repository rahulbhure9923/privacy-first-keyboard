import React from 'react';
import { Animated, StyleSheet, View } from 'react-native';
import Svg, { Defs, RadialGradient, Rect, Stop } from 'react-native-svg';
import { GLASS_GLOW, luminance, type KeyboardTheme } from '../theme';

type ThemePhotoProps = {
  theme: KeyboardTheme;
  width: number;
  height: number;
  /** Moves the photo during a drag, without drawing everything again. */
  livePosition?: Animated.Value;
};

/** The soft blend of colors behind glass keys. Must match GlassBackground in ThemePhotos.kt. */
function GlassBlend({ theme, width, height }: ThemePhotoProps) {
  const glows = [
    { id: 'highlight', color: theme.activeKey, x: 0.85, y: 0, r: 0.75 },
    { id: 'key', color: theme.key, x: 0.1, y: height, r: 0.7 },
  ];
  return (
    <View pointerEvents="none" style={[styles.clip, { width, height }]}>
      <Svg width={width} height={height}>
        <Defs>
          {glows.map(glow => (
            <RadialGradient
              key={glow.id}
              id={glow.id}
              gradientUnits="userSpaceOnUse"
              cx={glow.x * width}
              cy={glow.y}
              r={glow.r * width}
            >
              <Stop
                offset="0"
                stopColor={glow.color}
                stopOpacity={GLASS_GLOW}
              />
              <Stop offset="1" stopColor={glow.color} stopOpacity={0} />
            </RadialGradient>
          ))}
        </Defs>
        <Rect width={width} height={height} fill={theme.tray} />
        {glows.map(glow => (
          <Rect
            key={glow.id}
            width={width}
            height={height}
            fill={`url(#${glow.id})`}
          />
        ))}
      </Svg>
    </View>
  );
}

/** Fills the space with the theme's photo or glass, the same way the real keyboard does. */
export function ThemePhoto({
  theme,
  width,
  height,
  livePosition,
}: ThemePhotoProps) {
  if (!theme.photo) {
    return theme.glass && width > 0 ? (
      <GlassBlend theme={theme} width={width} height={height} />
    ) : null;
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
        blurRadius={theme.glass ? 17 : 0}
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
