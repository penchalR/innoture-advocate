import { Pressable, StyleSheet, View, useWindowDimensions } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { addDays, formatFriendly, todayISO, weekStart } from '@/lib/date';
import { useDashboard, useDiary } from '@/lib/queries';
import { useSession } from '@/lib/session';

export default function DashboardScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 960;
  const { data, isLoading, isError, refetch } = useDashboard();
  const today = todayISO();
  const todaysDiary = useDiary(today);
  const user = useSession((state) => state.user);

  if (isLoading) {
    return <LoadingView label="Loading chambers briefing…" />;
  }
  if (isError) {
    return <ErrorView message="Could not load dashboard metrics." onRetry={() => void refetch()} />;
  }

  const todayItems = todaysDiary.data?.items ?? [];

  const kpis = [
    {
      label: 'Active cases',
      value: data?.activeCases ?? 0,
      tone: 'ink' as const,
      onPress: () => router.push('/(tabs)/cases?status=ACTIVE'),
    },
    {
      label: "Today's hearings",
      value: data?.todaysHearings ?? 0,
      tone: (data?.todaysHearings ?? 0) > 0 ? ('brass' as const) : ('ink' as const),
      onPress: () => router.push(`/day/${today}`),
    },
    {
      label: 'Pending updates',
      value: data?.pendingUpdates ?? 0,
      tone: (data?.pendingUpdates ?? 0) > 0 ? ('warn' as const) : ('ink' as const),
      onPress: () => router.push('/diary/pending'),
    },
    {
      label: 'Overdue tasks',
      value: data?.overdueTasks ?? 0,
      tone: (data?.overdueTasks ?? 0) > 0 ? ('danger' as const) : ('ink' as const),
      onPress: () => router.push('/tasks'),
    },
  ];

  const scheduleRows = [
    {
      label: "Tomorrow's hearings",
      value: data?.tomorrowsHearings ?? 0,
      onPress: () => router.push(`/day/${addDays(today, 1)}`),
    },
    {
      label: 'Hearings this week',
      value: data?.weekHearings ?? 0,
      onPress: () => router.push({ pathname: '/(tabs)/diary', params: { mode: 'week', date: today } }),
    },
    {
      label: 'Updated today',
      value: data?.updatedToday ?? 0,
      onPress: () => router.push(`/day/${today}`),
    },
    {
      label: 'Awaiting next date',
      value: data?.awaitingNextDate ?? 0,
      onPress: () => router.push('/diary/awaiting'),
    },
    {
      label: 'Filing deadlines',
      value: data?.upcomingFilingDeadlines ?? 0,
      onPress: () => router.push('/tasks'),
    },
    {
      label: 'Disposed this month',
      value: data?.disposedThisMonth ?? 0,
      onPress: () => router.push('/(tabs)/cases?status=DISPOSED'),
    },
  ];

  return (
    <Screen
      refresh={() => {
        void refetch();
        void todaysDiary.refetch();
      }}
      wide
    >
      {/* Briefing Header */}
      <View style={styles.headerRow}>
        <View style={styles.headerText}>
          <ThemedText style={styles.dateStamp}>
            {formatFriendly(today)} · Week of {weekStart(today)}
          </ThemedText>
          <ThemedText type="title">Dashboard</ThemedText>
          {user ? (
            <ThemedText type="muted">
              {user.officeName ? `${user.officeName} · ` : ''}
              {user.fullName}
            </ThemedText>
          ) : null}
        </View>
        <View style={styles.headerActions}>
          <ThemedButton
            title="Day summary"
            variant="secondary"
            small
            onPress={() => router.push(`/summary/${today}`)}
          />
          <ThemedButton
            title="Today's diary"
            variant="secondary"
            small
            onPress={() => router.push(`/day/${today}`)}
          />
          {!isDesktop ? (
            <ThemedButton
              title="+ New case"
              variant="primary"
              small
              onPress={() => router.push('/case/new')}
            />
          ) : null}
        </View>
      </View>

      {/* Architectural hairline KPI ledger */}
      <View style={styles.kpiStrip}>
        {kpis.map((item, idx) => (
          <Pressable
            key={item.label}
            accessibilityRole="button"
            onPress={item.onPress}
            style={({ pressed }) => [
              styles.kpiCell,
              idx > 0 && isDesktop ? styles.kpiDividerLeft : null,
              !isDesktop ? styles.kpiCellMobile : null,
              pressed ? styles.rowPressed : null,
            ]}
          >
            <ThemedText
              style={[
                styles.kpiValue,
                item.tone === 'brass' ? styles.kpiBrass : null,
                item.tone === 'warn' ? styles.kpiWarn : null,
                item.tone === 'danger' ? styles.kpiDanger : null,
              ]}
            >
              {item.value}
            </ThemedText>
            <ThemedText style={styles.kpiLabel}>{item.label}</ThemedText>
          </Pressable>
        ))}
      </View>

      {/* Asymmetric 2-column operational briefing */}
      <View style={[styles.columns, isDesktop ? styles.columnsDesktop : null]}>
        <View style={[styles.colMain, isDesktop ? { flex: 1.5 } : null]}>
          {/* Today's Cause List preview */}
          <View style={styles.sheet}>
            <View style={styles.sheetHeader}>
              <View style={styles.sheetTitleGroup}>
                <ThemedText type="section">Today&apos;s cause list</ThemedText>
                <ThemedText style={styles.sheetMeta}>
                  {todayItems.length} {todayItems.length === 1 ? 'matter' : 'matters'} listed
                </ThemedText>
              </View>
              <Pressable accessibilityRole="button" onPress={() => router.push('/(tabs)/diary')}>
                <ThemedText style={styles.sheetLink}>Full diary →</ThemedText>
              </Pressable>
            </View>
            {todayItems.length === 0 ? (
              <View style={styles.emptyPad}>
                <ThemedText type="muted">No hearings listed for today.</ThemedText>
              </View>
            ) : (
              todayItems.slice(0, 8).map((item) => (
                <View key={item.hearingId} style={styles.hearingRow}>
                  <Pressable
                    accessibilityRole="button"
                    onPress={() => router.push(`/case/${item.caseId}`)}
                    style={styles.hearingMain}
                  >
                    <View style={styles.hearingTop}>
                      <ThemedText style={styles.caseNo}>{item.caseNumber}</ThemedText>
                      <Badge
                        label={item.hearingStatus === 'COMPLETED' ? 'Updated' : item.hearingStatus ?? 'Scheduled'}
                        tone={item.hearingStatus === 'COMPLETED' ? 'success' : 'gold'}
                      />
                    </View>
                    <ThemedText numberOfLines={1} style={styles.hearingTitle}>
                      {item.title ?? '—'}
                    </ThemedText>
                    <ThemedText numberOfLines={1} type="muted">
                      {item.courtName ?? '—'}
                      {item.courtHall ? ` · Hall ${item.courtHall}` : ''}
                      {item.purposeName ? ` · ${item.purposeName}` : ''}
                    </ThemedText>
                  </Pressable>
                  <ThemedButton
                    title="Record"
                    variant="secondary"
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
              ))
            )}
          </View>

          {/* Advocate workload ledger */}
          <View style={styles.sheet}>
            <View style={styles.sheetHeader}>
              <ThemedText type="section">Advocate workload</ThemedText>
            </View>
            {(data?.advocateWorkload ?? []).length === 0 ? (
              <View style={styles.emptyPad}>
                <ThemedText type="muted">No active case assignments recorded.</ThemedText>
              </View>
            ) : (
              <>
                <View style={styles.tableHead}>
                  <ThemedText style={[styles.colHead, { flex: 1 }]}>Advocate</ThemedText>
                  <ThemedText style={[styles.colHead, styles.numCol]}>Active</ThemedText>
                  <ThemedText style={[styles.colHead, styles.numCol]}>Upcoming</ThemedText>
                </View>
                {(data?.advocateWorkload ?? []).map((row) => (
                  <View key={row.advocate} style={styles.tableRow}>
                    <ThemedText style={[styles.rowPrimary, { flex: 1 }]}>{row.advocate}</ThemedText>
                    <ThemedText style={[styles.rowNum, styles.numCol]}>{row.activeCases}</ThemedText>
                    <ThemedText style={[styles.rowNum, styles.numCol]}>{row.upcomingHearings}</ThemedText>
                  </View>
                ))}
              </>
            )}
          </View>
        </View>

        <View style={[styles.colSide, isDesktop ? { flex: 1 } : null]}>
          {/* Schedule & follow-ups */}
          <View style={styles.sheet}>
            <View style={styles.sheetHeader}>
              <ThemedText type="section">Schedule & follow-ups</ThemedText>
            </View>
            {scheduleRows.map((row) => (
              <Pressable
                key={row.label}
                onPress={row.onPress}
                style={({ pressed }) => [styles.tableRow, pressed ? styles.rowPressed : null]}
                accessibilityRole="button"
              >
                <ThemedText style={styles.rowSecondary}>{row.label}</ThemedText>
                <ThemedText style={styles.rowNum}>{row.value}</ThemedText>
              </Pressable>
            ))}
          </View>

          {/* Courts today */}
          <View style={styles.sheet}>
            <View style={styles.sheetHeader}>
              <ThemedText type="section">Courts today</ThemedText>
              <Pressable accessibilityRole="button" onPress={() => router.push(`/summary/${today}`)}>
                <ThemedText style={styles.sheetLink}>Summary →</ThemedText>
              </Pressable>
            </View>
            {(data?.courtWiseToday ?? []).length === 0 ? (
              <View style={styles.emptyPad}>
                <ThemedText type="muted">No court listings for today.</ThemedText>
              </View>
            ) : (
              (data?.courtWiseToday ?? []).map((row) => (
                <Pressable
                  key={row.court}
                  onPress={() => router.push(`/day/${today}`)}
                  style={({ pressed }) => [styles.tableRow, pressed ? styles.rowPressed : null]}
                  accessibilityRole="button"
                >
                  <ThemedText style={[styles.rowPrimary, { flex: 1 }]}>{row.court}</ThemedText>
                  <Badge label={`${row.count} listed`} tone="neutral" />
                </Pressable>
              ))
            )}
          </View>

          {/* Operational shortcuts */}
          <View style={styles.sheet}>
            <View style={styles.sheetHeader}>
              <ThemedText type="section">Actions</ThemedText>
            </View>
            <View style={styles.quickActions}>
              <ThemedButton title="Pending updates" variant="secondary" small onPress={() => router.push('/diary/pending')} />
              <ThemedButton title="Assign next dates" variant="secondary" small onPress={() => router.push('/diary/awaiting')} />
              <ThemedButton title="Tasks" variant="ghost" small onPress={() => router.push('/tasks')} />
              <ThemedButton title="Clients" variant="ghost" small onPress={() => router.push('/clients')} />
            </View>
          </View>
        </View>
      </View>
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
  headerText: { gap: 3 },
  dateStamp: {
    fontFamily: Fonts.mono,
    fontSize: 11,
    letterSpacing: 0.7,
    textTransform: 'uppercase',
    color: Workspace.brass,
  },
  headerActions: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
  kpiStrip: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  kpiCell: {
    flex: 1,
    minWidth: 150,
    paddingVertical: 18,
    paddingHorizontal: 22,
    gap: 4,
  },
  kpiCellMobile: {
    width: '50%',
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  kpiDividerLeft: {
    borderLeftWidth: 1,
    borderLeftColor: Workspace.borderSubtle,
  },
  kpiValue: {
    fontFamily: Fonts.mono,
    fontSize: 30,
    lineHeight: 34,
    fontWeight: '500',
    color: Workspace.ink,
    fontVariant: ['tabular-nums'],
  },
  kpiBrass: { color: Workspace.brass },
  kpiWarn: { color: Workspace.warning },
  kpiDanger: { color: Workspace.danger },
  kpiLabel: {
    fontSize: 12,
    fontWeight: '500',
    color: Workspace.inkMuted,
  },
  columns: { gap: Spacing.l },
  columnsDesktop: { flexDirection: 'row', alignItems: 'flex-start' },
  colMain: { gap: Spacing.l },
  colSide: { gap: Spacing.l },
  sheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  sheetHeader: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.s,
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    backgroundColor: Workspace.surfaceSubtle,
  },
  sheetTitleGroup: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'baseline', gap: 8, flexShrink: 1 },
  sheetMeta: {
    fontFamily: Fonts.mono,
    fontSize: 11,
    color: Workspace.inkMuted,
  },
  sheetLink: {
    fontFamily: Fonts.mono,
    fontSize: 11.5,
    fontWeight: '500',
    color: Workspace.brass,
  },
  hearingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  hearingMain: { flex: 1, gap: 3, minWidth: 0 },
  hearingTop: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  caseNo: { fontSize: 13.5, fontWeight: '600', color: Workspace.ink, fontFamily: Fonts.mono },
  hearingTitle: { fontSize: 13.5, color: Workspace.inkBody },
  tableHead: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 8,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    backgroundColor: Workspace.surfaceMuted,
  },
  colHead: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    textTransform: 'uppercase',
    letterSpacing: 0.9,
    color: Workspace.inkMuted,
  },
  tableRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 12,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowPressed: { backgroundColor: Workspace.surfaceHover },
  rowPrimary: { fontSize: 13.5, fontWeight: '500', color: Workspace.ink },
  rowSecondary: { fontSize: 13.5, color: Workspace.inkBody },
  rowNum: {
    fontFamily: Fonts.mono,
    fontSize: 13.5,
    fontWeight: '500',
    color: Workspace.ink,
    fontVariant: ['tabular-nums'],
  },
  numCol: { width: 72, textAlign: 'right' },
  emptyPad: { padding: Spacing.l },
  quickActions: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: Spacing.s,
    padding: Spacing.l,
  },
});
