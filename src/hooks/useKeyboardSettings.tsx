import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import {
  DeviceEventEmitter,
  NativeModules,
  Platform,
  useColorScheme,
} from 'react-native';
import { createMMKV, deleteMMKV, existsMMKV } from 'react-native-mmkv';
import {
  keyboardThemes,
  type KeyboardTheme,
  type KeyboardThemeChoice,
} from '../theme';

export type ShuffleMode = 'everyKey' | 'onOpen';
export type KeyHeight = 'compact' | 'normal' | 'tall';

export const KEY_HEIGHT_DP: Record<KeyHeight, number> = {
  compact: 40,
  normal: 46,
  tall: 52,
};

export const DEFAULT_KEY_ORDER = 'qwertyuiopasdfghjklzxcvbnm';

export type KeyboardSettings = {
  theme: KeyboardThemeChoice;
  customTheme: KeyboardTheme | null;
  keyHeight: KeyHeight;
  shuffleEnabled: boolean;
  shuffleMode: ShuffleMode;
  swapsEnabled: boolean;
  keyVibrate: boolean;
  keyPopup: boolean;
  keySound: boolean;
  numberRow: boolean;
  swaps: Record<string, string>;
};

const DEFAULT_SETTINGS: KeyboardSettings = {
  theme: 'system',
  customTheme: null,
  keyHeight: 'normal',
  shuffleEnabled: true,
  shuffleMode: 'everyKey',
  swapsEnabled: false,
  keyVibrate: true,
  keyPopup: false,
  keySound: false,
  numberRow: false,
  swaps: {},
};

const STORAGE_KEY = 'keyboard_settings_v1';
const SETUP_DONE_KEY = 'setup_completed_v1';

const LEGACY_STORAGE_ID = 'privacy-keyboard-settings';
const ENCRYPTED_STORAGE_ID = 'privacy-keyboard-settings-v2';

function initStorage() {
  const encryptionKey: string | undefined =
    Platform.OS === 'android'
      ? NativeModules.KeyboardSystem?.getMmkvKey()
      : undefined;

  const instance = encryptionKey
    ? createMMKV({
        id: ENCRYPTED_STORAGE_ID,
        encryptionKey,
        encryptionType: 'AES-256',
      })
    : createMMKV({ id: LEGACY_STORAGE_ID });

  if (encryptionKey && existsMMKV(LEGACY_STORAGE_ID)) {
    try {
      const legacy = createMMKV({ id: LEGACY_STORAGE_ID });
      instance.importAllFrom(legacy);
      deleteMMKV(LEGACY_STORAGE_ID);
    } catch {
      // Leave legacy storage intact if migration fails
    }
  }

  return instance;
}

const storage = initStorage();

function readCustomTheme(value: unknown): KeyboardTheme | null {
  if (!value || typeof value !== 'object') {
    return null;
  }
  const saved = value as Record<string, unknown>;
  const valid = Object.keys(keyboardThemes.classic).every(part =>
    /^#[0-9A-F]{6}$/.test(String(saved[part])),
  );
  return valid ? (value as KeyboardTheme) : null;
}

