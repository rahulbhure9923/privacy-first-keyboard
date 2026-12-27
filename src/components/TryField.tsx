import React, { useMemo } from 'react';
import { StyleSheet, TextInput } from 'react-native';
import { FontFamily, useAppTheme, type AppTheme } from '../theme';

/** Opens the real keyboard, so the user sees their settings on it. */
export function TryField() {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme), [theme]);

  return (
    <TextInput
      autoFocus
      autoCorrect={false}
      autoComplete="off"
      importantForAutofill="no"
      accessibilityLabel="Try typing"
      placeholder="Type here to try it"
      placeholderTextColor={theme.colors.onSurfaceVariant}
      style={styles.field}
    />
  );
}

const makeStyles = (theme: AppTheme) =>
  StyleSheet.create({
    field: {
      minHeight: 50,
      paddingHorizontal: 14,
      borderRadius: 12,
      borderWidth: 2,
      borderColor: theme.colors.secondary,
      backgroundColor: theme.colors.surface,
      color: theme.colors.onSurface,
      fontFamily: FontFamily.medium,
      fontSize: 17,
    },
  });
