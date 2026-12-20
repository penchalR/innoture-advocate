import { Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Badge, Card, ErrorView, LoadingView, Screen, SectionTitle } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { addDays, todayISO, weekStart } from '@/lib/date';
import { useDashboard } from '@/lib/queries';
import { useSession } from '@/lib/session';

interface CardDef {
  label: string;
  value?: number;
  target: () => void;
}

export default function DashboardScreen() {
  const { data, isLoading, isError, refetch } = useDashboard();
  const user = useSession((state) => state.user);

  const cards: CardDef[] = [
    { label: 'Active cases', value: data?.activeCases, target: () => router.push('/(tabs)/cases?status=ACTIVE') },
    {
      label: "Today's hearings",
      value: data?.todaysHearings,
      target: () => router.push(`/day/${todayISO()}`),
    },
    {
      label: "Tomorrow's hearings",
      value: data?.tomorrowsHearings,
      target: () => router.push(`/day/${addDays(todayISO(), 1)}`),
    },
    {
      label: 'This week',
      value: data?.weekHearings,
      target: () =>
        router.push({ pathname: '/(tabs)/diary', params: { mode: 'week', date: todayISO() } }),
    },
    { label: 'Updated today', value: data?.updatedToday, target: () => router.push(`/day/${todayISO()}`) },
    {
      label: 'Pending updates',
      value: data?.pendingUpdates,
      target: () => router.push('/diary/pending'),
    },
    {
      label: 'Awaiting next date',
      value: data?.awaitingNextDate,
      target: () => router.push('/diary/awaiting'),
    },
    {
      label: 'Filing deadlines',
      value: data?.upcomingFilingDeadlines,
      target: () => router.push('/tasks'),
    },
    {
      label: 'Overdue tasks',
      value: data?.overdueTasks,
      target: () => router.push('/(tabs)/more'),
    },
    {
      label: 'Disposed this month',
      value: data?.disposedThisMonth,
      target: () => router.push('/(tabs)/cases?status=DISPOSED'),
    },
  ];

  if (isLoading) {
    return <LoadingView label="Loading dashboard…" />;
  }
  if (isError) {
    return <ErrorView message="Could not load the dashboard." onRetry={() => void refetch()} />;
  }

  return (
    <Screen refresh={() => void refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Dashboard</ThemedText>
        <ThemedText type="muted">{user ? `Signed in as ${user.fullName} (${user.role})` : ''}</ThemedText>
      </ThemedView>
      <View style={styles.grid}>
        {cards.map((card) => (
          <Pressable key={card.label} onPress={card.target} style={styles.gridItem} accessibilityRole="button">
            <Card style={styles.card}>
              <ThemedText type="value">{card.value ?? '—'}</ThemedText>
              <ThemedText type="small">{card.label}</ThemedText>
            </Card>
          </Pressable>
        ))}
      </View>

      <SectionTitle>Courts today</SectionTitle>
      <Card>
        {(data?.courtWiseToday ?? []).map((row) => (
          <Pressable
            key={row.court}
            onPress={() => router.push(`/day/${todayISO()}`)}
            style={styles.listRow}
            accessibilityRole="button"
          >
            <ThemedText>{row.court}</ThemedText>
            <Badge label={`${row.count} hearings`} tone="navy" />
          </Pressable>
        ))}
        {(data?.courtWiseToday ?? []).length === 0 ? (
          <ThemedText type="muted">No hearings scheduled for today.</ThemedText>
        ) : null}
      </Card>

      <SectionTitle>Advocate workload</SectionTitle>
      <Card>
        {(data?.advocateWorkload ?? []).map((row) => (
          <View key={row.advocate} style={styles.listRow}>
            <ThemedText>{row.advocate}</ThemedText>
            <ThemedText type="muted">
              {row.activeCases} active · {row.upcomingHearings} upcoming
            </ThemedText>
          </View>
        ))}
        {(data?.advocateWorkload ?? []).length === 0 ? (
          <ThemedText type="muted">No advocate workload yet.</ThemedText>
        ) : null}
      </Card>

      <Pressable
        accessibilityRole="button"
        onPress={() => router.push(`/summary/${todayISO()}`)}
        style={styles.summaryLink}
      >
        <ThemedText style={styles.linkText}>View day summary for today →</ThemedText>
      </Pressable>
      <ThemedText type="muted">Week starting {weekStart(todayISO())}</ThemedText>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  gridItem: { width: '47%', flexGrow: 1 },
  card: { gap: Spacing.xs, backgroundColor: Palette.surface, borderColor: Palette.border, borderRadius: Radius.m },
  listRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s, paddingVertical: Spacing.xs },
  summaryLink: { paddingTop: Spacing.s },
  linkText: { color: Palette.navy, fontWeight: '600' },
});
