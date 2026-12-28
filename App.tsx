import React, { useMemo } from 'react';
import { StatusBar, useColorScheme } from 'react-native';
import { CommonActions, NavigationContainer } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { PaperProvider } from 'react-native-paper';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import {
  KeyboardSettingsProvider,
  useKeyboardSettings,
} from './src/hooks/useKeyboardSettings';
import type { RootStackParamList } from './src/navigation/types';
import { CreateThemeScreen } from './src/screens/CreateThemeScreen';
import { MenuScreen } from './src/screens/MenuScreen';
import { PreferencesScreen } from './src/screens/PreferencesScreen';
import { Setup1Screen } from './src/screens/Setup1Screen';
import { Setup2Screen } from './src/screens/Setup2Screen';
import { Setup3Screen } from './src/screens/Setup3Screen';
import { ShuffleScreen } from './src/screens/ShuffleScreen';
import { SwapsScreen } from './src/screens/SwapsScreen';
import { ThemesScreen } from './src/screens/ThemesScreen';
import { TryScreen } from './src/screens/TryScreen';
import { getTheme } from './src/theme';

const Stack = createNativeStackNavigator<RootStackParamList>();

// The keyboard's Themes and Settings buttons open the app with these links.
const linking = {
  prefixes: ['privacykeyboard://'],
  config: {
    initialRouteName: 'Menu' as const,
    screens: { Menu: 'menu', Themes: 'themes' },
  },
  // Go back to the screen if it is already open, instead of opening it twice.
  getActionFromState: (state: { routes: { name: string }[] }) =>
    CommonActions.navigate(
      state.routes[state.routes.length - 1].name,
      undefined,
      { pop: true },
    ),
};

function AppNavigator() {
  const { setupCompleted } = useKeyboardSettings();

  return (
    <NavigationContainer linking={{ ...linking, enabled: setupCompleted }}>
      <Stack.Navigator
        initialRouteName={setupCompleted ? 'Menu' : 'Setup1'}
        screenOptions={{ headerShown: false }}
      >
        <Stack.Screen name="Setup1" component={Setup1Screen} />
        <Stack.Screen name="Setup2" component={Setup2Screen} />
        <Stack.Screen name="Setup3" component={Setup3Screen} />
        <Stack.Screen name="Menu" component={MenuScreen} />
        <Stack.Screen name="Swaps" component={SwapsScreen} />
        <Stack.Screen name="Shuffle" component={ShuffleScreen} />
        <Stack.Screen name="Themes" component={ThemesScreen} />
        <Stack.Screen name="CreateTheme" component={CreateThemeScreen} />
        <Stack.Screen name="Preferences" component={PreferencesScreen} />
        <Stack.Screen name="Try" component={TryScreen} />
      </Stack.Navigator>
    </NavigationContainer>
  );
}

export default function App() {
  const systemColorScheme = useColorScheme();
  const isDark = systemColorScheme === 'dark';
  const theme = useMemo(() => getTheme(isDark), [isDark]);

  return (
    <SafeAreaProvider>
      <PaperProvider theme={theme}>
        <StatusBar barStyle={isDark ? 'light-content' : 'dark-content'} />
        <KeyboardSettingsProvider>
          <AppNavigator />
        </KeyboardSettingsProvider>
      </PaperProvider>
    </SafeAreaProvider>
  );
}
