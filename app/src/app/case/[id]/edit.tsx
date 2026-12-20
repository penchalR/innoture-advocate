import { useState } from 'react';
import { Alert, ScrollView, StyleSheet } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { CaseForm } from '@/components/case-form';
import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ErrorView, LoadingView } from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCase, useUpdateCase } from '@/lib/queries';

export default function EditCaseScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseQuery = useCase(id ?? '');
  const updateCase = useUpdateCase(id ?? '');
  const [busy, setBusy] = useState(false);

  if (caseQuery.isLoading) {
    return <LoadingView label="Loading case…" />;
  }
  if (caseQuery.isError || !caseQuery.data) {
    return <ErrorView message={errorMessage(caseQuery.error)} onRetry={() => void caseQuery.refetch()} />;
  }

  const record = caseQuery.data;

  return (
    <ThemedView style={styles.page}>
      <ScrollView contentContainerStyle={styles.content}>
        <ThemedText type="muted">
          Editable subset only: identifiers, type, title, court, client, parties, dates, stage, advocate,
          priority and remarks.
        </ThemedText>
        <CaseForm
          initial={{
            caseNumber: record.caseNumber ?? '',
            caseYear: record.caseYear !== undefined && record.caseYear !== null ? String(record.caseYear) : '',
            cnrNumber: record.cnrNumber ?? '',
            caseTypeId: record.caseTypeId ?? '',
            title: record.title ?? '',
            courtId: record.courtId ?? '',
            courtHall: record.courtHall ?? '',
            judgeName: record.judgeName ?? '',
            clientId: record.clientId ?? '',
            representingParty: record.representingParty ?? '',
            oppositeParty: record.oppositeParty ?? '',
            oppositeAdvocate: record.oppositeAdvocate ?? '',
            filingDate: record.filingDate ?? '',
            registrationDate: record.registrationDate ?? '',
            stageId: record.stageId ?? '',
            assignedAdvocateId: record.assignedAdvocateId ?? '',
            priority: record.priority ? String(record.priority) : '',
            remarks: record.remarks ?? '',
          }}
          submitLabel={busy ? 'Saving…' : 'Save changes'}
          onSubmit={async (values) => {
            setBusy(true);
            try {
              await updateCase.mutateAsync(values);
              Alert.alert('Saved', 'Case details updated.');
              router.back();
            } catch (error) {
              Alert.alert('Could not save case', errorMessage(error));
            } finally {
              setBusy(false);
            }
          }}
        />
      </ScrollView>
    </ThemedView>
  );
}

const styles = StyleSheet.create({
  page: { flex: 1 },
  content: { padding: Spacing.l, gap: Spacing.l, paddingBottom: Spacing.xl * 2 },
});
