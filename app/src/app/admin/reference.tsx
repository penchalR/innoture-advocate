import { useState } from 'react';
import { StyleSheet, View, useWindowDimensions } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { EmptyView, ErrorView, LoadingView, Screen, TextField } from '@/components/ui';
import { Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCreateReference, useReference } from '@/lib/queries';
import { isAdmin, useSession } from '@/lib/session';

function ReferenceSection({
  title,
  placeholder,
  withLocation = false,
  items,
  onAdd,
  pending,
}: {
  title: string;
  placeholder: string;
  withLocation?: boolean;
  items: { id: string; label: string }[];
  onAdd: (name: string, location?: string) => Promise<void>;
  pending: boolean;
}) {
  const [name, setName] = useState('');
  const [location, setLocation] = useState('');
  const [err, setErr] = useState('');

  const submit = async () => {
    if (!name.trim()) {
      setErr('Name is required.');
      return;
    }
    setErr('');
    try {
      await onAdd(name.trim(), location.trim() || undefined);
      setName('');
      setLocation('');
    } catch (e) {
      setErr(errorMessage(e));
    }
  };

  return (
    <View style={styles.sheet}>
      <View style={styles.sheetHead}>
        <ThemedText type="section">{title} ({items.length})</ThemedText>
      </View>
      <View style={styles.addRow}>
        <View style={styles.flexOne}>
          <TextField label={`Add ${title.toLowerCase().replace(/s$/, '')}`} value={name} onChangeText={setName} placeholder={placeholder} />
        </View>
        {withLocation ? (
          <View style={styles.flexSmall}>
            <TextField label="Location" value={location} onChangeText={setLocation} placeholder="City / Bench" />
          </View>
        ) : null}
        <ThemedButton title={pending ? 'Adding…' : 'Add'} variant="primary" small disabled={pending} onPress={() => void submit()} />
      </View>
      {err ? <ThemedText style={styles.errText}>{err}</ThemedText> : null}
      <View style={styles.list}>
        {items.length === 0 ? (
          <ThemedText type="muted">No entries configured yet.</ThemedText>
        ) : (
          items.map((item) => (
            <View key={item.id} style={styles.listItem}>
              <ThemedText style={styles.itemText}>{item.label}</ThemedText>
            </View>
          ))
        )}
      </View>
    </View>
  );
}

export default function ReferenceScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 960;
  const user = useSession((state) => state.user);
  const referenceQuery = useReference();
  const createCourt = useCreateReference('courts');
  const createCaseType = useCreateReference('case-types');
  const createStage = useCreateReference('stages');
  const createPurpose = useCreateReference('purposes');

  if (!isAdmin(user)) {
    return (
      <Screen>
        <EmptyView message="Only office administrators can manage reference data." />
      </Screen>
    );
  }

  const data = referenceQuery.data;

  return (
    <Screen wide refresh={() => void referenceQuery.refetch()}>
      <View style={styles.header}>
        <ThemedText type="title">Reference Data</ThemedText>
        <ThemedText type="muted">Office-owned master lists used across case registration, diary, and cause lists.</ThemedText>
      </View>

      {referenceQuery.isLoading ? <LoadingView label="Loading reference data…" /> : null}
      {referenceQuery.isError ? (
        <ErrorView message={errorMessage(referenceQuery.error)} onRetry={() => void referenceQuery.refetch()} />
      ) : null}

      <View style={[styles.grid, isDesktop ? styles.gridDesktop : null]}>
        <View style={styles.col}>
          <ReferenceSection
            title="Courts"
            placeholder="e.g. III Additional District Court"
            withLocation
            items={(data?.courts ?? []).map((item) => ({
              id: item.id,
              label: item.location ? `${item.name} (${item.location})` : item.name,
            }))}
            pending={createCourt.isPending}
            onAdd={async (name, location) => {
              await createCourt.mutateAsync({ name, location });
            }}
          />
          <ReferenceSection
            title="Case stages"
            placeholder="e.g. Arguments"
            items={(data?.stages ?? []).map((item) => ({ id: item.id, label: item.name }))}
            pending={createStage.isPending}
            onAdd={async (name) => {
              await createStage.mutateAsync({ name });
            }}
          />
        </View>
        <View style={styles.col}>
          <ReferenceSection
            title="Case types"
            placeholder="e.g. Writ Petition"
            items={(data?.caseTypes ?? []).map((item) => ({ id: item.id, label: item.name }))}
            pending={createCaseType.isPending}
            onAdd={async (name) => {
              await createCaseType.mutateAsync({ name });
            }}
          />
          <ReferenceSection
            title="Hearing purposes"
            placeholder="e.g. Cross-examination"
            items={(data?.purposes ?? []).map((item) => ({ id: item.id, label: item.name }))}
            pending={createPurpose.isPending}
            onAdd={async (name) => {
              await createPurpose.mutateAsync({ name });
            }}
          />
        </View>
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: 3 },
  grid: { gap: Spacing.l },
  gridDesktop: { flexDirection: 'row', alignItems: 'flex-start' },
  col: { flex: 1, gap: Spacing.l },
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
  addRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'flex-end',
    gap: Spacing.s,
    padding: Spacing.l,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  flexOne: { flex: 1, minWidth: 160 },
  flexSmall: { width: 140 },
  errText: { color: Workspace.danger, fontSize: 12.5, paddingHorizontal: Spacing.l, paddingTop: 8 },
  list: { paddingHorizontal: Spacing.l, paddingVertical: 6 },
  listItem: { paddingVertical: 10, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  itemText: { fontSize: 14, color: Workspace.ink },
});
