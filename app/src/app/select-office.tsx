import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { AuthShell } from '@/components/auth-shell';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { Badge } from '@/components/ui';
import { Radius, Spacing, Tokens } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useSession } from '@/lib/session';

export default function SelectOfficeScreen() {
  const memberships = useSession((state) => state.pendingMemberships);
  const selectOffice = useSession((state) => state.selectOffice);
  const logout = useSession((state) => state.logout);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState('');

  const pick = async (officeId: string) => {
    setBusyId(officeId);
    setError('');
    try {
      await selectOffice(officeId);
      router.replace('/(tabs)');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <AuthShell
      eyebrow="Office selection"
      title="Choose workspace"
      subtitle="Select the chambers workspace to open for this session."
      footer={
        <ThemedButton
          title="Sign out"
          variant="noirGhost"
          small
          onPress={() => {
            void logout();
            router.replace('/login');
          }}
        />
      }
    >
      {error ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{error}</ThemedText>
        </View>
      ) : null}

      {memberships.length === 0 ? (
        <ThemedText type="muted" tone="noir">No active office memberships available. Sign in again.</ThemedText>
      ) : (
        <View style={styles.list}>
          {memberships.map((m) => {
            const opening = busyId === m.officeId;
            return (
              <Pressable
                key={m.membershipId}
                onPress={() => void pick(m.officeId)}
                disabled={busyId !== null}
                style={({ pressed }) => [
                  styles.officeRow,
                  pressed ? styles.officeRowPressed : null,
                ]}
                accessibilityRole="button"
              >
                <View style={styles.officeText}>
                  <ThemedText type="cardTitle" tone="noir">{m.officeName}</ThemedText>
                  <ThemedText type="muted" tone="noir">
                    {opening ? 'Opening workspace…' : 'Open workspace →'}
                  </ThemedText>
                </View>
                <Badge label={m.role} tone="noirGold" />
              </Pressable>
            );
          })}
        </View>
      )}
    </AuthShell>
  );
}

const styles = StyleSheet.create({
  list: { gap: Spacing.s },
  officeRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    padding: Spacing.l,
    borderWidth: 1,
    borderColor: Tokens.outlineStrong,
    borderRadius: Radius.sharp,
    backgroundColor: Tokens.obsidianDeep,
  },
  officeRowPressed: {
    borderColor: Tokens.champagne,
    backgroundColor: Tokens.forestTint,
  },
  officeText: { flex: 1, gap: 2 },
  errorBox: {
    backgroundColor: Tokens.dangerFaint,
    borderWidth: 1,
    borderColor: Tokens.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Tokens.danger, fontSize: 13 },
});
