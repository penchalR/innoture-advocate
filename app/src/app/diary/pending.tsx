import { router } from 'expo-router';
import { StyleSheet } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, Card, EmptyView, ErrorView, LoadingView, Screen, SectionTitle } from '@/components/ui';
import { errorMessage } from '@/lib/api';
import { usePendingUpdates } from '@/lib/queries';
import type { DiaryItem } from '@/lib/types';
import { Spacing } from '@/constants/theme';

export default function PendingUpdatesScreen() {
  const query = usePendingUpdates();
  const items = query.data?.items ?? [];

  return (
    <Screen refresh={() => void query.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Pending hearing updates</ThemedText>
        <ThemedText type="muted">
          Past or current-day hearings that still have no recorded proceedings.
        </ThemedText>
      </ThemedView>

      {query.isLoading ? <LoadingView label="Loading pending updates…" /> : null}
      {query.isError ? <ErrorView message={errorMessage(query.error)} onRetry={() => void query.refetch()} /> : null}
      {!query.isLoading && !query.isError && items.length === 0 ? (
        <EmptyView message="Every hearing so far has been updated. Nothing pending." />
      ) : null}

      <SectionTitle>Items</SectionTitle>
      {items.map((item: DiaryItem) => (
        <Card key={item.hearingId}>
          <ThemedText type="cardTitle">{item.caseNumber}</ThemedText>
          {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
          <ThemedText type="muted">
            {item.courtName ?? '—'}
            {item.clientName ? ` · ${item.clientName}` : ''}
          </ThemedText>
          <Badge label="Update pending" tone="danger" />
          <ThemedButton
            title="Record proceedings"
            variant="gold"
            small
            onPress={() =>
              router.push({
                pathname: '/hearing/[id]',
                params: {
                  id: item.hearingId,
                  caseId: item.caseId,
                  caseNumber: item.caseNumber,
                  caseTitle: item.title ?? '',
                },
              })
            }
          />
        </Card>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
});
