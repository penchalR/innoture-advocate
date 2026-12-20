import { useEffect, useMemo, useState } from 'react';
import { Pressable, StyleSheet, TextInput, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, Card, Chip, ChipRow, EmptyView, ErrorView, LoadingView, Screen } from '@/components/ui';
import { Palette, Radius, Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCases, useReference } from '@/lib/queries';
import { CASE_PRIORITY_OPTIONS, CASE_STATUS_OPTIONS, type CaseFilters } from '@/lib/types';

export default function CasesScreen() {
  const params = useLocalSearchParams<{ status?: string }>();
  const reference = useReference();

  const [input, setInput] = useState('');
  const [q, setQ] = useState('');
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
    }, 350);
    return () => clearTimeout(timer);
  }, [input]);

  const filters: CaseFilters = useMemo(
    () => ({ q, status, courtId, caseTypeId, stageId, advocateId, priority, page, size: 20 }),
    [q, status, courtId, caseTypeId, stageId, advocateId, priority, page],
  );

  const casesQuery = useCases(filters);

  const caseTypeOptions = (reference.data?.caseTypes ?? []).map((item) => ({
    value: item.id,
    label: item.name,
  }));
  const courtOptions = (reference.data?.courts ?? []).map((item) => ({
    value: item.id,
    label: item.location ? `${item.name} (${item.location})` : item.name,
  }));
  const stageOptions = (reference.data?.stages ?? []).map((item) => ({ value: item.id, label: item.name }));
  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({
    value: item.id,
    label: item.fullName,
  }));

  const toggle = (setter: (value: string) => void, current: string, value: string) => {
    setter(current === value ? '' : value);
    setPage(0);
  };

  const pageData = casesQuery.data;
  const total = pageData?.totalElements ?? 0;
  const items = pageData?.content ?? [];

  return (
    <Screen refresh={() => void casesQuery.refetch()}>
      <View style={styles.headerRow}>
        <ThemedText type="title" style={styles.title}>Cases</ThemedText>
        <ThemedButton title="+ New case" variant="gold" small onPress={() => router.push('/case/new')} />
      </View>

      <TextInput
        value={input}
        onChangeText={setInput}
        placeholder="Search case no., CNR, ref, title, client, opposite party"
        placeholderTextColor={Palette.textSecondary}
        style={styles.search}
      />

      <ThemedText type="muted">Filters</ThemedText>
      <ChipRow>
        {CASE_STATUS_OPTIONS.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={status === option.value}
            onPress={() => toggle(setStatusOverride, status, option.value)}
          />
        ))}
      </ChipRow>
      <ChipRow>
        <Chip label={`Court${courtId ? ' ✓' : ''}`} active={Boolean(courtId)} onPress={() => undefined} />
        {courtOptions.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={courtId === option.value}
            onPress={() => toggle(setCourtId, courtId, option.value)}
          />
        ))}
      </ChipRow>
      <ChipRow>
        {caseTypeOptions.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={caseTypeId === option.value}
            onPress={() => toggle(setCaseTypeId, caseTypeId, option.value)}
          />
        ))}
      </ChipRow>
      <ChipRow>
        {stageOptions.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={stageId === option.value}
            onPress={() => toggle(setStageId, stageId, option.value)}
          />
        ))}
      </ChipRow>
      <ChipRow>
        {advocateOptions.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={advocateId === option.value}
            onPress={() => toggle(setAdvocateId, advocateId, option.value)}
          />
        ))}
      </ChipRow>
      <ChipRow>
        {CASE_PRIORITY_OPTIONS.map((option) => (
          <Chip
            key={option.value}
            label={`Priority: ${option.label}`}
            active={priority === option.value}
            onPress={() => toggle(setPriority, priority, option.value)}
          />
        ))}
      </ChipRow>

      <ThemedText type="muted">
        {total} case{total === 1 ? '' : 's'} found
      </ThemedText>

      {casesQuery.isLoading ? <LoadingView label="Loading cases…" /> : null}
      {casesQuery.isError ? (
        <ErrorView message={errorMessage(casesQuery.error)} onRetry={() => void casesQuery.refetch()} />
      ) : null}
      {!casesQuery.isLoading && !casesQuery.isError && items.length === 0 ? (
        <EmptyView message="No cases match the current search and filters." />
      ) : null}

      {items.map((item) => (
        <Pressable
          key={item.id}
          accessibilityRole="button"
          onPress={() => router.push(`/case/${item.id}`)}
        >
          <Card>
            <View style={styles.rowHeader}>
              <ThemedText type="cardTitle">{item.caseNumber}</ThemedText>
              <Badge label={item.status ?? 'ACTIVE'} tone={item.status === 'DISPOSED' ? 'success' : 'navy'} />
            </View>
            {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
            <ThemedText type="muted">
              {item.internalRef ? `Ref ${item.internalRef} · ` : ''}
              {item.courtName ?? '—'}
              {item.clientName ? ` · ${item.clientName}` : ''}
              {item.stageName ? ` · ${item.stageName}` : ''}
            </ThemedText>
            <ThemedText type="muted">
              Next hearing: {item.nextHearingDate ?? '—'}
            </ThemedText>
          </Card>
        </Pressable>
      ))}

      <View style={styles.pager}>
        <ThemedButton
          title="Previous"
          variant="ghost"
          small
          disabled={page === 0}
          onPress={() => setPage((current) => Math.max(0, current - 1))}
        />
        <ThemedText type="muted">Page {page + 1}</ThemedText>
        <ThemedButton
          title="Next"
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
  headerRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  title: { flex: 1 },
  search: {
    borderWidth: 1,
    borderColor: Palette.border,
    borderRadius: Radius.s,
    paddingHorizontal: Spacing.m,
    paddingVertical: Spacing.s + 2,
    fontSize: 16,
    color: Palette.text,
    backgroundColor: Palette.background,
  },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', gap: Spacing.s, alignItems: 'center' },
  pager: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: Spacing.l, paddingTop: Spacing.s },
});
