import { useMemo } from 'react';
import { Linking, Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Badge, Chip, ChipRow } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import type { DiaryGroup, DiaryItem } from '@/lib/types';

export type GroupBy = 'court' | 'advocate' | 'status';

function itemGroup(item: DiaryItem, groupBy: GroupBy): string {
  if (groupBy === 'court') {
    return item.courtName || 'Unassigned court';
  }
  if (groupBy === 'advocate') {
    return item.assignedAdvocate || 'Unassigned advocate';
  }
  return statusLabel(item.hearingStatus);
}

function statusLabel(status?: string | null): string {
  switch (status) {
    case 'COMPLETED':
      return 'Completed';
    case 'NOT_CONDUCTED':
      return 'Not conducted';
    case 'CANCELLED':
      return 'Cancelled';
    default:
      return 'Scheduled';
  }
}

export function DiaryDayView({
  items,
  groups,
  groupBy,
  onGroupByChange,
}: {
  items: DiaryItem[];
  groups?: DiaryGroup[];
  groupBy: GroupBy;
  onGroupByChange: (value: GroupBy) => void;
}) {
  const computed: DiaryGroup[] = useMemoGroups(items, groupBy);
  const displayGroups = groups && groups.length > 0 ? groups : computed;

  return (
    <ThemedView style={styles.container}>
      <ChipRow>
        <Chip label="Court" active={groupBy === 'court'} onPress={() => onGroupByChange('court')} />
        <Chip label="Advocate" active={groupBy === 'advocate'} onPress={() => onGroupByChange('advocate')} />
        <Chip label="Status" active={groupBy === 'status'} onPress={() => onGroupByChange('status')} />
      </ChipRow>
      <ThemedText type="muted">
        {items.length} hearing{items.length === 1 ? '' : 's'} in {displayGroups.length} group
        {displayGroups.length === 1 ? '' : 's'}
      </ThemedText>
      {displayGroups.map((group) => {
        const groupItems =
          groups && groups.length > 0
            ? items.filter((item) => itemGroup(item, groupBy) === group.key || item.courtName === group.key)
            : items.filter((item) => itemGroup(item, groupBy) === group.key);
        return (
          <View key={`${group.key}-${group.count}`} style={styles.group}>
            <View style={styles.groupHeader}>
              <ThemedText type="cardTitle" style={styles.groupTitle}>{group.key}</ThemedText>
              <Badge label={String(group.count)} tone="navy" />
            </View>
            {groupItems.map((item) => (
              <DiaryRow key={item.hearingId} item={item} />
            ))}
          </View>
        );
      })}
    </ThemedView>
  );
}

function DiaryRow({ item }: { item: DiaryItem }) {
  const openHearingUpdate = () => {
    router.push({
      pathname: '/hearing/[id]',
      params: {
        id: item.hearingId,
        caseId: item.caseId,
        caseNumber: item.caseNumber,
        caseTitle: item.title ?? '',
      },
    });
  };

  return (
    <ThemedView surface="card" style={styles.row}>
      <View style={styles.rowHeader}>
        <ThemedText type="cardTitle">{item.caseNumber}</ThemedText>
        <Badge
          label={statusLabel(item.hearingStatus)}
          tone={item.hearingStatus === 'COMPLETED' ? 'success' : item.updated ? 'gold' : 'navy'}
        />
      </View>
      {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
      <ThemedText type="muted">
        {item.courtName ?? '—'}
        {item.courtHall ? ` · Hall ${item.courtHall}` : ''}
        {item.hearingTime ? ` · ${item.hearingTime}` : ''}
        {item.causeListNo ? ` · List ${item.causeListNo}` : ''}
      </ThemedText>
      <View style={styles.metaRow}>
        {item.clientName ? (
          <Pressable
            accessibilityRole="link"
            onPress={() => {
              if (item.clientMobile) {
                void Linking.openURL(`tel:${item.clientMobile}`);
              }
            }}
          >
            <ThemedText type="small" style={styles.clientLink}>
              {item.clientName}
              {item.clientMobile ? ` (${item.clientMobile})` : ''}
            </ThemedText>
          </Pressable>
        ) : null}
      </View>
      <ThemedText type="muted">
        Stage: {item.stageName ?? '—'} · Purpose: {item.purposeName ?? '—'}
        {item.assignedAdvocate ? ` · Advocate: ${item.assignedAdvocate}` : ''}
      </ThemedText>
      {item.internalRef ? <ThemedText type="muted">Ref: {item.internalRef}</ThemedText> : null}
      {item.previousRemarks ? (
        <ThemedText type="muted">Previous: {item.previousRemarks}</ThemedText>
      ) : null}
      <View style={styles.rowActions}>
        <ThemedButton title="Update hearing" variant="gold" small onPress={openHearingUpdate} />
      </View>
    </ThemedView>
  );
}

function useMemoGroups(items: DiaryItem[], groupBy: GroupBy): DiaryGroup[] {
  return useMemo(() => {
    const counts = new Map<string, number>();
    for (const item of items) {
      const key = itemGroup(item, groupBy);
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    return Array.from(counts.entries())
      .map(([key, count]) => ({ key, count }))
      .sort((a, b) => a.key.localeCompare(b.key));
  }, [items, groupBy]);
}

const styles = StyleSheet.create({
  container: { gap: Spacing.m },
  group: { gap: Spacing.s },
  groupHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingTop: Spacing.s,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: Palette.border,
  },
  groupTitle: { color: Palette.navy },
  row: { gap: Spacing.xs, borderRadius: Radius.m },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  metaRow: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
  clientLink: { color: Palette.navy, textDecorationLine: 'underline' },
  rowActions: { flexDirection: 'row', justifyContent: 'flex-end', paddingTop: Spacing.xs },
});
