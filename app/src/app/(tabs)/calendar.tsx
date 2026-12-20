import { useMemo, useState } from 'react';
import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';
import { useQueries } from '@tanstack/react-query';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedView } from '@/components/themed-view';
import { Badge, ErrorView, LoadingView, Screen, SectionTitle } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { api } from '@/lib/api';
import { monthGrid, monthLabel, todayISO, WEEKDAY_LABELS, type YearMonth } from '@/lib/date';
import { useCases, useTasks } from '@/lib/queries';
import type { CaseTask, DiaryResponse, Page } from '@/lib/types';

function currentMonth(): YearMonth {
  const now = new Date();
  return { year: now.getFullYear(), month: now.getMonth() };
}

export default function CalendarScreen() {
  const [month, setMonth] = useState<YearMonth>(currentMonth);

  const days = useMemo(
    () => monthGrid(month).filter((cell): cell is { iso: string; day: number; inMonth: boolean } => Boolean(cell.iso)),
    [month],
  );
  const inMonthDays = days.filter((cell) => cell.inMonth);

  const dayQueries = useQueries({
    queries: inMonthDays.map((cell) => ({
      queryKey: ['diary', cell.iso] as const,
      queryFn: () => api.get<DiaryResponse>('/diary', { date: cell.iso, groupBy: 'court' }),
      staleTime: 5 * 60_000,
    })),
  });

  const tasksQuery = useTasks({});
  const casesQuery = useCases({ size: 100, page: 0 });

  const hearingCounts = new Map<string, number>();
  inMonthDays.forEach((cell, index) => {
    const data = dayQueries[index]?.data;
    if (data?.items?.length) {
      hearingCounts.set(cell.iso, data.items.length);
    }
  });

  const taskDates = new Set<string>();
  const taskRows = Array.isArray(tasksQuery.data)
    ? tasksQuery.data
    : ((tasksQuery.data as Page<CaseTask> | undefined)?.content ?? []);
  for (const task of taskRows) {
    if (task.dueDate) {
      taskDates.add(task.dueDate);
    }
  }

  const filingDeadlines = new Set<string>();
  const caseRows = casesQuery.data?.content ?? [];
  for (const record of caseRows) {
    const deadline = (record as { filingDeadline?: string | null }).filingDeadline;
    if (deadline) {
      filingDeadlines.add(deadline);
    }
  }

  const isLoading = dayQueries.some((query) => query.isLoading) || tasksQuery.isLoading || casesQuery.isLoading;
  const firstError =
    dayQueries.find((query) => query.isError)?.error ?? tasksQuery.error ?? casesQuery.error ?? null;

  const shift = (delta: number) => {
    setMonth((current) => {
      const date = new Date(current.year, current.month + delta, 1);
      return { year: date.getFullYear(), month: date.getMonth() };
    });
  };

  return (
    <Screen refresh={() => {
      for (const query of dayQueries) {
        void query.refetch();
      }
      void tasksQuery.refetch();
      void casesQuery.refetch();
    }}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Calendar</ThemedText>
        <ThemedText type="muted">Hearings, task due dates and filing deadlines.</ThemedText>
      </ThemedView>

      <View style={styles.monthNav}>
        <ThemedButton title="‹ Prev" variant="ghost" small onPress={() => shift(-1)} />
        <ThemedText type="section">{monthLabel(month)}</ThemedText>
        <ThemedButton title="Next ›" variant="ghost" small onPress={() => shift(1)} />
      </View>

      <View style={styles.legendRow}>
        <Badge label="Hearing" tone="navy" />
        <Badge label="Task due" tone="gold" />
        <Badge label="Filing deadline" tone="danger" />
      </View>

      <View style={styles.weekHeader}>
        {WEEKDAY_LABELS.map((label, index) => (
          <ThemedText key={`${label}-${index}`} type="muted" style={styles.weekLabel}>
            {label}
          </ThemedText>
        ))}
      </View>

      <View style={styles.grid}>
        {monthGrid(month).map((cell, index) => {
          if (!cell.iso) {
            return <View key={`empty-${index}`} style={styles.cell} />;
          }
          const hasHearing = hearingCounts.get(cell.iso) !== undefined;
          const hasTask = taskDates.has(cell.iso);
          const hasDeadline = filingDeadlines.has(cell.iso);
          const isToday = cell.iso === todayISO();
          return (
            <Pressable
              key={cell.iso}
              accessibilityRole="button"
              onPress={() => router.push(`/day/${cell.iso}`)}
              style={[
                styles.cell,
                cell.inMonth ? null : styles.cellOutside,
                isToday ? styles.cellToday : null,
              ]}
            >
              <ThemedText type="small" style={cell.inMonth ? null : styles.cellOutsideText}>
                {cell.day}
              </ThemedText>
              <View style={styles.dots}>
                {hasHearing ? <View style={[styles.dot, styles.dotNavy]} /> : null}
                {hasTask ? <View style={[styles.dot, styles.dotGold]} /> : null}
                {hasDeadline ? <View style={[styles.dot, styles.dotDanger]} /> : null}
              </View>
            </Pressable>
          );
        })}
      </View>

      {isLoading ? <LoadingView label="Loading calendar marks…" /> : null}
      {firstError ? <ErrorView message="Some calendar data could not be loaded." onRetry={() => void tasksQuery.refetch()} /> : null}

      <SectionTitle>Open a date</SectionTitle>
      <ThemedText type="muted">
        Tap any day to view the diary for that date. Today is {todayISO()}.
      </ThemedText>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  monthNav: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  legendRow: { flexDirection: 'row', gap: Spacing.s, flexWrap: 'wrap' },
  weekHeader: { flexDirection: 'row' },
  weekLabel: { flex: 1, textAlign: 'center' },
  grid: { flexDirection: 'row', flexWrap: 'wrap' },
  cell: {
    width: `${100 / 7}%`,
    aspectRatio: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 2,
    borderRadius: Radius.s,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: Palette.border,
  },
  cellOutside: { backgroundColor: Palette.surface },
  cellOutsideText: { color: Palette.textSecondary },
  cellToday: { borderColor: Palette.gold, borderWidth: 2 },
  dots: { flexDirection: 'row', gap: 3 },
  dot: { width: 6, height: 6, borderRadius: 3 },
  dotNavy: { backgroundColor: Palette.navy },
  dotGold: { backgroundColor: Palette.gold },
  dotDanger: { backgroundColor: Palette.danger },
});
