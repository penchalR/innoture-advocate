import { useMemo, useState } from 'react';
import { StyleSheet, TextInput, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useQueries } from '@tanstack/react-query';

import { DiaryDayView, type GroupBy } from '@/components/diary-day-view';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedView } from '@/components/themed-view';
import { Chip, ChipRow, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { api, errorMessage } from '@/lib/api';
import { addDays, formatFriendly, todayISO, weekDates } from '@/lib/date';
import type { DiaryItem, DiaryResponse } from '@/lib/types';

type Mode = 'day' | 'week';

export default function DiaryScreen() {
  const params = useLocalSearchParams<{ mode?: string; date?: string }>();
  const modeParam: Mode | null = params.mode === 'week' ? 'week' : params.mode === 'day' ? 'day' : null;
  const [modeOverride, setModeOverride] = useState<Mode | null>(null);
  const mode: Mode = modeOverride ?? modeParam ?? 'day';
  const [dateOverride, setDateOverride] = useState<string | null>(null);
  const date = dateOverride ?? params.date ?? todayISO();
  const [groupBy, setGroupBy] = useState<GroupBy>('court');
  const [customDate, setCustomDate] = useState('');

  const days = useMemo(() => (mode === 'week' ? weekDates(date) : [date]), [mode, date]);

  const dayQueries = useQueries({
    queries: days.map((day) => ({
      queryKey: ['diary', day] as const,
      queryFn: () => api.get<DiaryResponse>('/diary', { date: day, groupBy }),
      staleTime: 60_000,
    })),
  });

  const anyLoading = dayQueries.some((query) => query.isLoading);
  const firstError = dayQueries.find((query) => query.isError)?.error;

  const items: DiaryItem[] = useMemo(() => {
    const merged: DiaryItem[] = [];
    for (const query of dayQueries) {
      merged.push(...(query.data?.items ?? []));
    }
    return merged;
  }, [dayQueries]);

  const refresh = () => {
    for (const query of dayQueries) {
      void query.refetch();
    }
  };

  const goToDate = (value: string) => {
    setDateOverride(value);
    setModeOverride('day');
  };

  return (
    <Screen refresh={refresh}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Diary</ThemedText>
        <ThemedText type="muted">
          {mode === 'day'
            ? formatFriendly(date)
            : `Week of ${formatFriendly(days[0])} to ${formatFriendly(days[6])}`}
        </ThemedText>
      </ThemedView>

      <ChipRow>
        <Chip label="Yesterday" onPress={() => goToDate(addDays(todayISO(), -1))} />
        <Chip
          label="Today"
          active={mode === 'day' && date === todayISO()}
          onPress={() => goToDate(todayISO())}
        />
        <Chip label="Tomorrow" onPress={() => goToDate(addDays(todayISO(), 1))} />
        <Chip label="This week" active={mode === 'week'} onPress={() => { setModeOverride('week'); setDateOverride(todayISO()); }} />
        <Chip label="Next week" onPress={() => { setModeOverride('week'); setDateOverride(addDays(todayISO(), 7)); }} />
      </ChipRow>

      <View style={styles.customRow}>
        <TextInput
          value={customDate}
          onChangeText={setCustomDate}
          placeholder="YYYY-MM-DD"
          placeholderTextColor={Palette.textSecondary}
          style={styles.customInput}
          autoCapitalize="none"
        />
        <ThemedButton
          title="Go"
          variant="secondary"
          small
          onPress={() => {
            const value = customDate.trim();
            if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
              goToDate(value);
            }
          }}
        />
      </View>

      <View style={styles.linksRow}>
        <ThemedButton title="Pending updates" variant="secondary" small onPress={() => router.push('/diary/pending')} />
        <ThemedButton title="Awaiting next date" variant="secondary" small onPress={() => router.push('/diary/awaiting')} />
      </View>

      {anyLoading ? <LoadingView label="Loading diary…" /> : null}
      {firstError ? <ErrorView message={errorMessage(firstError)} onRetry={refresh} /> : null}
      {!anyLoading && !firstError && items.length === 0 ? (
        <EmptyView message="No hearings for the selected date range." />
      ) : null}
      {items.length > 0 ? (
        <DiaryDayView items={items} groupBy={groupBy} onGroupByChange={setGroupBy} />
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  customRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.m },
  customInput: {
    flex: 1,
    borderWidth: 1,
    borderColor: Palette.border,
    borderRadius: Radius.s,
    paddingHorizontal: Spacing.m,
    paddingVertical: Spacing.s,
    fontSize: 16,
    color: Palette.text,
  },
  linksRow: { flexDirection: 'row', gap: Spacing.m, flexWrap: 'wrap' },
});
