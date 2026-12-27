import type { NativeStackScreenProps } from '@react-navigation/native-stack';

export type RootStackParamList = {
  Setup1: undefined;
  Setup2: undefined;
  Setup3: undefined;
  Menu: undefined;
  Swaps: undefined;
  Shuffle: undefined;
  Themes: undefined;
  CreateTheme: undefined;
  Preferences: undefined;
  Try: undefined;
};

export type RouteName = keyof RootStackParamList;

export type ScreenProps<T extends RouteName> = NativeStackScreenProps<
  RootStackParamList,
  T
>;
