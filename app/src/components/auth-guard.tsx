/**
 * AuthGuard — wrap any protected screen with this component.
 * On web it performs a client-side redirect to /login when no token is present.
 * Shows a loading state while the session is being hydrated from storage.
 */
import { useEffect } from 'react';
import { router } from 'expo-router';

import { LoadingView } from '@/components/ui';
import { useSession } from '@/lib/session';

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const token = useSession((state) => state.token);
  const hydrated = useSession((state) => state.hydrated);

  useEffect(() => {
    if (hydrated && !token) {
      router.replace('/login');
    }
  }, [hydrated, token]);

  if (!hydrated) {
    return <LoadingView label="Starting Advocate Office…" />;
  }

  if (!token) {
    // redirect in progress; render nothing to avoid flash
    return null;
  }

  return <>{children}</>;
}
