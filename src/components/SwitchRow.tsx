import React, { useMemo } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';

type SwitchRowProps = {
  label: string;
  subtitle?: string;
  checked: boolean;
  onToggle: () => void;
  accessibilityLabel?: string;
};

export function SwitchRow({
  label,
  subtitle,
  checked,
  onToggle,
  accessibilityLabel,
}: SwitchRowProps) {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme, checked), [theme, checked]);

  return (
    <Pressable
      onPress={onToggle}
      accessibilityRole="switch"
      accessibilityLabel={accessibilityLabel ?? label}
      accessibilityState={{ checked }}
      style={styles.row}
    >
      <View style={styles.textCol}>
        <Text
          variant="titleMedium"
          maxFontSizeMultiplier={1.3}
          style={styles.label}
        >
          {label}
        </Text>
        {subtitle ? (
          <Text
            variant="bodySmall"
            maxFontSizeMultiplier={1.3}
            style={styles.subtitle}
          >
            {subtitle}
          </Text>
        ) : null}
      </View>
      <View style={styles.switchHit}>
        <View style={styles.track}>
          <View style={styles.knob} />
        </View>
      </View>
    </Pressable>
  );
}

const makeStyles = (theme: AppTheme, checked: boolean) =>
  StyleSheet.create({
    row: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 14,
      minHeight: 44,
    },
    textCol: {
      flex: 1,
      gap: 3,
    },
    label: {
      color: theme.colors.onBackground,
    },
    subtitle: {
      color: theme.colors.onSurfaceVariant,
      lineHeight: 19,
    },
    switchHit: {
      width: 56,
      height: 44,
      alignItems: 'flex-end',
      justifyContent: 'center',
    },
    track: {
      width: 52,
      height: 30,
      borderRadius: 15,
      backgroundColor: checked
        ? theme.colors.tertiary
        : theme.colors.onSurfaceVariant,
      padding: 4,
      flexDirection: 'row',
      justifyContent: checked ? 'flex-end' : 'flex-start',
      alignItems: 'center',
    },
    knob: {
      width: 22,
      height: 22,
      borderRadius: 11,
      backgroundColor: theme.colors.onTertiary,
    },
  });
