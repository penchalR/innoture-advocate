import { useState } from 'react';
import { StyleSheet, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { EmptyView, ErrorView, LoadingView, Screen, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly, todayISO } from '@/lib/date';
import { useDaySummary } from '@/lib/queries';

export default function DaySummaryScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 900;
  const params = useLocalSearchParams<{ date?: string }>();
  const [dateInput, setDateInput] = useState(params.date ?? todayISO());
  const [activeDate, setActiveDate] = useState(params.date ?? todayISO());
  const summaryQuery = useDaySummary(activeDate);

  const totals = summaryQuery.data?.totals;
  const rows = summaryQuery.data?.rows ?? [];

  const totalItems = totals
    ? [
        { label: 'Scheduled', value: totals.scheduled },
        { label: 'Attended', value: totals.attended },
        { label: 'Updated', value: totals.updated },
        { label: 'Adjourned', value: totals.adjourned },
        { label: 'Disposed', value: totals.disposed },
        { label: 'Next dates', value: totals.nextDatesAssigned },
        { label: 'Awaiting date', value: totals.awaitingNextDate },
        { label: 'Pending', value: totals.pendingUpdates },
      ]
    : [];

  return (
    <Screen wide refresh={() => void summaryQuery.refetch()}>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText style={styles.mono}>{activeDate}</ThemedText>
          <ThemedText type="title">Day Summary</ThemedText>
          <ThemedText type="muted">{formatFriendly(activeDate)}</ThemedText>
        </View>
        <View style={styles.pickRow}>
          <View style={styles.dateInputWrap}>
            <TextField label="Date" value={dateInput} onChangeText={setDateInput} placeholder="YYYY-MM-DD" />
          </View>
          <ThemedButton
            title="Load date"
            variant="primary"
            small
            onPress={() => {
              if (/^\d{4}-\d{2}-\d{2}$/.test(dateInput.trim())) {
                setActiveDate(dateInput.trim());
              }
            }}
          />
          <ThemedButton
            title="Open diary"
            variant="secondary"
            small
            onPress={() => router.push(`/day/${activeDate}`)}
          />
        </View>
      </View>

      {summaryQuery.isLoading ? <LoadingView label="Loading summary…" /> : null}
      {summaryQuery.isError ? (
        <ErrorView message={errorMessage(summaryQuery.error)} onRetry={() => void summaryQuery.refetch()} />
      ) : null}

      {totals ? (
        <View style={styles.totalsStrip}>
          {totalItems.map((item, idx) => (
            <View key={item.label} style={[styles.totalCell, idx > 0 && isDesktop ? styles.totalDivider : null]}>
              <ThemedText style={styles.totalValue}>{item.value}</ThemedText>
              <ThemedText style={styles.totalLabel}>{item.label}</ThemedText>
            </View>
          ))}
        </View>
      ) : null}

      {rows.length > 0 ? (
        <View style={styles.ledger}>
          {isDesktop ? (
            <View style={styles.tableHead}>
              <ThemedText style={[styles.colHead, { flex: 1.1 }]}>Case No.</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.3 }]}>Court & Client</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1 }]}>Outcome</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.1 }]}>Next Hearing</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.3 }]}>Remarks</ThemedText>
            </View>
          ) : null}
          {rows.map((row, index) => (
            <View key={`row-${index}`} style={[styles.row, isDesktop ? styles.rowDesktop : null]}>
              <ThemedText style={[styles.caseNo, isDesktop ? { flex: 1.1 } : null]}>{row.caseNumber ?? '—'}</ThemedText>
              <View style={isDesktop ? { flex: 1.3 } : null}>
                <ThemedText type="small">{row.court ?? '—'}</ThemedText>
                <ThemedText type="muted">{row.client ?? '—'}</ThemedText>
              </View>
              <ThemedText style={[styles.cellText, isDesktop ? { flex: 1 } : null]}>{row.outcome ?? '—'}</ThemedText>
              <View style={isDesktop ? { flex: 1.1 } : null}>
                <ThemedText style={styles.dateText}>{row.nextHearingDate ?? '—'}</ThemedText>
                {row.nextPurpose ? <ThemedText type="muted">{row.nextPurpose}</ThemedText> : null}
              </View>
              <ThemedText style={[styles.cellMuted, isDesktop ? { flex: 1.3 } : null]}>{row.remarks ?? '—'}</ThemedText>
            </View>
          ))}
        </View>
      ) : null}

      {!summaryQuery.isLoading && rows.length === 0 ? (
        <EmptyView message="No diary proceedings recorded for this date." />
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
  mono: { fontFamily: Fonts.mono, fontSize: 11.5, color: Workspace.brass },
  pickRow: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-end', gap: Spacing.s },
  dateInputWrap: { width: 150 },
  totalsStrip: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  totalCell: {
    flex: 1,
    minWidth: 100,
    paddingVertical: 14,
    paddingHorizontal: 14,
    gap: 2,
  },
  totalDivider: {
    borderLeftWidth: 1,
    borderLeftColor: Workspace.borderSubtle,
  },
  totalValue: {
    fontFamily: Fonts.mono,
    fontSize: 22,
    fontWeight: '500',
    color: Workspace.ink,
    fontVariant: ['tabular-nums'],
  },
  totalLabel: { fontSize: 11, color: Workspace.inkMuted },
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
  row: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: 6,
  },
  rowDesktop: { flexDirection: 'row', alignItems: 'flex-start', gap: Spacing.m },
  caseNo: { fontFamily: Fonts.mono, fontSize: 13, fontWeight: '600', color: Workspace.ink },
  cellText: { fontSize: 13, color: Workspace.inkBody },
  cellMuted: { fontSize: 12.5, color: Workspace.inkMuted },
  dateText: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.brass },
});
