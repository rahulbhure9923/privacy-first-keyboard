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
        accessibilityRole="button"
        accessibilityLabel="Back"
        style={({ pressed }) => [styles.backBtn, pressed && styles.pressed]}
      >
        <Icon
          name="chevronLeft"
          color={theme.colors.onBackground}
          size={24}
          strokeWidth={2.2}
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
      gap: 4,
      paddingTop: 12,
      paddingRight: 20,
      paddingLeft: 8,
    },
    backBtn: {
      width: 44,
      height: 44,
      alignItems: 'center',
      justifyContent: 'center',
      borderRadius: 10,
    },
    pressed: {
      opacity: 0.65,
    },
    title: {
      color: theme.colors.onBackground,
    },
  });
