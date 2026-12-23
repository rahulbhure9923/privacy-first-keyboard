import React, { useMemo } from 'react';
import { StyleSheet, View } from 'react-native';
import { Text } from 'react-native-paper';
import { useAppTheme, type AppTheme } from '../theme';
import { Icon } from './Icon';

type StepProgressProps = {
  currentStep: 1 | 2 | 3;
};

export function StepProgress({ currentStep }: StepProgressProps) {
  const theme = useAppTheme();
  const styles = useMemo(() => makeStyles(theme), [theme]);

  return (
    <View style={styles.row}>
      {([1, 2, 3] as const).map(step => {
        const done = step < currentStep;
        const active = step === currentStep;

        if (done) {
          return (
            <View key={step} style={styles.doneEdge} accessible={false}>
              <View style={styles.doneBox}>
                <Icon
                  name="check"
                  color={theme.colors.onSurface}
                  size={18}
                  strokeWidth={2.6}
                />
              </View>
            </View>
          );
        }

        if (active) {
          return (
            <View key={step} style={styles.activeEdge} accessible={false}>
              <View style={styles.activeBox}>
                <Text
                  variant="titleMedium"
                  maxFontSizeMultiplier={1.2}
                  style={styles.activeNum}
                >
                  {step}
                </Text>
              </View>
            </View>
          );
        }

        return (
          <View key={step} style={styles.upcomingBox} accessible={false}>
            <Text
              variant="titleMedium"
              maxFontSizeMultiplier={1.2}
              style={styles.upcomingNum}
            >
              {step}
            </Text>
          </View>
        );
      })}
      <Text
        variant="labelSmall"
        maxFontSizeMultiplier={1.3}
        style={styles.stepLabel}
      >
        Step {currentStep} of 3
      </Text>
    </View>
  );
}

const makeStyles = (theme: AppTheme) =>
  StyleSheet.create({
    row: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 7,
    },
    doneEdge: {
      borderRadius: 8,
      backgroundColor: 'rgba(107,95,85,0.42)',
      paddingBottom: 2,
    },
    doneBox: {
      width: 34,
      height: 36,
      borderRadius: 8,
      backgroundColor: theme.colors.surface,
      alignItems: 'center',
      justifyContent: 'center',
    },
    activeEdge: {
      borderRadius: 8,
      backgroundColor: 'rgba(107,95,85,0.45)',
      paddingBottom: 2,
    },
    activeBox: {
      width: 34,
      height: 36,
      borderRadius: 8,
      backgroundColor: theme.colors.primary,
      alignItems: 'center',
      justifyContent: 'center',
    },
    activeNum: {
      color: theme.colors.onPrimary,
      fontSize: 16,
    },
    upcomingBox: {
      width: 34,
      height: 36,
      borderRadius: 8,
      backgroundColor: theme.colors.surfaceVariant,
      alignItems: 'center',
      justifyContent: 'center',
    },
    upcomingNum: {
      color: theme.colors.onSurfaceVariant,
      fontSize: 16,
    },
    stepLabel: {
      marginLeft: 7,
      color: theme.colors.onSurfaceVariant,
    },
  });
