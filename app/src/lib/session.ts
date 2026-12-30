import { create } from 'zustand';
import { Platform } from 'react-native';

import { api, ApiError, getRequestSessionEpoch, resetRequestSession, setSessionExpiredHandler } from '@/lib/api';
import { readToken, writeToken } from '@/lib/token-store';
import type { AuthUser, LoginResponse, MembershipView } from '@/lib/types';
import { queryClient } from '@/lib/query-client';

function setWorkspaceCookie(active: boolean) {
  if (Platform.OS === 'web' && typeof document !== 'undefined') {
    document.cookie = active
      ? 'vd_workspace=1; Path=/; SameSite=Lax'
      : 'vd_workspace=; Path=/; Max-Age=0; SameSite=Lax';
  }
}

function clearPrivateSessionState(): number {
  const epoch = resetRequestSession();
  void queryClient.cancelQueries();
  queryClient.clear();
  return epoch;
}

interface SessionState {
  token: string | null;
  user: AuthUser | null;
  memberships: MembershipView[];
  pendingSelectionToken: string | null;
  pendingMemberships: MembershipView[];
  hydrated: boolean;
  sessionNotice: string | null;
  hydrate: () => Promise<void>;
  login: (email: string, password: string, officeId?: string) => Promise<{ officeSelectionRequired: boolean }>;
  selectOffice: (officeId: string) => Promise<void>;
  switchOffice: (officeId: string) => Promise<void>;
  logout: (notice?: string) => Promise<void>;
}

function ensureCurrentSession(epoch: number) {
  if (epoch !== getRequestSessionEpoch()) {
    throw new ApiError('SESSION_CHANGED', 'Session changed. Please try again.', 0);
  }
}

export const useSession = create<SessionState>((set, get) => ({
  token: null,
  user: null,
  memberships: [],
  pendingSelectionToken: null,
  pendingMemberships: [],
  hydrated: false,
  sessionNotice: null,

  hydrate: async () => {
    const epoch = getRequestSessionEpoch();
    const token = await readToken();
    if (epoch !== getRequestSessionEpoch()) {
      return;
    }
    if (!token) {
      setWorkspaceCookie(false);
      set({ token: null, user: null, memberships: [], hydrated: true });
      return;
    }
    set({ token });
    try {
      const user = await api.get<AuthUser>('/auth/me');
      if (epoch !== getRequestSessionEpoch()) {
        return;
      }
      setWorkspaceCookie(true);
      set({ user, memberships: user.memberships ?? [], hydrated: true });
    } catch {
      if (epoch !== getRequestSessionEpoch()) {
        return;
      }
      clearPrivateSessionState();
      setWorkspaceCookie(false);
      const clearToken = writeToken(null);
      set({ token: null, user: null, memberships: [], hydrated: true });
      await clearToken;
    }
  },

  login: async (email, password, officeId) => {
    const epoch = clearPrivateSessionState();
    setWorkspaceCookie(false);
    const clearToken = writeToken(null);
    set({
      token: null,
      user: null,
      memberships: [],
      pendingSelectionToken: null,
      pendingMemberships: [],
      hydrated: true,
      sessionNotice: null,
    });
    await clearToken;
    ensureCurrentSession(epoch);
    const payload: Record<string, unknown> = { email, password };
    if (officeId) {
      payload.officeId = officeId;
    }
    const data = await api.post<LoginResponse>('/auth/login', payload);
    ensureCurrentSession(epoch);
    if (data.officeSelectionRequired && data.selectionToken) {
      set({
        pendingSelectionToken: data.selectionToken,
        pendingMemberships: data.memberships ?? [],
        hydrated: true,
      });
      return { officeSelectionRequired: true };
    }
    if (!data.token || !data.user) {
      throw new Error('Authentication did not return a valid session token.');
    }
    await writeToken(data.token);
    ensureCurrentSession(epoch);
    queryClient.clear();
    setWorkspaceCookie(true);
    set({
      token: data.token,
      user: data.user,
      memberships: data.memberships ?? data.user.memberships ?? [],
      pendingSelectionToken: null,
      pendingMemberships: [],
      hydrated: true,
    });
    return { officeSelectionRequired: false };
  },

  selectOffice: async (officeId) => {
    const selectionToken = get().pendingSelectionToken;
    if (!selectionToken) {
      throw new Error('No pending office selection session.');
    }
    const epoch = clearPrivateSessionState();
    const data = await api.post<LoginResponse>('/auth/select-office', { selectionToken, officeId });
    ensureCurrentSession(epoch);
    if (!data.token || !data.user) {
      throw new Error('Office selection did not return a valid session.');
    }
    await writeToken(data.token);
    ensureCurrentSession(epoch);
    queryClient.clear();
    setWorkspaceCookie(true);
    set({
      token: data.token,
      user: data.user,
      memberships: data.memberships ?? data.user.memberships ?? [],
      pendingSelectionToken: null,
      pendingMemberships: [],
      hydrated: true,
    });
  },

  switchOffice: async (officeId) => {
    const previousEpoch = getRequestSessionEpoch();
    const data = await api.post<LoginResponse>('/auth/switch-office', { officeId });
    ensureCurrentSession(previousEpoch);
    if (!data.token || !data.user) {
      throw new Error('Office switch did not return a valid session.');
    }
    const epoch = clearPrivateSessionState();
    const persistToken = writeToken(data.token);
    setWorkspaceCookie(true);
    set({
      token: data.token,
      user: data.user,
      memberships: data.memberships ?? data.user.memberships ?? [],
      pendingSelectionToken: null,
      pendingMemberships: [],
      hydrated: true,
    });
    await persistToken;
    ensureCurrentSession(epoch);
  },

  logout: async (notice) => {
    clearPrivateSessionState();
    setWorkspaceCookie(false);
    const clearToken = writeToken(null);
    set({
      token: null,
      user: null,
      memberships: [],
      pendingSelectionToken: null,
      pendingMemberships: [],
      hydrated: true,
      sessionNotice: notice ?? null,
    });
    await clearToken;
  },
}));

setSessionExpiredHandler(() => {
  void useSession.getState().logout('Your session expired. Please sign in again.');
});

export function isAdmin(user: AuthUser | null): boolean {
  return user?.role === 'ADMIN';
}
