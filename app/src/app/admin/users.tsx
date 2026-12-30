import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SelectField,
  TextField,
} from '@/components/ui';
import { Radius, Spacing, Workspace } from '@/constants/theme';
import { ApiError, errorMessage } from '@/lib/api';
import { useCreateUser, useSyncWebAccess, useUpdateUser, useUsers } from '@/lib/queries';
import { isAdmin, useSession } from '@/lib/session';
import type { AuthUser, Role } from '@/lib/types';

const ROLE_OPTIONS: { value: Role; label: string }[] = [
  { value: 'ADMIN', label: 'Admin' },
  { value: 'ADVOCATE', label: 'Advocate' },
  { value: 'ASSISTANT', label: 'Assistant' },
];

export default function UsersScreen() {
  const user = useSession((state) => state.user);
  const usersQuery = useUsers();
  const createUser = useCreateUser();
  const updateUser = useUpdateUser();
  const syncAccess = useSyncWebAccess();

  const [message, setMessage] = useState('');
  const [errorMsg, setErrorMsg] = useState('');
  const [creating, setCreating] = useState(false);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('ASSISTANT');
  const [needsInvitation, setNeedsInvitation] = useState(false);

  if (!isAdmin(user)) {
    return (
      <Screen>
        <EmptyView message="Only office administrators can manage users." />
      </Screen>
    );
  }

  function showAccess(account: AuthUser) {
    const result = account.webAccess;
    const detail =
      result === 'GRANTED'
        ? 'Access granted.'
        : result === 'REVOKED'
          ? 'Direct access removed.'
          : result === 'MANUAL'
            ? 'Access managed separately.'
            : 'Updated.';
    setMessage(`${account.email} · ${detail}`);
    setErrorMsg('');
  }

  const users: AuthUser[] = Array.isArray(usersQuery.data) ? usersQuery.data : [];

  return (
    <Screen wide refresh={() => void usersQuery.refetch()}>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Users</ThemedText>
          <ThemedText type="muted">Office staff accounts, active status, and role permissions.</ThemedText>
        </View>
        <ThemedButton
          title={creating ? 'Close form' : '+ Create user'}
          variant="primary"
          small
          onPress={() => {
            setCreating((v) => !v);
            setErrorMsg('');
            setNeedsInvitation(false);
          }}
        />
      </View>

      {creating ? (
        <View style={styles.formSheet}>
          <ThemedText type="section">New staff account</ThemedText>
          <View style={styles.formGrid}>
            <View style={styles.flexOne}><TextField label="Full name *" value={fullName} onChangeText={setFullName} /></View>
            <View style={styles.flexOne}><TextField label="Email *" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" /></View>
          </View>
          <View style={styles.formGrid}>
            <View style={styles.flexOne}><TextField label="Initial password *" secureTextEntry value={password} onChangeText={setPassword} autoCapitalize="none" /></View>
            <View style={styles.flexOne}><SelectField label="Role" options={ROLE_OPTIONS} value={role} onChange={setRole} allowClear={false} /></View>
          </View>
          <View style={styles.endRow}>
            <ThemedButton
              title={createUser.isPending ? 'Saving…' : 'Save user'}
              variant="primary"
              small
              disabled={createUser.isPending}
              onPress={async () => {
                if (!fullName.trim() || !email.trim() || !password) {
                  setErrorMsg('Full name, email, and password are required.');
                  return;
                }
                setErrorMsg('');
                setNeedsInvitation(false);
                try {
                  const account = await createUser.mutateAsync({
                    fullName: fullName.trim(),
                    email: email.trim(),
                    password,
                    role,
                  });
                  showAccess(account);
                  setCreating(false);
                  setFullName('');
                  setEmail('');
                  setPassword('');
                } catch (error) {
                  setErrorMsg(errorMessage(error));
                  setNeedsInvitation(error instanceof ApiError && error.code === 'use_invitation');
                }
              }}
            />
          </View>
        </View>
      ) : null}

      {message ? <View style={styles.okBox}><ThemedText style={styles.okText}>{message}</ThemedText></View> : null}
      {errorMsg ? <View style={styles.errBox}><ThemedText style={styles.errText}>{errorMsg}</ThemedText></View> : null}
      {needsInvitation ? <ThemedButton title="Open member invitations" variant="secondary" small
        onPress={() => { setPassword(''); router.push('/admin/invitations'); }} /> : null}
      {usersQuery.isLoading ? <LoadingView label="Loading users…" /> : null}
      {usersQuery.isError ? <ErrorView message={errorMessage(usersQuery.error)} onRetry={() => void usersQuery.refetch()} /> : null}

      <View style={styles.ledger}>
        {users.map((item) => (
          <View key={item.id} style={styles.row}>
            <View style={styles.main}>
              <View style={styles.head}>
                <ThemedText style={styles.name}>{item.fullName}</ThemedText>
                <Badge label={item.role} tone="gold" />
                {item.active === false ? <Badge label="Inactive" tone="danger" /> : <Badge label="Active" tone="success" />}
              </View>
              <ThemedText type="muted">{item.email}</ThemedText>
            </View>
            <View style={styles.actions}>
              {item.webAccess === 'PENDING' || item.webAccess === 'UNAVAILABLE' ? (
                <ThemedButton
                  title="Retry access"
                  variant="secondary"
                  small
                  disabled={syncAccess.isPending || updateUser.isPending}
                  onPress={async () => {
                    try {
                      showAccess(await syncAccess.mutateAsync(item.id));
                    } catch (error) {
                      setErrorMsg(errorMessage(error));
                    }
                  }}
                />
              ) : null}
              <ThemedButton
                disabled={item.id === user?.id || updateUser.isPending || syncAccess.isPending}
                title={item.active === false ? 'Activate' : 'Deactivate'}
                variant={item.active === false ? 'secondary' : 'danger'}
                small
                onPress={async () => {
                  try {
                    showAccess(await updateUser.mutateAsync({ id: item.id, body: { active: item.active === false } }));
                  } catch (error) {
                    setErrorMsg(errorMessage(error));
                  }
                }}
              />
              {ROLE_OPTIONS.filter((option) => option.value !== item.role).map((option) => (
                <ThemedButton
                  key={option.value}
                  title={`Make ${option.label}`}
                  variant="ghost"
                  small
                  onPress={async () => {
                    try {
                      await updateUser.mutateAsync({ id: item.id, body: { role: option.value } });
                      setMessage(`${item.email} role updated to ${option.label}.`);
                      setErrorMsg('');
                    } catch (error) {
                      setErrorMsg(errorMessage(error));
                    }
                  }}
                />
              ))}
            </View>
          </View>
        ))}
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  headerRow: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'flex-end', gap: Spacing.m },
  headerMeta: { gap: 2 },
  formSheet: { backgroundColor: Workspace.surface, borderWidth: 1, borderColor: Workspace.border, borderRadius: Radius.sharp, padding: Spacing.xl, gap: Spacing.m },
  formGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  flexOne: { flex: 1, minWidth: 200 },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end' },
  okBox: { backgroundColor: Workspace.successBg, borderWidth: 1, borderColor: Workspace.successBorder, borderRadius: Radius.sharp, padding: Spacing.m },
  okText: { color: Workspace.success, fontSize: 13 },
  errBox: { backgroundColor: Workspace.dangerBg, borderWidth: 1, borderColor: Workspace.dangerBorder, borderRadius: Radius.sharp, padding: Spacing.m },
  errText: { color: Workspace.danger, fontSize: 13 },
  ledger: { backgroundColor: Workspace.surface, borderWidth: 1, borderColor: Workspace.border, borderRadius: Radius.sharp },
  row: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.m, paddingHorizontal: Spacing.l, paddingVertical: 14, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  main: { flex: 1, minWidth: 220, gap: 3 },
  head: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  name: { fontSize: 14.5, fontWeight: '600', color: Workspace.ink },
  actions: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
});
