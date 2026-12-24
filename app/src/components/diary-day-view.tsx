import { useMemo } from 'react';
import { Linking, Pressable, StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { Badge, Chip, ChipRow } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import type { DiaryGroup, DiaryItem } from '@/lib/types';

export type GroupBy = 'court' | 'advocate' | 'status';

function itemGroup(item: DiaryItem, groupBy: GroupBy): string {
  if (groupBy === 'court') return item.courtName || 'Unassigned court';
  if (groupBy === 'advocate') return item.assignedAdvocate || 'Unassigned advocate';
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
    <View style={styles.container}>
      <View style={styles.groupBar}>
        <ChipRow>
          <Chip label="By court" active={groupBy === 'court'} onPress={() => onGroupByChange('court')} />
          <Chip label="By advocate" active={groupBy === 'advocate'} onPress={() => onGroupByChange('advocate')} />
          <Chip label="By status" active={groupBy === 'status'} onPress={() => onGroupByChange('status')} />
        </ChipRow>
        <ThemedText style={styles.summaryMeta}>
          {items.length} {items.length === 1 ? 'hearing' : 'hearings'}
        </ThemedText>
      </View>

      {displayGroups.map((group) => {
        const groupItems =
          groups && groups.length > 0
            ? items.filter((item) => itemGroup(item, groupBy) === group.key || item.courtName === group.key)
            : items.filter((item) => itemGroup(item, groupBy) === group.key);
        return (
          <View key={`${group.key}-${group.count}`} style={styles.groupSheet}>
            <View style={styles.groupHeader}>
              <ThemedText type="section" style={styles.groupTitle}>{group.key}</ThemedText>
              <Badge label={`${group.count} listed`} tone="neutral" />
            </View>
            {groupItems.map((item) => (
              <DiaryRow key={item.hearingId} item={item} />
            ))}
          </View>
        );
      })}
    </View>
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
    <View style={styles.row}>
      <View style={styles.rowMain}>
        <View style={styles.rowTop}>
          <Pressable accessibilityRole="button" onPress={() => router.push(`/case/${item.caseId}`)}>
            <ThemedText style={styles.caseNo}>{item.caseNumber}</ThemedText>
          </Pressable>
          {item.internalRef ? <ThemedText style={styles.ref}>{item.internalRef}</ThemedText> : null}
          <Badge
            label={statusLabel(item.hearingStatus)}
            tone={item.hearingStatus === 'COMPLETED' ? 'success' : item.updated ? 'gold' : 'navy'}
          />
        </View>
        {item.title ? <ThemedText style={styles.title}>{item.title}</ThemedText> : null}
        <ThemedText type="muted">
          {item.courtName ?? '—'}
          {item.courtHall ? ` · Hall ${item.courtHall}` : ''}
          {item.hearingTime ? ` · ${item.hearingTime}` : ''}
          {item.causeListNo ? ` · List #${item.causeListNo}` : ''}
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
          <ThemedText type="muted">
            Stage: {item.stageName ?? '—'} · Purpose: {item.purposeName ?? '—'}
            {item.assignedAdvocate ? ` · ${item.assignedAdvocate}` : ''}
          </ThemedText>
        </View>
        {item.previousRemarks ? (
          <ThemedText type="muted" style={styles.previous}>Previous: {item.previousRemarks}</ThemedText>
        ) : null}
      </View>
      <View style={styles.rowActions}>
        <ThemedButton title="Record proceedings" variant="primary" small onPress={openHearingUpdate} />
      </View>
    </View>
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
  container: { gap: Spacing.l },
  groupBar: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.s,
  },
  summaryMeta: {
    fontFamily: Fonts.mono,
    fontSize: 12,
    color: Workspace.inkMuted,
  },
  groupSheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  groupHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: Spacing.l,
    paddingVertical: 11,
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  groupTitle: { fontSize: 19 },
  row: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowMain: { flex: 1, minWidth: 240, gap: 4 },
  rowTop: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: Spacing.s },
  caseNo: { fontSize: 13.5, fontWeight: '600', color: Workspace.ink, fontFamily: Fonts.mono, textDecorationLine: 'underline' },
  ref: { fontSize: 11, color: Workspace.inkMuted, fontFamily: Fonts.mono },
  title: { fontSize: 14, color: Workspace.ink, fontWeight: '500' },
  metaRow: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: Spacing.s },
  clientLink: { color: Workspace.brass, fontWeight: '500', textDecorationLine: 'underline' },
  previous: { color: Workspace.inkMuted, fontStyle: 'italic' },
  rowActions: { alignItems: 'flex-end' },
});
