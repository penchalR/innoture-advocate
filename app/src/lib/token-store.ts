import { Platform } from 'react-native';

const KEY = 'advocate.token';

let cached: string | null = null;

/**
 * Token persistence isolated behind this module:
 * expo-secure-store on native platforms, localStorage on web.
 */
export async function readToken(): Promise<string | null> {
  if (cached !== null) {
    return cached;
  }
  try {
    if (Platform.OS === 'web') {
      cached = globalThis.localStorage?.getItem(KEY) ?? null;
    } else {
      const SecureStore = await import('expo-secure-store');
      cached = await SecureStore.getItemAsync(KEY);
    }
  } catch {
    cached = null;
  }
  return cached;
}

export async function writeToken(token: string | null): Promise<void> {
  cached = token;
  try {
    if (Platform.OS === 'web') {
      if (token) {
        globalThis.localStorage?.setItem(KEY, token);
      } else {
        globalThis.localStorage?.removeItem(KEY);
      }
    } else {
      const SecureStore = await import('expo-secure-store');
      if (token) {
        await SecureStore.setItemAsync(KEY, token);
      } else {
        await SecureStore.deleteItemAsync(KEY).catch(() => undefined);
      }
    }
  } catch {
    // Persistence failures must not break the session flow.
  }
}

export function peekToken(): string | null {
  return cached;
}
