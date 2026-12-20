import { useState } from 'react';
import { StyleSheet } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { DiaryDayView, type GroupBy } from '@/components/diary-day-view';
import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { useDiary, useDaySummary } from '@/lib/queries';

export default function DayDiaryScreen() {
  const { date } = useLocalSearchParams<{ date: string }>();
  const day = date ?? '';
  const diaryQuery = useDiary(day);
  const summaryQuery = useDaySummary(day);
  const [groupBy, setGroupBy] = useState<GroupBy>('court');

  return (
    <Screen refresh={() => {
      void diaryQuery.refetch();
      void summaryQuery.refetch();
    }}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">{formatFriendly(day)}</ThemedText>
        <ThemedText
          type="muted"
          onPress={() => router.push(`/summary/${day}`)}
        >
          Open day summary for this date →
        </ThemedText>
      </ThemedView>

      {diaryQuery.isLoading ? <LoadingView label="Loading day diary…" /> : null}
      {diaryQuery.isError ? (
        <ErrorView message={errorMessage(diaryQuery.error)} onRetry={() => void diaryQuery.refetch()} />
      ) : null}
      {!diaryQuery.isLoading && !diaryQuery.isError && (diaryQuery.data?.items ?? []).length === 0 ? (
        <EmptyView message="No hearings scheduled on this date." />
      ) : null}
      {(diaryQuery.data?.items ?? []).length > 0 ? (
        <DiaryDayView
          items={diaryQuery.data?.items ?? []}
          groups={diaryQuery.data?.groups}
          groupBy={groupBy}
          onGroupByChange={setGroupBy}
        />
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
});
