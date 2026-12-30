import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, Screen, SectionTitle } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { todayISO } from '@/lib/date';
import { isAdmin, useSession } from '@/lib/session';

export default function MoreScreen() {
  const user = useSession((state) => state.user);
  const memberships = useSession((state) => state.memberships);
  const switchOffice = useSession((state) => state.switchOffice);
  const logout = useSession((state) => state.logout);
  const [switchingId, setSwitchingId] = useState<string | null>(null);
  const [switchError, setSwitchError] = useState('');

  const handleSwitch = async (officeId: string) => {
    setSwitchingId(officeId);
    setSwitchError('');
    try {
      if (router.canDismiss()) {
        router.dismissAll();
      }
      router.replace('/(tabs)');
      await switchOffice(officeId);
    } catch (err) {
      setSwitchError(errorMessage(err));
    } finally {
      setSwitchingId(null);
    }
  };

  const workspaceLinks = [
    { title: 'Tasks', description: 'Deadlines, priorities, and overdue tracking.', target: () => router.push('/tasks') },
    { title: 'Clients', description: 'Client directory and linked case records.', target: () => router.push('/clients') },
    { title: 'Day summary', description: 'Totals and proceedings register by date.', target: () => router.push(`/summary/${todayISO()}`) },
  ];

  const adminLinks = [
    {
      title: 'Invitations & onboarding',
      description: 'Invite staff, resend or revoke tokens, and review signup requests.',
      target: () => router.push('/admin/invitations'),
    },
    { title: 'Users', description: 'Office staff accounts, status, and role assignments.', target: () => router.push('/admin/users') },
    { title: 'Reference data', description: 'Courts, case types, stages, and hearing purposes.', target: () => router.push('/admin/reference') },
  ];

  return (
    <Screen>
      <View style={styles.header}>
        <ThemedText type="title">Workspace</ThemedText>
        <ThemedText type="muted">{user ? `${user.fullName} · ${user.email}` : ''}</ThemedText>
        <View style={styles.badges}>
          {user ? <Badge label={user.role} tone="gold" /> : null}
          {user?.officeName ? <Badge label={user.officeName} tone="neutral" /> : null}
        </View>
      </View>

      {memberships.length > 1 ? (
        <>
          <SectionTitle>Switch office</SectionTitle>
          {switchError ? <ThemedText style={styles.error}>{switchError}</ThemedText> : null}
          <View style={styles.panel}>
            {memberships.map((m) => {
              const current = m.officeId === user?.officeId;
              return (
                <View key={m.membershipId} style={styles.row}>
                  <View style={styles.rowMeta}>
                    <ThemedText type="cardTitle">{m.officeName}</ThemedText>
                    <Badge label={m.role} tone={current ? 'success' : 'gold'} />
                  </View>
                  {current ? (
                    <Badge label="Active" tone="success" />
                  ) : (
                    <ThemedButton
                      title={switchingId === m.officeId ? 'Switching…' : 'Switch'}
                      variant="secondary"
                      small
                      disabled={switchingId !== null}
                      onPress={() => void handleSwitch(m.officeId)}
                    />
                  )}
                </View>
              );
            })}
          </View>
        </>
      ) : null}

      <SectionTitle>Records</SectionTitle>
      <View style={styles.panel}>
        {workspaceLinks.map((link) => (
          <Pressable
            key={link.title}
            accessibilityRole="button"
            onPress={link.target}
            style={({ pressed }) => [styles.row, pressed ? styles.rowPressed : null]}
          >
            <View style={styles.rowMeta}>
              <ThemedText type="cardTitle">{link.title}</ThemedText>
              <ThemedText type="muted">{link.description}</ThemedText>
            </View>
            <ThemedText style={styles.arrow}>→</ThemedText>
          </Pressable>
        ))}
      </View>

      {isAdmin(user) ? (
        <>
          <SectionTitle>Administration</SectionTitle>
          <View style={styles.panel}>
            {adminLinks.map((link) => (
              <Pressable
                key={link.title}
                accessibilityRole="button"
                onPress={link.target}
                style={({ pressed }) => [styles.row, pressed ? styles.rowPressed : null]}
              >
                <View style={styles.rowMeta}>
                  <ThemedText type="cardTitle">{link.title}</ThemedText>
                  <ThemedText type="muted">{link.description}</ThemedText>
                </View>
                <ThemedText style={styles.arrow}>→</ThemedText>
              </Pressable>
            ))}
          </View>
        </>
      ) : null}

      <SectionTitle>Session</SectionTitle>
      <View style={styles.actions}>
        <ThemedButton
          title="Sign out"
          variant="danger"
          small
          onPress={() => {
            void logout().then(() => router.replace('/login'));
          }}
        />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: 6 },
  badges: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
  panel: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowPressed: { backgroundColor: Workspace.surfaceHover },
  rowMeta: { flex: 1, gap: 3 },
  arrow: { fontFamily: Fonts.mono, color: Workspace.brass },
  actions: { flexDirection: 'row', paddingTop: 4 },
  error: { color: Workspace.danger, fontSize: 13 },
});
