import { create } from 'zustand';

import { api } from '@/lib/api';
import { readToken, writeToken } from '@/lib/token-store';
import type { AuthUser, LoginResponse } from '@/lib/types';

interface SessionState {
  token: string | null;
  user: AuthUser | null;
  hydrated: boolean;
  hydrate: () => Promise<void>;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

export const useSession = create<SessionState>((set) => ({
  token: null,
  user: null,
  hydrated: false,

  hydrate: async () => {
    const token = await readToken();
    if (!token) {
      set({ token: null, user: null, hydrated: true });
      return;
    }
    set({ token });
    try {
      const user = await api.get<AuthUser>('/auth/me');
      set({ user, hydrated: true });
    } catch {
      await writeToken(null);
      set({ token: null, user: null, hydrated: true });
    }
  },

  login: async (email, password) => {
    const data = await api.post<LoginResponse>('/auth/login', { email, password });
    await writeToken(data.token);
    // Prime the token cache used by api requests.
    await readToken();
    set({ token: data.token, user: data.user, hydrated: true });
  },

  logout: async () => {
    await writeToken(null);
    set({ token: null, user: null });
  },
}));

export function isAdmin(user: AuthUser | null): boolean {
  return user?.role === 'ADMIN';
}
