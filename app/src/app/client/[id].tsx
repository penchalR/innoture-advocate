import { useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, EmptyView, ErrorView, KeyValue, LoadingView, Screen, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useClient, useUpdateClient } from '@/lib/queries';

export default function ClientDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const clientId = id ?? '';
  const clientQuery = useClient(clientId);
  const updateClient = useUpdateClient(clientId);

  const [editing, setEditing] = useState(false);
  const [fullName, setFullName] = useState('');
  const [mobile, setMobile] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [notes, setNotes] = useState('');
  const [saveError, setSaveError] = useState('');

  if (clientQuery.isLoading) return <LoadingView label="Loading client…" />;
  if (clientQuery.isError || !clientQuery.data) {
    return <ErrorView message={errorMessage(clientQuery.error)} onRetry={() => void clientQuery.refetch()} />;
  }

  const client = clientQuery.data;
  const cases = client.cases ?? [];

  const startEdit = () => {
    setFullName(client.fullName ?? '');
    setMobile(client.mobile ?? '');
    setEmail(client.email ?? '');
    setAddress(client.address ?? '');
    setNotes(client.notes ?? '');
    setSaveError('');
    setEditing(true);
  };

  const saveEdit = async () => {
    if (!fullName.trim()) {
      setSaveError('Client full name is required.');
      return;
    }
    setSaveError('');
    try {
      await updateClient.mutateAsync({
        fullName: fullName.trim(),
        mobile: mobile.trim() || undefined,
        email: email.trim() || undefined,
        address: address.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      setEditing(false);
    } catch (error) {
      setSaveError(errorMessage(error));
    }
  };

  return (
    <Screen wide refresh={() => void clientQuery.refetch()}>
      <View style={styles.topRow}>
        <ThemedButton
          title="← Clients"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/clients'))}
        />
        <ThemedButton
          title={editing ? 'Cancel edit' : 'Edit client'}
          variant="secondary"
          small
          onPress={() => (editing ? setEditing(false) : startEdit())}
        />
      </View>

      <View style={styles.header}>
        <ThemedText type="title">{client.fullName}</ThemedText>
        <ThemedText type="muted">Client register entry and linked court matters.</ThemedText>
      </View>

      <View style={styles.sheet}>
        <View style={styles.sheetHead}>
          <ThemedText type="section">Contact details</ThemedText>
        </View>
        {editing ? (
          <View style={styles.formBody}>
            <TextField label="Full name *" value={fullName} onChangeText={setFullName} />
            <View style={styles.formRow}>
              <View style={styles.flexOne}><TextField label="Mobile" value={mobile} onChangeText={setMobile} keyboardType="phone-pad" /></View>
              <View style={styles.flexOne}><TextField label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" /></View>
            </View>
            <TextField label="Address" value={address} onChangeText={setAddress} multiline />
            <TextField label="Notes" value={notes} onChangeText={setNotes} multiline />
            {saveError ? <ThemedText style={styles.errorText}>{saveError}</ThemedText> : null}
            <View style={styles.endRow}>
              <ThemedButton title={updateClient.isPending ? 'Saving…' : 'Save changes'} variant="primary" small disabled={updateClient.isPending} onPress={() => void saveEdit()} />
            </View>
          </View>
        ) : (
          <View style={styles.kvGrid}>
            <View style={styles.kvCell}><KeyValue label="Mobile" value={client.mobile} /></View>
            <View style={styles.kvCell}><KeyValue label="Email" value={client.email} /></View>
            <View style={styles.kvFull}><KeyValue label="Address" value={client.address} /></View>
            <View style={styles.kvFull}><KeyValue label="Notes" value={client.notes} /></View>
          </View>
        )}
      </View>

      <View style={styles.sheet}>
        <View style={styles.sheetHead}>
          <ThemedText type="section">Linked cases ({cases.length})</ThemedText>
        </View>
        {cases.length === 0 ? (
          <View style={{ padding: Spacing.l }}><EmptyView message="No cases linked to this client yet." /></View>
        ) : (
          cases.map((item) => (
            <Pressable
              key={item.id}
              accessibilityRole="button"
              onPress={() => router.push(`/case/${item.id}`)}
              style={({ pressed }) => [styles.caseRow, pressed ? styles.rowHover : null]}
            >
              <View style={styles.rowMain}>
                <ThemedText style={styles.caseNo}>{item.caseNumber}</ThemedText>
                {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
                {item.internalRef ? <ThemedText style={styles.ref}>{item.internalRef}</ThemedText> : null}
              </View>
              <Badge label={item.status ?? 'ACTIVE'} tone={item.status === 'DISPOSED' ? 'success' : 'gold'} />
            </Pressable>
          ))
        )}
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  header: { gap: 3 },
  sheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  sheetHead: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 12,
    backgroundColor: Workspace.surfaceSubtle,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  kvGrid: { flexDirection: 'row', flexWrap: 'wrap', padding: Spacing.l, gap: Spacing.l },
  kvCell: { width: '45%', minWidth: 180 },
  kvFull: { width: '100%' },
  formBody: { padding: Spacing.l, gap: Spacing.m },
  formRow: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  flexOne: { flex: 1, minWidth: 200 },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end' },
  caseRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowHover: { backgroundColor: Workspace.surfaceHover },
  rowMain: { flex: 1, gap: 2 },
  caseNo: { fontFamily: Fonts.mono, fontSize: 13.5, fontWeight: '600', color: Workspace.ink },
  ref: { fontFamily: Fonts.mono, fontSize: 11, color: Workspace.inkMuted },
  errorText: { color: Workspace.danger, fontSize: 13 },
});
