import { useState } from 'react';
import { Alert, ScrollView, StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Controller, useForm } from 'react-hook-form';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { SelectField, TextField } from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useRecordProceedings, useReference, type HearingProceedingsBody } from '@/lib/queries';
import { hearingUpdateSchema, zodMessage, type HearingUpdateValues } from '@/lib/schemas';
import { OUTCOME_OPTIONS } from '@/lib/types';

export default function HearingUpdateScreen() {
  const { id, caseNumber, caseTitle } = useLocalSearchParams<{ id: string; caseNumber?: string; caseTitle?: string }>();
  const hearingId = id ?? '';
  const reference = useReference();
  const recordProceedings = useRecordProceedings();
  const [busy, setBusy] = useState(false);

  const { control, handleSubmit, setError } = useForm<HearingUpdateValues>({
    defaultValues: {
      attendedAdvocateId: '',
      proceedings: '',
      courtDirections: '',
      outcome: '',
      stageId: '',
      nextHearingDate: '',
      nextHearingPurposeId: '',
      documentsRequired: '',
      filingDeadline: '',
      followUpActions: '',
      remarks: '',
    },
  });

  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({
    value: item.id,
    label: item.fullName,
  }));
  const stageOptions = (reference.data?.stages ?? []).map((item) => ({ value: item.id, label: item.name }));
  const purposeOptions = (reference.data?.purposes ?? []).map((item) => ({ value: item.id, label: item.name }));

  const submit = handleSubmit(async (rawValues) => {
    const parsed = hearingUpdateSchema.safeParse(rawValues);
    if (!parsed.success) {
      setError('proceedings', { message: zodMessage(parsed.error) ?? 'Please review the form.' });
      return;
    }
    setBusy(true);
    try {
      const body: HearingProceedingsBody = {
        attendedAdvocateId: parsed.data.attendedAdvocateId,
        proceedings: parsed.data.proceedings,
        courtDirections: parsed.data.courtDirections,
        outcome: parsed.data.outcome,
        stageId: parsed.data.stageId,
        nextHearingDate: parsed.data.nextHearingDate,
        nextHearingPurposeId: parsed.data.nextHearingPurposeId,
        documentsRequired: parsed.data.documentsRequired,
        filingDeadline: parsed.data.filingDeadline,
        followUpActions: parsed.data.followUpActions,
        remarks: parsed.data.remarks,
      };
      await recordProceedings.mutateAsync({ hearingId, body });
      Alert.alert('Hearing updated', 'Proceedings recorded successfully.');
      router.back();
    } catch (error) {
      Alert.alert('Could not record proceedings', errorMessage(error));
    } finally {
      setBusy(false);
    }
  });

  return (
    <ThemedView style={styles.page}>
      <ScrollView contentContainerStyle={styles.content}>
        <View style={styles.header}>
          <ThemedText type="title">Hearing update</ThemedText>
          <ThemedText type="muted">{caseNumber ?? hearingId}</ThemedText>
          {caseTitle ? <ThemedText type="small">{caseTitle}</ThemedText> : null}
        </View>

        <Controller
          control={control}
          name="attendedAdvocateId"
          render={({ field: { value, onChange } }) => (
            <SelectField label="Attended advocate" options={advocateOptions} value={value ?? ''} onChange={onChange} />
          )}
        />
        <Controller
          control={control}
          name="proceedings"
          render={({ field: { value, onChange }, fieldState }) => (
            <TextField label="Proceedings *" value={value ?? ''} onChangeText={onChange} multiline error={fieldState.error?.message} />
          )}
        />
        <Controller
          control={control}
          name="courtDirections"
          render={({ field: { value, onChange } }) => (
            <TextField label="Court directions" value={value ?? ''} onChangeText={onChange} multiline />
          )}
        />
        <Controller
          control={control}
          name="outcome"
          render={({ field: { value, onChange }, fieldState }) => (
            <SelectField label="Outcome *" options={OUTCOME_OPTIONS} value={value ?? ''} onChange={onChange} allowClear={false} error={fieldState.error?.message} />
          )}
        />
        <Controller
          control={control}
          name="stageId"
          render={({ field: { value, onChange } }) => (
            <SelectField label="Case stage after hearing" options={stageOptions} value={value ?? ''} onChange={onChange} />
          )}
        />
        <Controller
          control={control}
          name="nextHearingDate"
          render={({ field: { value, onChange }, fieldState }) => (
            <TextField label="Next hearing date" value={value ?? ''} onChangeText={onChange} hint="YYYY-MM-DD; leave blank if not fixed" error={fieldState.error?.message} />
          )}
        />
        <Controller
          control={control}
          name="nextHearingPurposeId"
          render={({ field: { value, onChange } }) => (
            <SelectField label="Next hearing purpose" options={purposeOptions} value={value ?? ''} onChange={onChange} />
          )}
        />
        <Controller
          control={control}
          name="documentsRequired"
          render={({ field: { value, onChange } }) => (
            <TextField label="Documents required" value={value ?? ''} onChangeText={onChange} multiline />
          )}
        />
        <Controller
          control={control}
          name="filingDeadline"
          render={({ field: { value, onChange }, fieldState }) => (
            <TextField label="Filing deadline" value={value ?? ''} onChangeText={onChange} hint="YYYY-MM-DD" error={fieldState.error?.message} />
          )}
        />
        <Controller
          control={control}
          name="followUpActions"
          render={({ field: { value, onChange } }) => (
            <TextField label="Follow-up actions" value={value ?? ''} onChangeText={onChange} multiline />
          )}
        />
        <Controller
          control={control}
          name="remarks"
          render={({ field: { value, onChange } }) => (
            <TextField label="Remarks" value={value ?? ''} onChangeText={onChange} multiline />
          )}
        />

        <ThemedButton title={busy ? 'Saving…' : 'Record proceedings'} onPress={() => void submit()} disabled={busy} />
      </ScrollView>
    </ThemedView>
  );
}

const styles = StyleSheet.create({
  page: { flex: 1 },
  content: { padding: Spacing.l, gap: Spacing.l, paddingBottom: Spacing.xl * 2 },
  header: { gap: Spacing.xs },
});
