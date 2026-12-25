import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import { NativeModules, Platform } from 'react-native';
import { createMMKV, deleteMMKV, existsMMKV } from 'react-native-mmkv';
import type { KeyboardThemeName } from '../theme';

export type ShuffleMode = 'everyKey' | 'onOpen' | 'manual';
export type KeyHeight = 'compact' | 'normal' | 'tall';

export const KEY_HEIGHT_DP: Record<KeyHeight, number> = {
  compact: 40,
  normal: 46,
  tall: 52,
};

export const DEFAULT_KEY_ORDER = 'qwertyuiopasdfghjklzxcvbnm';

export type KeyboardSettings = {
  theme: KeyboardThemeName;
  keyHeight: KeyHeight;
  shuffleEnabled: boolean;
  shuffleMode: ShuffleMode;
  swapsEnabled: boolean;
  swaps: Record<string, string>;
};

const DEFAULT_SETTINGS: KeyboardSettings = {
  theme: 'classic',
  keyHeight: 'normal',
  shuffleEnabled: true,
  shuffleMode: 'everyKey',
  swapsEnabled: false,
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
    const legacy = createMMKV({ id: LEGACY_STORAGE_ID });
    instance.importAllFrom(legacy);
    deleteMMKV(LEGACY_STORAGE_ID);
  }

  return instance;
}

const storage = initStorage();

function loadSettings(): KeyboardSettings {
  try {
    const raw = storage.getString(STORAGE_KEY);
    if (!raw) {
      return DEFAULT_SETTINGS;
    }
    return { ...DEFAULT_SETTINGS, ...JSON.parse(raw) };
  } catch {
    return DEFAULT_SETTINGS;
  }
}

export function shuffleLetters(prev: string, avoidChar?: string): string {
  const arr = 'abcdefghijklmnopqrstuvwxyz'.split('');
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    const tmp = arr[i];
    arr[i] = arr[j];
    arr[j] = tmp;
  }
  const next = arr.join('');
  if (next === prev) {
    return shuffleLetters(prev, avoidChar);
  }
  if (avoidChar && next.indexOf(avoidChar) === prev.indexOf(avoidChar)) {
    return shuffleLetters(prev, avoidChar);
  }
  return next;
}

type KeyboardSettingsContextValue = {
  settings: KeyboardSettings;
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
  const [settings, setSettings] = useState<KeyboardSettings>(loadSettings);
  const [setupCompleted, setSetupCompleted] = useState<boolean>(
    () => storage.getBoolean(SETUP_DONE_KEY) ?? false,
  );

  useEffect(() => {
    if (Platform.OS === 'android') {
      NativeModules.KeyboardSystem?.syncSettings(JSON.stringify(settings));
    }
  }, [settings]);

  const updateSettings = useCallback((patch: Partial<KeyboardSettings>) => {
    setSettings(prev => {
      const next = { ...prev, ...patch };
      try {
        storage.set(STORAGE_KEY, JSON.stringify(next));
      } catch {
        // Ignore storage errors in mock mode
      }
      return next;
    });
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
      updateSettings,
      setupCompleted,
      markSetupCompleted,
    }),
    [settings, updateSettings, setupCompleted, markSetupCompleted],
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
