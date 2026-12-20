import { useEffect } from 'react';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

import { Palette } from '@/constants/theme';
import { isAuthError } from '@/lib/api';
import { useSession } from '@/lib/session';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: (failureCount, error) => !isAuthError(error) && failureCount < 2,
      staleTime: 30_000,
      refetchOnWindowFocus: false,
    },
  },
});

// Inner layout reads session state so it always renders inside the
// QueryClientProvider (required for TanStack Query hooks in screens).
function AppStack() {
  const hydrate = useSession((state) => state.hydrate);

  useEffect(() => {
    void hydrate();
  }, [hydrate]);

  return (
    <>
      <StatusBar style="dark" />
      <Stack
        screenOptions={{
          headerStyle: { backgroundColor: Palette.background },
          headerTintColor: Palette.navy,
          headerTitleStyle: { color: Palette.navy, fontWeight: '600' },
          contentStyle: { backgroundColor: Palette.background },
        }}
      >
        {/* login is always registered so the navigator can redirect to it */}
        <Stack.Screen name="login" options={{ headerShown: false }} />
        <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
        <Stack.Screen name="case/[id]" options={{ title: 'Case' }} />
        <Stack.Screen name="case/new" options={{ title: 'New Case' }} />
        <Stack.Screen name="case/[id]/edit" options={{ title: 'Edit Case' }} />
        <Stack.Screen name="case/[id]/documents" options={{ title: 'Case Documents' }} />
        <Stack.Screen name="hearing/[id]" options={{ title: 'Hearing Update' }} />
        <Stack.Screen name="day/[date]" options={{ title: 'Day Diary' }} />
        <Stack.Screen name="diary/pending" options={{ title: 'Pending Hearing Updates' }} />
        <Stack.Screen name="diary/awaiting" options={{ title: 'Awaiting Next Date' }} />
        <Stack.Screen name="tasks" options={{ title: 'Tasks' }} />
        <Stack.Screen name="clients" options={{ title: 'Clients' }} />
        <Stack.Screen name="client/[id]" options={{ title: 'Client' }} />
        <Stack.Screen name="summary/[date]" options={{ title: 'Day Summary' }} />
        <Stack.Screen name="admin/users" options={{ title: 'Users' }} />
        <Stack.Screen name="admin/reference" options={{ title: 'Reference Data' }} />
      </Stack>
    </>
  );
}

export default function RootLayout() {
  return (
    <QueryClientProvider client={queryClient}>
      <AppStack />
    </QueryClientProvider>
  );
}
