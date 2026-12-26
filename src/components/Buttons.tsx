import React, { useMemo } from 'react';
import { Pressable, StyleSheet, View, type ViewStyle } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';

type ButtonProps = {
  label: string;
  onPress: () => void;
  height?: number;
  style?: ViewStyle;
};

export function PrimaryButton({
  label,
  onPress,
  height = 56,
  style,
}: ButtonProps) {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme, height), [theme, height]);

  return (
    <View style={[styles.primaryEdge, style]}>
      <Pressable
        onPress={onPress}
        accessibilityRole="button"
        accessibilityLabel={label}
        style={({ pressed }) => [
          styles.primaryBtn,
          pressed && styles.primaryPressed,
        ]}
      >
        <Text
          variant="labelLarge"
          maxFontSizeMultiplier={1.3}
          style={styles.primaryText}
        >
          {label}
        </Text>
      </Pressable>
    </View>
  );
}

export function SecondaryButton({
  label,
  onPress,
  height = 56,
  style,
}: ButtonProps) {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme, height), [theme, height]);

  return (
    <View style={[styles.secondaryEdge, style]}>
      <Pressable
        onPress={onPress}
        accessibilityRole="button"
        accessibilityLabel={label}
        style={({ pressed }) => [
          styles.secondaryBtn,
          pressed && styles.secondaryPressed,
        ]}
      >
        <Text
          variant="labelLarge"
          maxFontSizeMultiplier={1.3}
          style={styles.secondaryText}
        >
          {label}
        </Text>
      </Pressable>
    </View>
  );
}

const makeStyles = (theme: AppTheme, height: number) =>
  StyleSheet.create({
    primaryEdge: {
      borderRadius: 10,
      backgroundColor: 'rgba(36,27,20,0.35)',
      paddingBottom: 3,
    },
    primaryBtn: {
      height,
      borderRadius: 10,
      backgroundColor: theme.colors.primary,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 14,
    },
    primaryPressed: {
      opacity: 0.88,
    },
    primaryText: {
      color: theme.colors.onPrimary,
    },
    secondaryEdge: {
      borderRadius: 10,
      backgroundColor: 'rgba(107,95,85,0.42)',
      paddingBottom: 3,
    },
    secondaryBtn: {
      height,
      borderRadius: 10,
      backgroundColor: theme.colors.surface,
      alignItems: 'center',
      justifyContent: 'center',
      paddingHorizontal: 14,
    },
    secondaryPressed: {
      backgroundColor: theme.colors.surfaceVariant,
    },
    secondaryText: {
      color: theme.colors.onSurface,
    },
  });
