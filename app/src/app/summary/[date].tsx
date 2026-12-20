import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { Card, EmptyView, ErrorView, LoadingView, Screen, SectionTitle, TextField } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly, todayISO } from '@/lib/date';
import { useDaySummary } from '@/lib/queries';

export default function DaySummaryScreen() {
  const params = useLocalSearchParams<{ date?: string }>();
  const [dateInput, setDateInput] = useState(params.date ?? todayISO());
  const [activeDate, setActiveDate] = useState(params.date ?? todayISO());
  const summaryQuery = useDaySummary(activeDate);

  const totals = summaryQuery.data?.totals;
  const rows = summaryQuery.data?.rows ?? [];

  return (
    <Screen refresh={() => void summaryQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Day summary</ThemedText>
        <ThemedText type="muted">{formatFriendly(activeDate)}</ThemedText>
      </ThemedView>

      <View style={styles.pickRow}>
        <TextField label="Date" value={dateInput} onChangeText={setDateInput} hint="YYYY-MM-DD" />
        <ThemedButton
          title="View"
          variant="secondary"
          small
          onPress={() => {
            if (/^\d{4}-\d{2}-\d{2}$/.test(dateInput.trim())) {
              setActiveDate(dateInput.trim());
            }
          }}
        />
      </View>

      {summaryQuery.isLoading ? <LoadingView label="Loading summary…" /> : null}
      {summaryQuery.isError ? (
        <ErrorView message={errorMessage(summaryQuery.error)} onRetry={() => void summaryQuery.refetch()} />
      ) : null}

      {totals ? (
        <>
          <SectionTitle>Totals</SectionTitle>
          <Card style={styles.totalsCard}>
            <View style={styles.totalsRow}>
              <SummaryTile label="Scheduled" value={totals.scheduled} />
              <SummaryTile label="Attended" value={totals.attended} />
              <SummaryTile label="Not conducted" value={totals.notConducted} />
              <SummaryTile label="Updated" value={totals.updated} />
            </View>
            <View style={styles.totalsRow}>
              <SummaryTile label="Adjourned" value={totals.adjourned} />
              <SummaryTile label="Disposed" value={totals.disposed} />
              <SummaryTile label="Next dates" value={totals.nextDatesAssigned} />
              <SummaryTile label="Awaiting date" value={totals.awaitingNextDate} />
            </View>
            <View style={styles.totalsRow}>
              <SummaryTile label="Pending updates" value={totals.pendingUpdates} />
            </View>
          </Card>
        </>
      ) : null}

      <SectionTitle>Rows</SectionTitle>
      {rows.map((row, index) => (
        <Card key={`row-${index}`}>
          <ThemedText type="cardTitle">{row.caseNumber ?? '—'}</ThemedText>
          <ThemedText type="muted">
            {row.court ?? '—'}
            {row.client ? ` · ${row.client}` : ''}
            {row.outcome ? ` · ${row.outcome}` : ''}
          </ThemedText>
          <ThemedText type="muted">
            Next: {row.nextHearingDate ?? '—'}
            {row.nextPurpose ? ` (${row.nextPurpose})` : ''}
          </ThemedText>
          {row.remarks ? <ThemedText type="small">{row.remarks}</ThemedText> : null}
        </Card>
      ))}
      {!summaryQuery.isLoading && rows.length === 0 ? (
        <EmptyView message="No diary rows for this date." />
      ) : null}
    </Screen>
  );
}

function SummaryTile({ label, value }: { label: string; value: number }) {
  return (
    <View style={styles.tile}>
      <ThemedText type="value">{value}</ThemedText>
      <ThemedText type="muted">{label}</ThemedText>
    </View>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  pickRow: { gap: Spacing.s },
  totalsCard: { gap: Spacing.m },
  totalsRow: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  tile: { backgroundColor: Palette.surface, borderRadius: Radius.m, padding: Spacing.m, minWidth: 120, flexGrow: 1 },
});
