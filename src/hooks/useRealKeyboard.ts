import { useEffect, useState } from 'react';
import { AppState, NativeModules, Platform } from 'react-native';

/** True when Privacy Keyboard is the phone's selected keyboard, null until known. */
export function useRealKeyboard(): boolean | null {
  const [selected, setSelected] = useState<boolean | null>(
    Platform.OS === 'android' ? null : false,
  );

  useEffect(() => {
    if (Platform.OS !== 'android') {
      return;
    }
    const refresh = async () => {
      const status = await NativeModules.KeyboardSystem?.getKeyboardStatus();
      setSelected(Boolean(status?.enabled && status?.selected));
    };
    refresh();
    const sub = AppState.addEventListener('focus', refresh);
    return () => sub.remove();
  }, []);

  return selected;
}
