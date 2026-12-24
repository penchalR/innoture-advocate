import { router } from 'expo-router';
import { StyleSheet, View } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { usePendingUpdates } from '@/lib/queries';
import type { DiaryItem } from '@/lib/types';

export default function PendingUpdatesScreen() {
  const query = usePendingUpdates();
  const items = query.data?.items ?? [];

  return (
    <Screen wide refresh={() => void query.refetch()}>
      <View style={styles.topRow}>
        <ThemedButton
          title="← Diary"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/(tabs)/diary'))}
        />
      </View>

      <View style={styles.header}>
        <ThemedText type="title">Pending hearing updates</ThemedText>
        <ThemedText type="muted">
          Past or current-day hearings with no recorded proceedings yet.
        </ThemedText>
      </View>

      {query.isLoading ? <LoadingView label="Loading pending updates…" /> : null}
      {query.isError ? <ErrorView message={errorMessage(query.error)} onRetry={() => void query.refetch()} /> : null}
      {!query.isLoading && !query.isError && items.length === 0 ? (
        <EmptyView message="Every hearing so far has been updated." />
      ) : null}

      {items.length > 0 ? (
        <View style={styles.ledger}>
          {items.map((item: DiaryItem) => (
            <View key={item.hearingId} style={styles.row}>
              <View style={styles.main}>
                <View style={styles.head}>
                  <ThemedText style={styles.caseNo}>{item.caseNumber}</ThemedText>
                  <Badge label="Update pending" tone="danger" />
                </View>
                {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
                <ThemedText type="muted">
                  {item.courtName ?? '—'}
                  {item.clientName ? ` · ${item.clientName}` : ''}
                </ThemedText>
              </View>
              <ThemedButton
                title="Record proceedings"
                variant="primary"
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
            </View>
          ))}
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row' },
  header: { gap: 3 },
  ledger: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  row: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  main: { flex: 1, minWidth: 240, gap: 3 },
  head: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  caseNo: { fontFamily: Fonts.mono, fontSize: 13.5, fontWeight: '600', color: Workspace.ink },
});
