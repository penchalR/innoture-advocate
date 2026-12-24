import { useMemo, useState } from 'react';
import { StyleSheet, TextInput, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useQueries } from '@tanstack/react-query';

import { DiaryDayView, type GroupBy } from '@/components/diary-day-view';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Chip, ChipRow, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { api, errorMessage } from '@/lib/api';
import { addDays, formatFriendly, todayISO, weekDates } from '@/lib/date';
import { useSession } from '@/lib/session';
import type { DiaryItem, DiaryResponse } from '@/lib/types';

type Mode = 'day' | 'week';

export default function DiaryScreen() {
  const params = useLocalSearchParams<{ mode?: string; date?: string }>();
  const scope = useSession((state) => (state.user ? `${state.user.id}:${state.user.officeId ?? ''}` : ''));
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
      queryKey: ['diary', scope, day, groupBy] as const,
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
    <Screen refresh={refresh} wide>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Diary</ThemedText>
          <ThemedText style={styles.dateSubtitle}>
            {mode === 'day'
              ? formatFriendly(date)
              : `${formatFriendly(days[0])} — ${formatFriendly(days[6])}`}
          </ThemedText>
        </View>
        <View style={styles.linksRow}>
          <ThemedButton title="Day summary" variant="ghost" small onPress={() => router.push(`/summary/${date}`)} />
          <ThemedButton title="Pending updates" variant="secondary" small onPress={() => router.push('/diary/pending')} />
          <ThemedButton title="Awaiting next date" variant="secondary" small onPress={() => router.push('/diary/awaiting')} />
        </View>
      </View>

      <View style={styles.controlsBar}>
        <ChipRow>
          <Chip label="Yesterday" onPress={() => goToDate(addDays(todayISO(), -1))} />
          <Chip
            label="Today"
            active={mode === 'day' && date === todayISO()}
            onPress={() => goToDate(todayISO())}
          />
          <Chip label="Tomorrow" onPress={() => goToDate(addDays(todayISO(), 1))} />
          <Chip
            label="This week"
            active={mode === 'week'}
            onPress={() => {
              setModeOverride('week');
              setDateOverride(todayISO());
            }}
          />
          <Chip
            label="Next week"
            onPress={() => {
              setModeOverride('week');
              setDateOverride(addDays(todayISO(), 7));
            }}
          />
        </ChipRow>

        <View style={styles.jumpRow}>
          <TextInput
            value={customDate}
            onChangeText={setCustomDate}
            placeholder="YYYY-MM-DD"
            placeholderTextColor={Workspace.inkLight}
            style={styles.customInput}
            autoCapitalize="none"
          />
          <ThemedButton
            title="Open date"
            variant="ghost"
            small
            onPress={() => {
              const value = customDate.trim();
              if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
                goToDate(value);
              }
            }}
          />
        </View>
      </View>

      {anyLoading ? <LoadingView label="Loading cause list…" /> : null}
      {firstError ? <ErrorView message={errorMessage(firstError)} onRetry={refresh} /> : null}
      {!anyLoading && !firstError && items.length === 0 ? (
        <EmptyView message="No hearings scheduled for the selected date range." />
      ) : null}
      {items.length > 0 ? (
        <DiaryDayView items={items} groupBy={groupBy} onGroupByChange={setGroupBy} />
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
  dateSubtitle: {
    fontFamily: Fonts.mono,
    fontSize: 12,
    color: Workspace.brass,
  },
  linksRow: { flexDirection: 'row', gap: Spacing.s, flexWrap: 'wrap' },
  controlsBar: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.m,
    paddingBottom: Spacing.m,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  jumpRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, width: 250 },
  customInput: {
    flex: 1,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    paddingHorizontal: 11,
    paddingVertical: 7,
    fontSize: 12.5,
    fontFamily: Fonts.mono,
    color: Workspace.ink,
    backgroundColor: Workspace.surface,
  },
});
