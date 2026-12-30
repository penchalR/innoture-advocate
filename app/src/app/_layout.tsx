import { useEffect } from 'react';
import { Stack, usePathname } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { QueryClientProvider } from '@tanstack/react-query';

import { DesktopWorkspaceFrame } from '@/components/workspace-shell';
import { Fonts, Noir, Workspace } from '@/constants/theme';
import { useSession } from '@/lib/session';
import { queryClient } from '@/lib/query-client';

const AUTH_ROUTES = new Set([
  '/login',
  '/forgot-password',
  '/select-office',
  '/register',
  '/accept-invite',
]);

function AppStack() {
  const hydrate = useSession((state) => state.hydrate);
  const user = useSession((state) => state.user);
  const hydrated = useSession((state) => state.hydrated);
  const pathname = usePathname();
  const isAuthScreen = AUTH_ROUTES.has(pathname) || !user;

  useEffect(() => {
    void hydrate();
  }, [hydrate]);

  const stack = (
    <Stack
      screenOptions={{
        headerStyle: { backgroundColor: Noir.obsidianDeep },
        headerTintColor: Noir.champagne,
        headerTitleStyle: {
          color: Noir.parchment,
          fontFamily: Fonts.display,
          fontSize: 22,
          fontWeight: '400',
        },
        headerShadowVisible: false,
        contentStyle: { backgroundColor: isAuthScreen ? Noir.obsidian : Workspace.canvas },
      }}
    >
      <Stack.Screen name="login" options={{ headerShown: false }} />
      <Stack.Screen name="forgot-password" options={{ headerShown: false }} />
      <Stack.Screen name="select-office" options={{ headerShown: false }} />
      <Stack.Screen name="register" options={{ headerShown: false }} />
      <Stack.Screen name="accept-invite" options={{ headerShown: false }} />
      <Stack.Protected guard={!hydrated || Boolean(user)}>
        <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
        <Stack.Screen name="case/[id]" options={{ headerShown: false, title: 'Case Record' }} />
        <Stack.Screen name="case/new" options={{ headerShown: false, title: 'New Case' }} />
        <Stack.Screen name="case/[id]/edit" options={{ headerShown: false, title: 'Edit Case' }} />
        <Stack.Screen name="case/[id]/documents" options={{ headerShown: false, title: 'Case Documents' }} />
        <Stack.Screen name="case/[id]/ai" options={{ headerShown: false, title: 'Drafting & Summary' }} />
        <Stack.Screen name="hearing/[id]" options={{ headerShown: false, title: 'Hearing Proceedings' }} />
        <Stack.Screen name="day/[date]" options={{ headerShown: false, title: 'Day Diary' }} />
        <Stack.Screen name="diary/pending" options={{ headerShown: false, title: 'Pending Updates' }} />
        <Stack.Screen name="diary/awaiting" options={{ headerShown: false, title: 'Awaiting Next Date' }} />
        <Stack.Screen name="tasks" options={{ headerShown: false, title: 'Tasks' }} />
        <Stack.Screen name="clients" options={{ headerShown: false, title: 'Clients' }} />
        <Stack.Screen name="client/[id]" options={{ headerShown: false, title: 'Client' }} />
        <Stack.Screen name="summary/[date]" options={{ headerShown: false, title: 'Day Summary' }} />
        <Stack.Screen name="admin/users" options={{ headerShown: false, title: 'Users' }} />
        <Stack.Screen name="admin/invitations" options={{ headerShown: false, title: 'Invitations & Onboarding' }} />
        <Stack.Screen name="admin/reference" options={{ headerShown: false, title: 'Reference Data' }} />
      </Stack.Protected>
    </Stack>
  );

  return (
    <>
      <StatusBar style={isAuthScreen ? 'light' : 'dark'} />
      {isAuthScreen ? stack : <DesktopWorkspaceFrame>{stack}</DesktopWorkspaceFrame>}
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
