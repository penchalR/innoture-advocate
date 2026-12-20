import { useState } from 'react';
import { Alert, StyleSheet, View } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Card,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SectionTitle,
  TextField,
} from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCreateReference, useReference } from '@/lib/queries';
import { isAdmin, useSession } from '@/lib/session';

type Kind = 'courts' | 'case-types' | 'stages' | 'purposes';

const KINDS: { kind: Kind; title: string; needsLocation: boolean }[] = [
  { kind: 'courts', title: 'Courts', needsLocation: true },
  { kind: 'case-types', title: 'Case types', needsLocation: false },
  { kind: 'stages', title: 'Case stages', needsLocation: false },
  { kind: 'purposes', title: 'Hearing purposes', needsLocation: false },
];

export default function ReferenceScreen() {
  const user = useSession((state) => state.user);
  const referenceQuery = useReference();
  const createCourt = useCreateReference('courts');
  const createCaseType = useCreateReference('case-types');
  const createStage = useCreateReference('stages');
  const createPurpose = useCreateReference('purposes');

  const [name, setName] = useState('');
  const [location, setLocation] = useState('');

  if (!isAdmin(user)) {
    return <EmptyView message="Only office administrators can manage reference data." />;
  }

  const data = referenceQuery.data;

  const lists: Record<Kind, { id: string; label: string }[]> = {
    courts: (data?.courts ?? []).map((item) => ({ id: item.id, label: item.location ? `${item.name} (${item.location})` : item.name })),
    'case-types': (data?.caseTypes ?? []).map((item) => ({ id: item.id, label: item.name })),
    stages: (data?.stages ?? []).map((item) => ({ id: item.id, label: item.name })),
    purposes: (data?.purposes ?? []).map((item) => ({ id: item.id, label: item.name })),
  };

  const save = async (kind: Kind, needsLocation: boolean) => {
    if (!name.trim()) {
      return;
    }
    const body: Record<string, unknown> = { name: name.trim() };
    if (needsLocation) {
      body.location = location.trim() || undefined;
    }
    try {
      if (kind === 'courts') {
        await createCourt.mutateAsync(body);
      } else if (kind === 'case-types') {
        await createCaseType.mutateAsync(body);
      } else if (kind === 'stages') {
        await createStage.mutateAsync(body);
      } else {
        await createPurpose.mutateAsync(body);
      }
      setName('');
      setLocation('');
    } catch (error) {
      Alert.alert('Could not save entry', errorMessage(error));
    }
  };

  return (
    <Screen refresh={() => void referenceQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Reference data</ThemedText>
        <ThemedText type="muted">Office-owned master data; never hardcoded.</ThemedText>
      </ThemedView>

      {referenceQuery.isLoading ? <LoadingView label="Loading reference data…" /> : null}
      {referenceQuery.isError ? (
        <ErrorView message={errorMessage(referenceQuery.error)} onRetry={() => void referenceQuery.refetch()} />
      ) : null}

      <View style={styles.addCard}>
        <TextField label="Name *" value={name} onChangeText={setName} />
        <TextField label="Location (courts only)" value={location} onChangeText={setLocation} />
        <View style={styles.addActions}>
          {KINDS.map((entry) => (
            <ThemedButton
              key={entry.kind}
              title={`Add to ${entry.title.toLowerCase()}`}
              variant="gold"
              small
              onPress={() => void save(entry.kind, entry.needsLocation)}
            />
          ))}
        </View>
      </View>

      {KINDS.map((entry) => (
        <View key={entry.kind}>
          <SectionTitle>{entry.title}</SectionTitle>
          <Card>
            {lists[entry.kind].map((item) => (
              <ThemedText key={item.id} type="small">{item.label}</ThemedText>
            ))}
            {lists[entry.kind].length === 0 ? (
              <ThemedText type="muted">No entries yet.</ThemedText>
            ) : null}
          </Card>
        </View>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  addCard: { gap: Spacing.l },
  addActions: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
});
