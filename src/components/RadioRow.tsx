import React, { useMemo } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';

type RadioRowProps = {
  title: string;
  subtitle: string;
  selected: boolean;
  onPress: () => void;
};

export function RadioRow({ title, subtitle, selected, onPress }: RadioRowProps) {
  const theme = useAppTheme();
  const styles = useMemo(
    () => makeStyles(theme, selected),
    [theme, selected],
  );

  return (
    <Pressable
      onPress={onPress}
      accessibilityRole="radio"
      accessibilityState={{ checked: selected }}
      accessibilityLabel={`${title}. ${subtitle}`}
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      <View style={styles.circle} accessible={false} />
      <View style={styles.textCol}>
        <Text
          variant="titleMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.title}
        >
          {title}
        </Text>
        <Text
          variant="bodySmall"
          maxFontSizeMultiplier={1.3}
          style={styles.subtitle}
        >
          {subtitle}
        </Text>
      </View>
    </Pressable>
  );
}

const makeStyles = (theme: AppTheme, selected: boolean) =>
  StyleSheet.create({
    row: {
      minHeight: 50,
      paddingVertical: 5,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
    },
    pressed: {
      opacity: 0.75,
    },
    circle: {
      width: 22,
      height: 22,
      borderRadius: 11,
      backgroundColor: theme.colors.surface,
      borderWidth: selected ? 7 : 2,
      borderColor: selected
        ? theme.colors.tertiary
        : theme.colors.onSurfaceVariant,
    },
    textCol: {
      flex: 1,
      gap: 3,
    },
    title: {
      color: theme.colors.onBackground,
      fontSize: 16,
      lineHeight: 19,
    },
    subtitle: {
      color: theme.colors.onSurfaceVariant,
      lineHeight: 18,
    },
  });
