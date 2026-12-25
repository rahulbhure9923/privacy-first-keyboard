import React, { useMemo } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';
import { Icon } from './Icon';

type AppBarProps = {
  title: string;
  onBack: () => void;
};

export function AppBar({ title, onBack }: AppBarProps) {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme), [theme]);

  return (
    <View style={styles.container}>
      <Pressable
        onPress={onBack}
        hitSlop={6}
        accessibilityRole="button"
        accessibilityLabel="Back"
        style={({ pressed }) => [styles.backBtn, pressed && styles.pressed]}
      >
        <Icon
          name="chevronLeft"
          color={theme.colors.onBackground}
          size={20}
          strokeWidth={2.4}
        />
      </Pressable>
      <Text
        variant="headlineMedium"
        maxFontSizeMultiplier={1.3}
        style={styles.title}
      >
        {title}
      </Text>
    </View>
  );
}

const makeStyles = (theme: AppTheme) =>
  StyleSheet.create({
    container: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 12,
      paddingTop: 12,
      paddingHorizontal: 20,
      paddingBottom: 4,
    },
    backBtn: {
      width: 38,
      height: 38,
      alignItems: 'center',
      justifyContent: 'center',
      borderRadius: 10,
      backgroundColor: theme.colors.surface,
      borderWidth: 1,
      borderColor: theme.colors.outline,
    },
    pressed: {
      backgroundColor: theme.colors.surfaceVariant,
      opacity: 0.85,
    },
    title: {
      color: theme.colors.onBackground,
    },
  });