function loadSettings(): KeyboardSettings {
  try {
    const raw = storage.getString(STORAGE_KEY);
    if (!raw) {
      return DEFAULT_SETTINGS;
    }
    const parsed: unknown = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      return DEFAULT_SETTINGS;
    }
    const p = parsed as Record<string, unknown>;
    return {
      theme:
        // A theme that no longer exists goes back to following the phone.
        p.theme === 'custom' || String(p.theme) in keyboardThemes
          ? (p.theme as KeyboardThemeChoice)
          : DEFAULT_SETTINGS.theme,
      customTheme: readCustomTheme(p.customTheme),
      keyHeight:
        p.keyHeight === 'compact' ||
        p.keyHeight === 'normal' ||
        p.keyHeight === 'tall'
          ? p.keyHeight
          : DEFAULT_SETTINGS.keyHeight,
      shuffleEnabled:
        typeof p.shuffleEnabled === 'boolean'
          ? p.shuffleEnabled
          : DEFAULT_SETTINGS.shuffleEnabled,
      shuffleMode:
        p.shuffleMode === 'everyKey' || p.shuffleMode === 'onOpen'
          ? p.shuffleMode
          : DEFAULT_SETTINGS.shuffleMode,
      swapsEnabled:
        typeof p.swapsEnabled === 'boolean'
          ? p.swapsEnabled
          : DEFAULT_SETTINGS.swapsEnabled,
      keyVibrate:
        typeof p.keyVibrate === 'boolean'
          ? p.keyVibrate
          : DEFAULT_SETTINGS.keyVibrate,
      keyPopup:
        typeof p.keyPopup === 'boolean'
          ? p.keyPopup
          : DEFAULT_SETTINGS.keyPopup,
      keySound:
        typeof p.keySound === 'boolean'
          ? p.keySound
          : DEFAULT_SETTINGS.keySound,
      numberRow:
        typeof p.numberRow === 'boolean'
          ? p.numberRow
          : DEFAULT_SETTINGS.numberRow,
      swaps:
        p.swaps && typeof p.swaps === 'object' && !Array.isArray(p.swaps)
          ? (p.swaps as Record<string, string>)
          : DEFAULT_SETTINGS.swaps,
    };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

// The keyboard's own shuffle and swap buttons save these two settings outside the app.
function withKeyboardButtons(
  settings: KeyboardSettings,
  json: string | null | undefined,
): KeyboardSettings {
  try {
    const saved = JSON.parse(json ?? '{}');
    return {
      ...settings,
      shuffleEnabled: saved.shuffleEnabled ?? settings.shuffleEnabled,
      swapsEnabled: saved.swapsEnabled ?? settings.swapsEnabled,
    };
  } catch {
    return settings;
  }
}

export function shuffleLetters(prev: string, avoidChar?: string): string {
  const prevIdx = avoidChar ? prev.indexOf(avoidChar) : -1;
  let next = prev;
  for (let attempt = 0; attempt < 20; attempt++) {
    const arr = 'abcdefghijklmnopqrstuvwxyz'.split('');
    for (let i = arr.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      const tmp = arr[i];
      arr[i] = arr[j];
      arr[j] = tmp;
    }
    next = arr.join('');
    if (
      next !== prev &&
      (!avoidChar || prevIdx < 0 || next.indexOf(avoidChar) !== prevIdx)
    ) {
      return next;
    }
  }
  return next;
}

type KeyboardSettingsContextValue = {
  settings: KeyboardSettings;
  /** The colors on show, with 'system' already turned into light or dark. */
  keyboardTheme: KeyboardTheme;
  updateSettings: (patch: Partial<KeyboardSettings>) => void;
  setupCompleted: boolean;
  markSetupCompleted: () => void;
};

const KeyboardSettingsContext =
  createContext<KeyboardSettingsContextValue | null>(null);

export function KeyboardSettingsProvider({
  children,
}: {
  children: React.ReactNode;
}) {
  const [settings, setSettings] = useState<KeyboardSettings>(() =>
    Platform.OS === 'android'
      ? withKeyboardButtons(
          loadSettings(),
          NativeModules.KeyboardSystem?.getSyncedSettings(),
        )
      : loadSettings(),
  );
  const [setupCompleted, setSetupCompleted] = useState<boolean>(() => {
    try {
      return storage.getBoolean(SETUP_DONE_KEY) ?? false;
    } catch {
      return false;
    }
  });
  const phoneIsDark = useColorScheme() === 'dark';
  const systemTheme = phoneIsDark ? 'night' : 'classic';
  const keyboardTheme =
    settings.theme === 'custom'
      ? settings.customTheme ?? keyboardThemes.classic
      : keyboardThemes[
          settings.theme === 'system' ? systemTheme : settings.theme
        ];
  const settingsRef = useRef(settings);
  settingsRef.current = settings;

  useEffect(() => {
    const sub = DeviceEventEmitter.addListener(
      'keyboardSettingsSaved',
      (json: string) => {
        settingsRef.current = withKeyboardButtons(settingsRef.current, json);
        setSettings(settingsRef.current);
      },
    );
    return () => sub.remove();
  }, []);

  const updateSettings = useCallback((patch: Partial<KeyboardSettings>) => {
    const next = { ...settingsRef.current, ...patch };
    settingsRef.current = next;
    try {
      storage.set(STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage errors in mock mode
    }
    if (Platform.OS === 'android') {
      NativeModules.KeyboardSystem?.syncSettings(JSON.stringify(next));
    }
    setSettings(next);
  }, []);

  const markSetupCompleted = useCallback(() => {
    setSetupCompleted(true);
    try {
      storage.set(SETUP_DONE_KEY, true);
    } catch {
      // Ignore storage errors in mock mode
    }
  }, []);

  const value = useMemo(
    () => ({
      settings,
      keyboardTheme,
      updateSettings,
      setupCompleted,
      markSetupCompleted,
    }),
    [
      settings,
      keyboardTheme,
      updateSettings,
      setupCompleted,
      markSetupCompleted,
    ],
  );

  return (
    <KeyboardSettingsContext.Provider value={value}>
      {children}
    </KeyboardSettingsContext.Provider>
  );
}

export function useKeyboardSettings(): KeyboardSettingsContextValue {
  const ctx = useContext(KeyboardSettingsContext);
  if (!ctx) {
    throw new Error(
      'useKeyboardSettings must be used within KeyboardSettingsProvider',
    );
  }
  return ctx;
}
