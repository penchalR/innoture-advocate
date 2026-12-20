import { useEffect, useState } from 'react';
import { Alert, Pressable, StyleSheet, TextInput, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { Card, EmptyView, ErrorView, LoadingView, Screen, SectionTitle, TextField } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useClients, useCreateClient } from '@/lib/queries';
import type { ClientRecord, Page } from '@/lib/types';

export default function ClientsScreen() {
  const [input, setInput] = useState('');
  const [q, setQ] = useState('');
  const [creating, setCreating] = useState(false);
  const [fullName, setFullName] = useState('');
  const [mobile, setMobile] = useState('');
  const [email, setEmail] = useState('');
  const [address, setAddress] = useState('');
  const [notes, setNotes] = useState('');

  useEffect(() => {
    const timer = setTimeout(() => setQ(input.trim()), 350);
    return () => clearTimeout(timer);
  }, [input]);

  const clientsQuery = useClients(q);
  const createClient = useCreateClient();

  const raw = clientsQuery.data;
  const clients: ClientRecord[] = Array.isArray(raw) ? raw : ((raw as Page<ClientRecord> | undefined)?.content ?? []);

  return (
    <Screen refresh={() => void clientsQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Clients</ThemedText>
        <ThemedText type="muted">Client register with associated cases.</ThemedText>
      </ThemedView>

      <TextInput
        value={input}
        onChangeText={setInput}
        placeholder="Search clients by name or mobile"
        placeholderTextColor={Palette.textSecondary}
        style={styles.search}
      />

      {clientsQuery.isLoading ? <LoadingView label="Loading clients…" /> : null}
      {clientsQuery.isError ? (
        <ErrorView message={errorMessage(clientsQuery.error)} onRetry={() => void clientsQuery.refetch()} />
      ) : null}
      {!clientsQuery.isLoading && !clientsQuery.isError && clients.length === 0 ? (
        <EmptyView message="No clients found." />
      ) : null}

      {clients.map((client) => (
        <Pressable key={client.id} accessibilityRole="button" onPress={() => router.push(`/client/${client.id}`)}>
          <Card>
            <ThemedText type="cardTitle">{client.fullName}</ThemedText>
            <ThemedText type="muted">
              {client.mobile ?? '—'}
              {client.email ? ` · ${client.email}` : ''}
            </ThemedText>
          </Card>
        </Pressable>
      ))}

      <SectionTitle>New client</SectionTitle>
      <Card>
        <ThemedButton
          title={creating ? 'Hide form' : 'Create client'}
          variant="secondary"
          small
          onPress={() => setCreating(!creating)}
        />
        {creating ? (
          <View style={styles.form}>
            <TextField label="Full name *" value={fullName} onChangeText={setFullName} />
            <TextField label="Mobile" value={mobile} onChangeText={setMobile} keyboardType="phone-pad" />
            <TextField label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" />
            <TextField label="Address" value={address} onChangeText={setAddress} multiline />
            <TextField label="Notes" value={notes} onChangeText={setNotes} multiline />
            <ThemedButton
              title="Save client"
              variant="gold"
              small
              disabled={createClient.isPending}
              onPress={async () => {
                if (!fullName.trim()) {
                  return;
                }
                try {
                  await createClient.mutateAsync({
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
                } catch (error) {
                  Alert.alert('Could not save client', errorMessage(error));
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
  search: {
    borderWidth: 1,
    borderColor: Palette.border,
    borderRadius: Radius.s,
    paddingHorizontal: Spacing.m,
    paddingVertical: Spacing.s + 2,
    fontSize: 16,
    color: Palette.text,
  },
  form: { gap: Spacing.l },
});
