import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { useAwaitingNextDate } from '@/lib/queries';

export default function AwaitingNextDateScreen() {
  const query = useAwaitingNextDate();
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
        <ThemedText type="title">Awaiting next hearing date</ThemedText>
        <ThemedText type="muted">
          Cases whose latest hearing is completed without a future listing fixed.
        </ThemedText>
      </View>

      {query.isLoading ? <LoadingView label="Loading cases…" /> : null}
      {query.isError ? <ErrorView message={errorMessage(query.error)} onRetry={() => void query.refetch()} /> : null}
      {!query.isLoading && !query.isError && items.length === 0 ? (
        <EmptyView message="No cases are awaiting a next hearing date." />
      ) : null}

      {items.length > 0 ? (
        <View style={styles.ledger}>
          {items.map((item) => (
            <Pressable
              key={item.caseId}
              accessibilityRole="button"
              onPress={() => router.push(`/case/${item.caseId}`)}
              style={({ pressed }) => [styles.row, pressed ? styles.rowHover : null]}
            >
              <View style={styles.main}>
                <View style={styles.head}>
                  <ThemedText style={styles.caseNo}>{item.caseNumber}</ThemedText>
                  <Badge label={item.lastOutcome ?? 'COMPLETED'} tone="gold" />
                </View>
                {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
                <ThemedText type="muted">
                  {[item.courtName, item.clientName, item.stageName].filter(Boolean).join(' · ') || '—'}
                </ThemedText>
              </View>
              <ThemedText style={styles.lastDate}>Last: {formatFriendly(item.lastHearingDate)}</ThemedText>
            </Pressable>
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
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowHover: { backgroundColor: Workspace.surfaceHover },
  main: { flex: 1, minWidth: 240, gap: 3 },
  head: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  caseNo: { fontFamily: Fonts.mono, fontSize: 13.5, fontWeight: '600', color: Workspace.ink },
  lastDate: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.brass },
});
