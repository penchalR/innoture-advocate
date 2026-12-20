import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Badge, Card, EmptyView, ErrorView, LoadingView, Screen, SectionTitle } from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { useAwaitingNextDate } from '@/lib/queries';

export default function AwaitingNextDateScreen() {
  const query = useAwaitingNextDate();
  const items = query.data?.items ?? [];

  return (
    <Screen refresh={() => void query.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Awaiting next hearing date</ThemedText>
        <ThemedText type="muted">
          Cases whose latest hearing is completed but has no future date fixed yet.
        </ThemedText>
      </ThemedView>

      {query.isLoading ? <LoadingView label="Loading cases…" /> : null}
      {query.isError ? <ErrorView message={errorMessage(query.error)} onRetry={() => void query.refetch()} /> : null}
      {!query.isLoading && !query.isError && items.length === 0 ? (
        <EmptyView message="No cases are waiting on a next hearing date." />
      ) : null}

      <SectionTitle>Cases</SectionTitle>
      {items.map((item) => (
        <Pressable key={item.caseId} accessibilityRole="button" onPress={() => router.push(`/case/${item.caseId}`)}>
          <Card>
            <View style={styles.rowHeader}>
              <ThemedText type="cardTitle">{item.caseNumber}</ThemedText>
              <Badge label={item.lastOutcome ?? 'COMPLETED'} tone="gold" />
            </View>
            {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
            <ThemedText type="muted">
              {item.courtName ?? '—'}
              {item.clientName ? ` · ${item.clientName}` : ''}
              {item.stageName ? ` · ${item.stageName}` : ''}
            </ThemedText>
            <ThemedText type="muted">Last heard: {formatFriendly(item.lastHearingDate)}</ThemedText>
          </Card>
        </Pressable>
      ))}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
});
