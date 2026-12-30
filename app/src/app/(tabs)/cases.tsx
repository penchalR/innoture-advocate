import { useEffect, useMemo, useState } from 'react';
import { Pressable, StyleSheet, TextInput, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, Chip, ChipRow, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCases, useReference } from '@/lib/queries';
import { CASE_PRIORITY_OPTIONS, CASE_STATUS_OPTIONS, type CaseFilters } from '@/lib/types';

function statusTone(status?: string | null): 'neutral' | 'success' | 'danger' | 'gold' | 'navy' {
  switch (status) {
    case 'DISPOSED':
      return 'success';
    case 'CLOSED':
      return 'neutral';
    case 'STAYED':
      return 'gold';
    case 'RESERVED':
      return 'navy';
    default:
      return 'gold';
  }
}

export default function CasesScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 960;
  const params = useLocalSearchParams<{ status?: string; q?: string }>();
  const reference = useReference();

  const [inputOverride, setInputOverride] = useState<string | null>(null);
  const input = inputOverride ?? params.q ?? '';
  const [q, setQ] = useState(params.q ?? '');
  const [showFilters, setShowFilters] = useState(false);
  const [statusOverride, setStatusOverride] = useState<string | null>(null);
  const status = statusOverride ?? params.status ?? '';
  const [courtId, setCourtId] = useState('');
  const [caseTypeId, setCaseTypeId] = useState('');
  const [stageId, setStageId] = useState('');
  const [advocateId, setAdvocateId] = useState('');
  const [priority, setPriority] = useState('');
  const [page, setPage] = useState(0);

  useEffect(() => {
    const timer = setTimeout(() => {
      setQ(input.trim());
      setPage(0);
    }, 280);
    return () => clearTimeout(timer);
  }, [input]);

  const filters: CaseFilters = useMemo(
    () => ({ q, status, courtId, caseTypeId, stageId, advocateId, priority, page, size: 20 }),
    [q, status, courtId, caseTypeId, stageId, advocateId, priority, page],
  );

  const casesQuery = useCases(filters);
  const activeFilterCount = [status, courtId, caseTypeId, stageId, advocateId, priority].filter(Boolean).length;

  const caseTypeOptions = (reference.data?.caseTypes ?? []).map((item) => ({ value: item.id, label: item.name }));
  const courtOptions = (reference.data?.courts ?? []).map((item) => ({
    value: item.id,
    label: item.location ? `${item.name} (${item.location})` : item.name,
  }));
  const stageOptions = (reference.data?.stages ?? []).map((item) => ({ value: item.id, label: item.name }));
  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({ value: item.id, label: item.fullName }));

  const toggle = (setter: (value: string) => void, current: string, value: string) => {
    setter(current === value ? '' : value);
    setPage(0);
  };

  const clearFilters = () => {
    setStatusOverride('');
    setCourtId('');
    setCaseTypeId('');
    setStageId('');
    setAdvocateId('');
    setPriority('');
    setPage(0);
  };

  const pageData = casesQuery.data;
  const total = pageData?.totalElements ?? 0;
  const items = pageData?.content ?? [];

  return (
    <Screen refresh={() => void casesQuery.refetch()} wide>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Cases</ThemedText>
          <ThemedText style={styles.countText}>
            {total} {total === 1 ? 'matter' : 'matters'} on register
          </ThemedText>
        </View>
        {!isDesktop ? (
          <ThemedButton title="+ New case" variant="primary" small onPress={() => router.push('/case/new')} />
        ) : null}
      </View>

      {/* Toolbar */}
      <View style={styles.toolbar}>
        <TextInput
          value={input}
          onChangeText={setInputOverride}
          placeholder="Search case number, CNR, title, or client"
          placeholderTextColor={Workspace.inkLight}
          style={styles.search}
        />
        <ThemedButton
          title={activeFilterCount > 0 ? `Filters (${activeFilterCount})` : 'Filters'}
          variant={showFilters || activeFilterCount > 0 ? 'secondary' : 'ghost'}
          small
          onPress={() => setShowFilters((v) => !v)}
        />
        {activeFilterCount > 0 ? (
          <ThemedButton title="Clear filters" variant="ghost" small onPress={clearFilters} />
        ) : null}
      </View>

      <ChipRow>
        <Chip label="All statuses" active={!status} onPress={() => { setStatusOverride(''); setPage(0); }} />
        {CASE_STATUS_OPTIONS.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={status === option.value}
            onPress={() => toggle(setStatusOverride, status, option.value)}
          />
        ))}
      </ChipRow>

      {showFilters ? (
        <View style={styles.filterDrawer}>
          {courtOptions.length > 0 ? (
            <View style={styles.filterSection}>
              <ThemedText style={styles.filterLabel}>Court</ThemedText>
              <ChipRow>
                {courtOptions.map((option) => (
                  <Chip key={option.value} label={option.label} active={courtId === option.value} onPress={() => toggle(setCourtId, courtId, option.value)} />
                ))}
              </ChipRow>
            </View>
          ) : null}
          {caseTypeOptions.length > 0 ? (
            <View style={styles.filterSection}>
              <ThemedText style={styles.filterLabel}>Case type</ThemedText>
              <ChipRow>
                {caseTypeOptions.map((option) => (
                  <Chip key={option.value} label={option.label} active={caseTypeId === option.value} onPress={() => toggle(setCaseTypeId, caseTypeId, option.value)} />
                ))}
              </ChipRow>
            </View>
          ) : null}
          {stageOptions.length > 0 ? (
            <View style={styles.filterSection}>
              <ThemedText style={styles.filterLabel}>Stage</ThemedText>
              <ChipRow>
                {stageOptions.map((option) => (
                  <Chip key={option.value} label={option.label} active={stageId === option.value} onPress={() => toggle(setStageId, stageId, option.value)} />
                ))}
              </ChipRow>
            </View>
          ) : null}
          {advocateOptions.length > 0 ? (
            <View style={styles.filterSection}>
              <ThemedText style={styles.filterLabel}>Assigned advocate</ThemedText>
              <ChipRow>
                {advocateOptions.map((option) => (
                  <Chip key={option.value} label={option.label} active={advocateId === option.value} onPress={() => toggle(setAdvocateId, advocateId, option.value)} />
                ))}
              </ChipRow>
            </View>
          ) : null}
          <View style={styles.filterSection}>
            <ThemedText style={styles.filterLabel}>Priority</ThemedText>
            <ChipRow>
              {CASE_PRIORITY_OPTIONS.map((option) => (
                <Chip key={option.value} label={option.label} active={priority === option.value} onPress={() => toggle(setPriority, priority, option.value)} />
              ))}
            </ChipRow>
          </View>
        </View>
      ) : null}

      {casesQuery.isLoading ? <LoadingView label="Loading cases…" /> : null}
      {casesQuery.isError ? (
        <ErrorView message={errorMessage(casesQuery.error)} onRetry={() => void casesQuery.refetch()} />
      ) : null}
      {!casesQuery.isLoading && !casesQuery.isError && items.length === 0 ? (
        <EmptyView message="No cases match the current search and filters." />
      ) : null}

      {items.length > 0 ? (
        <View style={styles.ledger}>
          {isDesktop ? (
            <View style={styles.tableHead}>
              <ThemedText style={[styles.colHead, styles.colCaseNo]}>Case No. / Ref</ThemedText>
              <ThemedText style={[styles.colHead, styles.colMatter]}>Matter & Client</ThemedText>
              <ThemedText style={[styles.colHead, styles.colCourt]}>Court & Stage</ThemedText>
              <ThemedText style={[styles.colHead, styles.colDate]}>Next Hearing</ThemedText>
              <ThemedText style={[styles.colHead, styles.colStatus]}>Status</ThemedText>
            </View>
          ) : null}

          {items.map((item) => (
            <Pressable
              key={item.id}
              accessibilityRole="button"
              onPress={() => router.push(`/case/${item.id}`)}
              style={({ pressed }) => [
                isDesktop ? styles.desktopRow : styles.mobileRow,
                pressed ? styles.rowPressed : null,
              ]}
            >
              {isDesktop ? (
                <>
                  <View style={styles.colCaseNo}>
                    <ThemedText style={styles.caseNoText}>{item.caseNumber}</ThemedText>
                    <ThemedText style={styles.refText}>{item.internalRef ?? '—'}</ThemedText>
                  </View>
                  <View style={styles.colMatter}>
                    <ThemedText numberOfLines={1} style={styles.matterTitle}>{item.title ?? '—'}</ThemedText>
                    <ThemedText numberOfLines={1} type="muted">{item.clientName ?? 'No client linked'}</ThemedText>
                  </View>
                  <View style={styles.colCourt}>
                    <ThemedText numberOfLines={1} style={styles.cellText}>{item.courtName ?? '—'}</ThemedText>
                    <ThemedText numberOfLines={1} type="muted">{item.stageName ?? '—'}</ThemedText>
                  </View>
                  <View style={styles.colDate}>
                    <ThemedText style={styles.dateText}>{item.nextHearingDate ?? '—'}</ThemedText>
                  </View>
                  <View style={styles.colStatus}>
                    <Badge label={item.status ?? 'ACTIVE'} tone={statusTone(item.status)} />
                  </View>
                </>
              ) : (
                <>
                  <View style={styles.mobileHead}>
                    <ThemedText style={styles.caseNoText}>{item.caseNumber}</ThemedText>
                    <Badge label={item.status ?? 'ACTIVE'} tone={statusTone(item.status)} />
                  </View>
                  {item.title ? <ThemedText style={styles.matterTitle}>{item.title}</ThemedText> : null}
                  <ThemedText type="muted">
                    {item.internalRef ? `${item.internalRef} · ` : ''}
                    {item.courtName ?? '—'}
                    {item.clientName ? ` · ${item.clientName}` : ''}
                  </ThemedText>
                  <ThemedText style={styles.dateText}>
                    Next hearing: {item.nextHearingDate ?? '—'}
                  </ThemedText>
                </>
              )}
            </Pressable>
          ))}
        </View>
      ) : null}

      <View style={styles.pager}>
        <ThemedButton
          title="← Previous"
          variant="ghost"
          small
          disabled={page === 0}
          onPress={() => setPage((current) => Math.max(0, current - 1))}
        />
        <ThemedText style={styles.pageLabel}>
          Page {page + 1} of {Math.max(1, Math.ceil(total / 20))}
        </ThemedText>
        <ThemedButton
          title="Next →"
          variant="ghost"
          small
          disabled={(page + 1) * 20 >= total}
          onPress={() => setPage((current) => current + 1)}
        />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    gap: Spacing.m,
  },
  headerMeta: { gap: 2 },
  countText: {
    fontFamily: Fonts.mono,
    fontSize: 11.5,
    color: Workspace.inkMuted,
  },
  toolbar: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  search: {
    flex: 1,
    minWidth: 240,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    paddingHorizontal: 13,
    paddingVertical: 9,
    fontSize: 14,
    fontFamily: Fonts.body,
    color: Workspace.ink,
    backgroundColor: Workspace.surface,
  },
  filterDrawer: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    padding: Spacing.l,
    gap: Spacing.m,
  },
  filterSection: { gap: 6 },
  filterLabel: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  ledger: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  tableHead: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 9,
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    gap: Spacing.m,
  },
  colHead: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  desktopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: Spacing.m,
  },
  mobileRow: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: 4,
  },
  rowPressed: { backgroundColor: Workspace.surfaceHover },
  mobileHead: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  colCaseNo: { width: 175, gap: 2 },
  colMatter: { flex: 1.45, gap: 2, minWidth: 0 },
  colCourt: { flex: 1.15, gap: 2, minWidth: 0 },
  colDate: { width: 118 },
  colStatus: { width: 104, alignItems: 'flex-end' },
  caseNoText: { fontSize: 13.5, fontWeight: '600', color: Workspace.ink, fontFamily: Fonts.mono },
  refText: { fontSize: 11, color: Workspace.inkMuted, fontFamily: Fonts.mono },
  matterTitle: { fontSize: 14, color: Workspace.ink, fontWeight: '500' },
  cellText: { fontSize: 13, color: Workspace.inkBody },
  dateText: { fontSize: 12.5, color: Workspace.brass, fontFamily: Fonts.mono, fontVariant: ['tabular-nums'] },
  pager: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: Spacing.l,
    paddingTop: Spacing.s,
    paddingBottom: 20,
  },
  pageLabel: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.inkMuted },
});
