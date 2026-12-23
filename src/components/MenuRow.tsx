import React, { useMemo } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';
import { Icon, type IconName } from './Icon';

type MenuRowProps = {
  icon: IconName;
  title: string;
  subtitle: string;
  value?: string;
  showDivider?: boolean;
  onPress: () => void;
};

export function MenuRow({
  icon,
  title,
  subtitle,
  value,
  showDivider = true,
  onPress,
}: MenuRowProps) {
  const theme = useAppTheme();
  const styles = useMemo(
    () => makeStyles(theme, showDivider),
    [theme, showDivider],
  );

  return (
    <Pressable
      onPress={onPress}
      accessibilityRole="button"
      accessibilityLabel={
        value ? `${title}, ${subtitle}, ${value}` : `${title}, ${subtitle}`
      }
      style={({ pressed }) => [styles.row, pressed && styles.pressed]}
    >
      <View style={styles.iconEdge}>
        <View style={styles.iconTile}>
          <Icon
            name={icon}
            color={theme.colors.secondary}
            size={23}
            strokeWidth={2}
          />
        </View>
      </View>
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
      {value ? (
        <Text
          variant="labelSmall"
          maxFontSizeMultiplier={1.3}
          style={styles.value}
        >
          {value}
        </Text>
      ) : null}
      <Icon
        name="chevronRight"
        color={theme.colors.onSurfaceVariant}
        size={18}
        strokeWidth={2.2}
      />
    </Pressable>
  );
}

const makeStyles = (theme: AppTheme, showDivider: boolean) =>
  StyleSheet.create({
    row: {
      height: 88,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 14,
      borderBottomWidth: showDivider ? 1 : 0,
      borderBottomColor: theme.colors.outline,
    },
    pressed: {
      opacity: 0.72,
    },
    iconEdge: {
      borderRadius: 10,
      backgroundColor: 'rgba(107,95,85,0.42)',
      paddingBottom: 2,
    },
    iconTile: {
      width: 46,
      height: 46,
      borderRadius: 10,
      backgroundColor: theme.colors.surface,
      alignItems: 'center',
      justifyContent: 'center',
    },
    textCol: {
      flex: 1,
      minWidth: 0,
      gap: 4,
    },
    title: {
      color: theme.colors.onBackground,
    },
    subtitle: {
      color: theme.colors.onSurfaceVariant,
      lineHeight: 18,
    },
    value: {
      color: theme.colors.secondary,
    },
  });
