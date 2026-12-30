import { useMemo, useState } from 'react';
import { Pressable, StyleSheet, View, useWindowDimensions } from 'react-native';
import { router } from 'expo-router';
import { useQueries } from '@tanstack/react-query';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { api } from '@/lib/api';
import { formatFriendly, monthGrid, monthLabel, todayISO, WEEKDAY_LABELS, type YearMonth } from '@/lib/date';
import { useCases, useTasks } from '@/lib/queries';
import { useSession } from '@/lib/session';
import type { CaseTask, DiaryItem, DiaryResponse, Page } from '@/lib/types';

function currentMonth(): YearMonth {
  const now = new Date();
  return { year: now.getFullYear(), month: now.getMonth() };
}

export default function CalendarScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 1024;
  const [month, setMonth] = useState<YearMonth>(currentMonth);
  const [selectedIso, setSelectedIso] = useState<string>(todayISO());
  const scope = useSession((state) => (state.user ? `${state.user.id}:${state.user.officeId ?? ''}` : ''));

  const days = useMemo(
    () => monthGrid(month).filter((cell): cell is { iso: string; day: number; inMonth: boolean } => Boolean(cell.iso)),
    [month],
  );
  const inMonthDays = days.filter((cell) => cell.inMonth);

  const dayQueries = useQueries({
    queries: inMonthDays.map((cell) => ({
      queryKey: ['diary', scope, cell.iso, 'court'] as const,
      queryFn: ({ signal }) => api.get<DiaryResponse>('/diary', { date: cell.iso, groupBy: 'court' }, signal),
      enabled: Boolean(scope),
      staleTime: 5 * 60_000,
    })),
  });

  const tasksQuery = useTasks({});
  const casesQuery = useCases({ size: 100, page: 0 });

  const hearingsByDate = new Map<string, DiaryItem[]>();
  inMonthDays.forEach((cell, index) => {
    const data = dayQueries[index]?.data;
    if (data?.items?.length) {
      hearingsByDate.set(cell.iso, data.items);
    }
  });

  const taskRows = Array.isArray(tasksQuery.data)
    ? tasksQuery.data
    : ((tasksQuery.data as Page<CaseTask> | undefined)?.content ?? []);
  const tasksByDate = new Map<string, CaseTask[]>();
  for (const task of taskRows) {
    if (task.dueDate) {
      const list = tasksByDate.get(task.dueDate) ?? [];
      list.push(task);
      tasksByDate.set(task.dueDate, list);
    }
  }

  const filingDeadlines = new Set<string>();
  for (const record of casesQuery.data?.content ?? []) {
    const deadline = (record as { filingDeadline?: string | null }).filingDeadline;
    if (deadline) filingDeadlines.add(deadline);
  }

  const isLoading = dayQueries.some((q) => q.isLoading) || tasksQuery.isLoading || casesQuery.isLoading;
  const firstError =
    dayQueries.find((q) => q.isError)?.error ?? tasksQuery.error ?? casesQuery.error ?? null;

  const shift = (delta: number) => {
    setMonth((current) => {
      const date = new Date(current.year, current.month + delta, 1);
      return { year: date.getFullYear(), month: date.getMonth() };
    });
  };

  const selectedHearings = hearingsByDate.get(selectedIso) ?? [];
  const selectedTasks = tasksByDate.get(selectedIso) ?? [];

  return (
    <Screen
      wide
      refresh={() => {
        for (const query of dayQueries) void query.refetch();
        void tasksQuery.refetch();
        void casesQuery.refetch();
      }}
    >
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Calendar</ThemedText>
          <ThemedText type="muted">Hearings, task due dates, and filing deadlines.</ThemedText>
        </View>
        <View style={styles.legendRow}>
          <View style={styles.legendItem}>
            <View style={[styles.dot, styles.dotBrass]} />
            <ThemedText type="muted">Hearing</ThemedText>
          </View>
          <View style={styles.legendItem}>
            <View style={[styles.dot, styles.dotWarn]} />
            <ThemedText type="muted">Task due</ThemedText>
          </View>
          <View style={styles.legendItem}>
            <View style={[styles.dot, styles.dotDanger]} />
            <ThemedText type="muted">Filing deadline</ThemedText>
          </View>
        </View>
      </View>

      <View style={[styles.layout, isDesktop ? styles.layoutDesktop : null]}>
        <View style={[styles.gridCol, isDesktop ? { flex: 1.8 } : null]}>
          <View style={styles.monthBar}>
            <ThemedButton title="← Prev" variant="ghost" small onPress={() => shift(-1)} />
            <ThemedText type="section">{monthLabel(month)}</ThemedText>
            <ThemedButton title="Next →" variant="ghost" small onPress={() => shift(1)} />
          </View>

          <View style={styles.calendarFrame}>
            <View style={styles.weekHeader}>
              {WEEKDAY_LABELS.map((label, index) => (
                <ThemedText key={`${label}-${index}`} style={styles.weekLabel}>
                  {label}
                </ThemedText>
              ))}
            </View>

            <View style={styles.grid}>
              {monthGrid(month).map((cell, index) => {
                const iso = cell.iso;
                if (!iso) {
                  return <View key={`empty-${index}`} style={[styles.cell, styles.cellOutside]} />;
                }
                const hCount = hearingsByDate.get(iso)?.length;
                const hasTask = tasksByDate.has(iso);
                const hasDeadline = filingDeadlines.has(iso);
                const isToday = iso === todayISO();
                const isSelected = iso === selectedIso;
                return (
                  <Pressable
                    key={iso}
                    accessibilityRole="button"
                    onPress={() => {
                      if (isDesktop) {
                        setSelectedIso(iso);
                      } else {
                        router.push(`/day/${iso}`);
                      }
                    }}
                    style={({ pressed }) => [
                      styles.cell,
                      !cell.inMonth ? styles.cellOutside : null,
                      isToday ? styles.cellToday : null,
                      isSelected && isDesktop ? styles.cellSelected : null,
                      pressed ? styles.cellPressed : null,
                    ]}
                  >
                    <ThemedText
                      style={[
                        styles.dayNum,
                        !cell.inMonth ? styles.dayOutside : null,
                        isToday ? styles.dayToday : null,
                      ]}
                    >
                      {cell.day}
                    </ThemedText>
                    <View style={styles.marks}>
                      {hCount ? <View style={[styles.dot, styles.dotBrass]} /> : null}
                      {hasTask ? <View style={[styles.dot, styles.dotWarn]} /> : null}
                      {hasDeadline ? <View style={[styles.dot, styles.dotDanger]} /> : null}
                    </View>
                    {hCount ? (
                      <ThemedText style={styles.countBadge}>{hCount}</ThemedText>
                    ) : null}
                  </Pressable>
                );
              })}
            </View>
          </View>
        </View>

        {isDesktop ? (
          <View style={styles.agendaPanel}>
            <View style={styles.agendaHeader}>
              <View>
                <ThemedText style={styles.agendaEyebrow}>Selected date</ThemedText>
                <ThemedText type="section">{formatFriendly(selectedIso)}</ThemedText>
              </View>
              <ThemedButton
                title="Open day →"
                variant="secondary"
                small
                onPress={() => router.push(`/day/${selectedIso}`)}
              />
            </View>

            <View style={styles.agendaSection}>
              <ThemedText style={styles.agendaLabel}>
                Hearings ({selectedHearings.length})
              </ThemedText>
              {selectedHearings.length === 0 ? (
                <ThemedText type="muted">No hearings listed on this date.</ThemedText>
              ) : (
                selectedHearings.map((item) => (
                  <Pressable
                    key={item.hearingId}
                    accessibilityRole="button"
                    onPress={() => router.push(`/case/${item.caseId}`)}
                    style={({ pressed }) => [styles.agendaItem, pressed ? styles.cellPressed : null]}
                  >
                    <View style={styles.agendaItemHead}>
                      <ThemedText style={styles.agendaCaseNo}>{item.caseNumber}</ThemedText>
                      <Badge label={item.hearingStatus ?? 'SCHEDULED'} tone={item.hearingStatus === 'COMPLETED' ? 'success' : 'gold'} />
                    </View>
                    <ThemedText numberOfLines={1} type="small">{item.title ?? '—'}</ThemedText>
                    <ThemedText numberOfLines={1} type="muted">{item.courtName ?? '—'}</ThemedText>
                  </Pressable>
                ))
              )}
            </View>

            <View style={styles.agendaSection}>
              <ThemedText style={styles.agendaLabel}>
                Tasks due ({selectedTasks.length})
              </ThemedText>
              {selectedTasks.length === 0 ? (
                <ThemedText type="muted">No tasks due on this date.</ThemedText>
              ) : (
                selectedTasks.map((task) => (
                  <Pressable
                    key={task.id}
                    accessibilityRole="button"
                    onPress={() => router.push('/tasks')}
                    style={styles.agendaItem}
                  >
                    <ThemedText style={styles.agendaTaskTitle}>{task.title}</ThemedText>
                    <Badge label={task.status ?? 'OPEN'} tone={task.status === 'DONE' ? 'success' : 'neutral'} />
                  </Pressable>
                ))
              )}
            </View>
          </View>
        ) : null}
      </View>

      {isLoading ? <LoadingView label="Loading calendar entries…" /> : null}
      {firstError ? (
        <ErrorView message="Some calendar entries could not be loaded." onRetry={() => void tasksQuery.refetch()} />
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
  legendRow: { flexDirection: 'row', gap: Spacing.l, flexWrap: 'wrap' },
  legendItem: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  layout: { gap: Spacing.l },
  layoutDesktop: { flexDirection: 'row', alignItems: 'flex-start' },
  gridCol: { gap: Spacing.m },
  monthBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  calendarFrame: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    overflow: 'hidden',
  },
  weekHeader: {
    flexDirection: 'row',
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  weekLabel: {
    flex: 1,
    textAlign: 'center',
    paddingVertical: 9,
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  grid: { flexDirection: 'row', flexWrap: 'wrap' },
  cell: {
    width: `${100 / 7}%`,
    minHeight: 76,
    padding: 8,
    borderRightWidth: 1,
    borderBottomWidth: 1,
    borderColor: Workspace.borderSubtle,
    justifyContent: 'space-between',
    backgroundColor: Workspace.surface,
  },
  cellOutside: { backgroundColor: Workspace.surfaceSubtle },
  cellToday: { backgroundColor: Workspace.brassSoft },
  cellSelected: { borderWidth: 1.5, borderColor: Workspace.brass },
  cellPressed: { backgroundColor: Workspace.surfaceHover },
  dayNum: { fontSize: 12.5, fontFamily: Fonts.mono, color: Workspace.ink },
  dayOutside: { color: Workspace.inkLight },
  dayToday: { color: Workspace.brassHover, fontWeight: '700' },
  marks: { flexDirection: 'row', gap: 4, flexWrap: 'wrap' },
  dot: { width: 6, height: 6, borderRadius: 1 },
  dotBrass: { backgroundColor: Workspace.brass },
  dotWarn: { backgroundColor: Workspace.warning },
  dotDanger: { backgroundColor: Workspace.danger },
  countBadge: { fontFamily: Fonts.mono, fontSize: 10.5, color: Workspace.inkMuted },
  agendaPanel: {
    flex: 1,
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  agendaHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: Spacing.l,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    backgroundColor: Workspace.surfaceSubtle,
    gap: Spacing.s,
  },
  agendaEyebrow: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.brass,
  },
  agendaSection: {
    padding: Spacing.l,
    gap: Spacing.s,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  agendaLabel: {
    fontFamily: Fonts.mono,
    fontSize: 10.5,
    letterSpacing: 0.8,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  agendaItem: {
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: 3,
  },
  agendaItemHead: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  agendaCaseNo: { fontFamily: Fonts.mono, fontSize: 13, fontWeight: '600', color: Workspace.ink },
  agendaTaskTitle: { fontSize: 13.5, color: Workspace.ink, fontWeight: '500' },
});
