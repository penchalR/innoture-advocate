import { useState } from 'react';
import { Alert, StyleSheet, View } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  Card,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SectionTitle,
  SelectField,
  TextField,
} from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCreateUser, useUpdateUser, useUsers } from '@/lib/queries';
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

  const [creating, setCreating] = useState(false);
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState('ASSISTANT');

  if (!isAdmin(user)) {
    return <EmptyView message="Only office administrators can manage users." />;
  }

  const users: AuthUser[] = Array.isArray(usersQuery.data) ? usersQuery.data : [];

  return (
    <Screen refresh={() => void usersQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Users</ThemedText>
        <ThemedText type="muted">Office staff: advocates and assistants.</ThemedText>
      </ThemedView>

      {usersQuery.isLoading ? <LoadingView label="Loading users…" /> : null}
      {usersQuery.isError ? (
        <ErrorView message={errorMessage(usersQuery.error)} onRetry={() => void usersQuery.refetch()} />
      ) : null}

      {users.map((item) => (
        <Card key={item.id}>
          <View style={styles.rowHeader}>
            <ThemedText type="cardTitle">{item.fullName}</ThemedText>
            <Badge label={item.role} tone={item.active === false ? 'danger' : 'navy'} />
          </View>
          <ThemedText type="muted">{item.email}</ThemedText>
          <View style={styles.actions}>
            <ThemedButton
              title={item.active === false ? 'Activate' : 'Deactivate'}
              variant="ghost"
              small
              onPress={async () => {
                try {
                  await updateUser.mutateAsync({ id: item.id, body: { active: item.active === false } });
                } catch (error) {
                  Alert.alert('Update failed', errorMessage(error));
                }
              }}
            />
            {ROLE_OPTIONS.filter((option) => option.value !== item.role).map((option) => (
              <ThemedButton
                key={option.value}
                title={`Make ${option.label.toLowerCase()}`}
                variant="ghost"
                small
                onPress={async () => {
                  try {
                    await updateUser.mutateAsync({ id: item.id, body: { role: option.value } });
                  } catch (error) {
                    Alert.alert('Update failed', errorMessage(error));
                  }
                }}
              />
            ))}
          </View>
        </Card>
      ))}

      <SectionTitle>New user</SectionTitle>
      <Card>
        <ThemedButton
          title={creating ? 'Hide form' : 'Create user'}
          variant="secondary"
          small
          onPress={() => setCreating(!creating)}
        />
        {creating ? (
          <View style={styles.form}>
            <TextField label="Full name *" value={fullName} onChangeText={setFullName} />
            <TextField label="Email *" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" />
            <TextField label="Password *" value={password} onChangeText={setPassword} autoCapitalize="none" />
            <SelectField label="Role" options={ROLE_OPTIONS} value={role} onChange={setRole} allowClear={false} />
            <ThemedButton
              title="Save user"
              variant="gold"
              small
              disabled={createUser.isPending}
              onPress={async () => {
                if (!fullName.trim() || !email.trim() || !password) {
                  return;
                }
                try {
                  await createUser.mutateAsync({
                    fullName: fullName.trim(),
                    email: email.trim(),
                    password,
                    role,
                  });
                  setCreating(false);
                  setFullName('');
                  setEmail('');
                  setPassword('');
                } catch (error) {
                  Alert.alert('Could not create user', errorMessage(error));
                }
              }}
            />
          </View>
        ) : null}
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  actions: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s, paddingTop: Spacing.xs },
  form: { gap: Spacing.l },
});
