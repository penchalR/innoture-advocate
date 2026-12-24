import { useEffect, useState } from 'react';
import { Pressable, StyleSheet, TextInput, View, useWindowDimensions } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { EmptyView, ErrorView, LoadingView, Screen, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useClients, useCreateClient } from '@/lib/queries';
import type { ClientRecord, Page } from '@/lib/types';

export default function ClientsScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 900;
  const [input, setInput] = useState('');
  const [q, setQ] = useState('');
  const [creating, setCreating] = useState(false);
  const [fullName, setFullName] = useState('');
  const [mobile, setMobile] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [notes, setNotes] = useState('');
  const [formError, setFormError] = useState('');

  useEffect(() => {
    const timer = setTimeout(() => setQ(input.trim()), 280);
    return () => clearTimeout(timer);
  }, [input]);

  const clientsQuery = useClients(q);
  const createClient = useCreateClient();

  const raw = clientsQuery.data;
  const clients: ClientRecord[] = Array.isArray(raw) ? raw : ((raw as Page<ClientRecord> | undefined)?.content ?? []);

  const submitClient = async () => {
    if (!fullName.trim()) {
      setFormError('Client full name is required.');
      return;
    }
    setFormError('');
    try {
      const created = await createClient.mutateAsync({
        fullName: fullName.trim(),
        mobile: mobile.trim() || undefined,
        email: email.trim() || undefined,
        address: address.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      setCreating(false);
      setFullName('');
      setMobile('');
      setEmail('');
      setAddress('');
      setNotes('');
      if (created?.id) {
        router.push(`/client/${created.id}`);
      }
    } catch (error) {
      setFormError(errorMessage(error));
    }
  };

  return (
    <Screen wide refresh={() => void clientsQuery.refetch()}>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Clients</ThemedText>
          <ThemedText type="muted">Directory of clients and their linked court matters.</ThemedText>
        </View>
        <ThemedButton
          title={creating ? 'Close form' : '+ New client'}
          variant="primary"
          small
          onPress={() => {
            setCreating((v) => !v);
            setFormError('');
          }}
        />
      </View>

      {creating ? (
        <View style={styles.formSheet}>
          <ThemedText type="section">New client</ThemedText>
          <View style={styles.formGrid}>
            <View style={styles.flexOne}>
              <TextField label="Full name *" value={fullName} onChangeText={setFullName} />
            </View>
            <View style={styles.flexOne}>
              <TextField label="Mobile" value={mobile} onChangeText={setMobile} keyboardType="phone-pad" />
            </View>
            <View style={styles.flexOne}>
              <TextField label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" />
            </View>
          </View>
          <TextField label="Address" value={address} onChangeText={setAddress} multiline />
          <TextField label="Notes" value={notes} onChangeText={setNotes} multiline />
          {formError ? <ThemedText style={styles.errorText}>{formError}</ThemedText> : null}
          <View style={styles.endRow}>
            <ThemedButton title={createClient.isPending ? 'Saving…' : 'Save client'} variant="primary" small disabled={createClient.isPending} onPress={() => void submitClient()} />
          </View>
        </View>
      ) : null}

      <TextInput
        value={input}
        onChangeText={setInput}
        placeholder="Search clients by name or mobile number"
        placeholderTextColor={Workspace.inkLight}
        style={styles.search}
      />

      {clientsQuery.isLoading ? <LoadingView label="Loading clients…" /> : null}
      {clientsQuery.isError ? (
        <ErrorView message={errorMessage(clientsQuery.error)} onRetry={() => void clientsQuery.refetch()} />
      ) : null}
      {!clientsQuery.isLoading && !clientsQuery.isError && clients.length === 0 ? (
        <EmptyView message="No clients found." />
      ) : null}

      {clients.length > 0 ? (
        <View style={styles.ledger}>
          {isDesktop ? (
            <View style={styles.tableHead}>
              <ThemedText style={[styles.colHead, { flex: 1.4 }]}>Client Name</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1 }]}>Mobile</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.3 }]}>Email</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.2 }]}>Location</ThemedText>
            </View>
          ) : null}
          {clients.map((client) => (
            <Pressable
              key={client.id}
              accessibilityRole="button"
              onPress={() => router.push(`/client/${client.id}`)}
              style={({ pressed }) => [
                isDesktop ? styles.desktopRow : styles.mobileRow,
                pressed ? styles.rowHover : null,
              ]}
            >
              {isDesktop ? (
                <>
                  <ThemedText style={[styles.clientName, { flex: 1.4 }]}>{client.fullName}</ThemedText>
                  <ThemedText style={[styles.cellMono, { flex: 1 }]}>{client.mobile ?? '—'}</ThemedText>
                  <ThemedText numberOfLines={1} style={[styles.cellText, { flex: 1.3 }]}>{client.email ?? '—'}</ThemedText>
                  <ThemedText numberOfLines={1} style={[styles.cellMuted, { flex: 1.2 }]}>{client.address ?? '—'}</ThemedText>
                </>
              ) : (
                <>
                  <ThemedText style={styles.clientName}>{client.fullName}</ThemedText>
                  <ThemedText type="muted">
                    {client.mobile ?? '—'}
                    {client.email ? ` · ${client.email}` : ''}
                  </ThemedText>
                </>
              )}
            </Pressable>
          ))}
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  headerRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    gap: Spacing.m,
  },
  headerMeta: { gap: 2 },
  formSheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    padding: Spacing.xl,
    gap: Spacing.m,
  },
  formGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  flexOne: { flex: 1, minWidth: 200 },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end' },
  search: {
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    paddingHorizontal: 13,
    paddingVertical: 10,
    fontSize: 14,
    fontFamily: Fonts.body,
    color: Workspace.ink,
    backgroundColor: Workspace.surface,
    maxWidth: 460,
  },
  ledger: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  tableHead: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 9,
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    gap: Spacing.m,
  },
  colHead: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  desktopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: Spacing.m,
  },
  mobileRow: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: 3,
  },
  rowHover: { backgroundColor: Workspace.surfaceHover },
  clientName: { fontSize: 14, fontWeight: '600', color: Workspace.ink },
  cellMono: { fontFamily: Fonts.mono, fontSize: 12.5, color: Workspace.inkBody },
  cellText: { fontSize: 13.5, color: Workspace.inkBody },
  cellMuted: { fontSize: 13, color: Workspace.inkMuted },
  errorText: { color: Workspace.danger, fontSize: 13 },
});
