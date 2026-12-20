import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, Card, Screen, SectionTitle } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { todayISO } from '@/lib/date';
import { isAdmin, useSession } from '@/lib/session';

export default function MoreScreen() {
  const user = useSession((state) => state.user);
  const logout = useSession((state) => state.logout);

  const links: { title: string; description: string; target: () => void; adminOnly?: boolean }[] = [
    { title: 'Tasks', description: 'Case tasks, overdue filters and completion.', target: () => router.push('/tasks') },
    { title: 'Clients', description: 'Client register and client cases.', target: () => router.push('/clients') },
    {
      title: 'Day summary',
      description: 'Totals and table for any date.',
      target: () => router.push(`/summary/${todayISO()}`),
    },
    {
      title: 'Users',
      description: 'Create staff and change roles.',
      target: () => router.push('/admin/users'),
      adminOnly: true,
    },
    {
      title: 'Reference data',
      description: 'Courts, case types, stages, hearing purposes.',
      target: () => router.push('/admin/reference'),
      adminOnly: true,
    },
  ];

  return (
    <Screen>
      <ThemedView style={styles.header}>
        <ThemedText type="title">More</ThemedText>
        <ThemedText type="muted">{user ? `${user.fullName} · ${user.email}` : ''}</ThemedText>
        {user ? <Badge label={user.role} tone="navy" /> : null}
      </ThemedView>

      {links
        .filter((link) => !link.adminOnly || isAdmin(user))
        .map((link) => (
          <Pressable key={link.title} accessibilityRole="button" onPress={link.target}>
            <Card style={styles.linkCard}>
              <ThemedText type="cardTitle" style={styles.linkTitle}>{link.title}</ThemedText>
              <ThemedText type="muted">{link.description}</ThemedText>
            </Card>
          </Pressable>
        ))}

      <SectionTitle>Session</SectionTitle>
      <View style={styles.actions}>
        <ThemedButton title="Sign out" variant="danger" onPress={() => void logout()} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  linkCard: { borderRadius: Radius.m, backgroundColor: Palette.surface, borderColor: Palette.border },
  linkTitle: { color: Palette.navy },
  actions: { paddingTop: Spacing.s },
});
