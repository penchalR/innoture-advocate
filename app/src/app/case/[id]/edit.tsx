import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { CaseForm } from '@/components/case-form';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { ErrorView, LoadingView, Screen } from '@/components/ui';
import { Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCase, useUpdateCase } from '@/lib/queries';

export default function EditCaseScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';
  const caseQuery = useCase(caseId);
  const updateCase = useUpdateCase(caseId);
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState('');

  if (caseQuery.isLoading) return <LoadingView label="Loading case…" />;
  if (caseQuery.isError || !caseQuery.data) {
    return <ErrorView message={errorMessage(caseQuery.error)} onRetry={() => void caseQuery.refetch()} />;
  }

  const record = caseQuery.data;

  return (
    <Screen>
      <View style={styles.topRow}>
        <ThemedButton
          title="← Back to case"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace(`/case/${caseId}`))}
        />
      </View>
      <View style={styles.header}>
        <ThemedText type="title">Edit {record.caseNumber}</ThemedText>
        <ThemedText type="muted">Update case identification, court listing, parties, assignment, or remarks.</ThemedText>
      </View>

      {formError ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{formError}</ThemedText>
        </View>
      ) : null}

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
        submitLabel={busy ? 'Saving changes…' : 'Save changes'}
        onSubmit={async (values) => {
          setBusy(true);
          setFormError('');
          try {
            await updateCase.mutateAsync(values);
            router.replace(`/case/${caseId}`);
          } catch (error) {
            setFormError(errorMessage(error));
          } finally {
            setBusy(false);
          }
        }}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row' },
  header: { gap: 4 },
  errorBox: {
    backgroundColor: Workspace.dangerBg,
    borderWidth: 1,
    borderColor: Workspace.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Workspace.danger, fontSize: 13 },
});
