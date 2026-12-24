import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { DiaryDayView, type GroupBy } from '@/components/diary-day-view';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Workspace } from '@/constants/theme';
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
    <Screen
      wide
      refresh={() => {
        void diaryQuery.refetch();
        void summaryQuery.refetch();
      }}
    >
      <View style={styles.topRow}>
        <ThemedButton
          title="← Diary"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/(tabs)/diary'))}
        />
        <ThemedButton title="Day summary →" variant="secondary" small onPress={() => router.push(`/summary/${day}`)} />
      </View>

      <View style={styles.header}>
        <ThemedText style={styles.mono}>{day}</ThemedText>
        <ThemedText type="title">{formatFriendly(day)}</ThemedText>
      </View>

      {diaryQuery.isLoading ? <LoadingView label="Loading day cause list…" /> : null}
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
  topRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  header: { gap: 2 },
  mono: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.brass },
});
