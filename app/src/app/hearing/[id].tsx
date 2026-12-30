import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Controller, useForm } from 'react-hook-form';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Chip, ChipRow, ErrorView, LoadingView, Screen, SelectField, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { DATE_INPUT_HINT, normalizeDateInput } from '@/lib/date';
import {
  useRecordProceedings,
  useReference,
  useRescheduleHearing,
  type HearingProceedingsBody,
} from '@/lib/queries';
import { hearingUpdateSchema, zodMessage, type HearingUpdateValues } from '@/lib/schemas';
import { OUTCOME_OPTIONS } from '@/lib/types';

export default function HearingUpdateScreen() {
  const { id, caseId, caseNumber, caseTitle, hearingDate, hearingStatus } = useLocalSearchParams<{
    id: string;
    caseId?: string;
    caseNumber?: string;
    caseTitle?: string;
    hearingDate?: string;
    hearingStatus?: string;
  }>();
  const hearingId = id ?? '';
  const reference = useReference();
  const recordProceedings = useRecordProceedings();
  const rescheduleHearing = useRescheduleHearing();

  const [mode, setMode] = useState<'proceedings' | 'reschedule'>('proceedings');
  const [busy, setBusy] = useState(false);
  const [submitError, setSubmitError] = useState('');
  const [newDate, setNewDate] = useState('');
  const [reason, setReason] = useState('');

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

  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({ value: item.id, label: item.fullName }));
  const stageOptions = (reference.data?.stages ?? []).map((item) => ({ value: item.id, label: item.name }));
  const purposeOptions = (reference.data?.purposes ?? []).map((item) => ({ value: item.id, label: item.name }));

  const goBack = () => {
    if (router.canGoBack()) {
      router.back();
    } else if (caseId) {
      router.replace(`/case/${caseId}`);
    } else {
      router.replace('/(tabs)/diary');
    }
  };

  const submitProceedings = handleSubmit(async (rawValues) => {
    setSubmitError('');
    const parsed = hearingUpdateSchema.safeParse(rawValues);
    if (!parsed.success) {
      const field = parsed.error.issues[0]?.path[0] as keyof HearingUpdateValues | undefined;
      setError(field ?? 'proceedings', { message: zodMessage(parsed.error) ?? 'Please review the form.' });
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
      goBack();
    } catch (error) {
      setSubmitError(errorMessage(error));
    } finally {
      setBusy(false);
    }
  });

  const submitReschedule = async () => {
    if (busy) return;
    const date = normalizeDateInput(newDate);
    if (date === null) {
      setSubmitError(`New hearing date: ${DATE_INPUT_HINT}`);
      return;
    }
    setSubmitError('');
    setBusy(true);
    try {
      await rescheduleHearing.mutateAsync({
        hearingId,
        hearingDate: date,
        reason: reason.trim() || undefined,
      });
      goBack();
    } catch (error) {
      setSubmitError(errorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const canReschedule = !hearingStatus || hearingStatus === 'SCHEDULED';

  return (
    <Screen>
      <View style={styles.topRow}>
        <ThemedButton title="← Back" variant="ghost" small onPress={goBack} />
      </View>

      <View style={styles.header}>
        <ThemedText style={styles.mono}>{caseNumber ?? hearingId}{hearingDate ? ` · ${hearingDate}` : ''}</ThemedText>
        <ThemedText type="title">Hearing</ThemedText>
        {caseTitle ? <ThemedText type="muted">{caseTitle}</ThemedText> : null}
      </View>

      <ChipRow>
        <Chip label="Record proceedings" active={mode === 'proceedings'} onPress={() => { setMode('proceedings'); setSubmitError(''); }} />
        {canReschedule ? (
          <Chip label="Reschedule date" active={mode === 'reschedule'} onPress={() => { setMode('reschedule'); setSubmitError(''); }} />
        ) : null}
      </ChipRow>

      {submitError ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{submitError}</ThemedText>
        </View>
      ) : null}

      {mode === 'proceedings' ? (
        <View style={styles.sheet}>
          {reference.isLoading ? <LoadingView label="Loading office reference options…" /> : null}
          {reference.isError ? <ErrorView message={errorMessage(reference.error)} onRetry={() => void reference.refetch()} /> : null}
          <Controller
            control={control}
            name="attendedAdvocateId"
            render={({ field: { value, onChange } }) => (
              <SelectField label="Attended advocate" options={advocateOptions} value={value ?? ''} onChange={onChange} />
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
            name="proceedings"
            render={({ field: { value, onChange }, fieldState }) => (
              <TextField label="Proceedings *" value={value ?? ''} onChangeText={onChange} multiline error={fieldState.error?.message} placeholder="Summary of what transpired in court" />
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
            name="stageId"
            render={({ field: { value, onChange } }) => (
              <SelectField label="Stage after hearing" options={stageOptions} value={value ?? ''} onChange={onChange} />
            )}
          />
          <Controller
            control={control}
            name="nextHearingDate"
            render={({ field: { value, onChange }, fieldState }) => (
              <TextField label="Next hearing date" value={value ?? ''} onChangeText={onChange} placeholder="YYYY-MM-DD" hint="Leave blank if not yet fixed" error={fieldState.error?.message} />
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
              <TextField label="Filing deadline" value={value ?? ''} onChangeText={onChange} placeholder="YYYY-MM-DD" error={fieldState.error?.message} />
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
          <View style={styles.endRow}>
            <ThemedButton title={busy ? 'Saving…' : 'Record proceedings'} variant="primary" onPress={() => void submitProceedings()} disabled={busy || !reference.data} />
          </View>
        </View>
      ) : (
        <View style={styles.sheet}>
          <ThemedText type="muted">
            Reschedule updates this scheduled listing and maintains the case&apos;s next hearing date and audit log.
          </ThemedText>
          <TextField label="New hearing date *" value={newDate} onChangeText={setNewDate} placeholder="DD/MM/YYYY or YYYY-MM-DD" />
          <TextField label="Reason for reschedule" value={reason} onChangeText={setReason} multiline placeholder="e.g. Judge on leave / adjourned on request" />
          <View style={styles.endRow}>
            <ThemedButton title={busy ? 'Updating…' : 'Reschedule hearing'} variant="primary" onPress={() => void submitReschedule()} disabled={busy} />
          </View>
        </View>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row' },
  header: { gap: 3 },
  mono: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.brass },
  sheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    padding: Spacing.xl,
    gap: Spacing.m,
  },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end', paddingTop: Spacing.xs },
  errorBox: {
    backgroundColor: Workspace.dangerBg,
    borderWidth: 1,
    borderColor: Workspace.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Workspace.danger, fontSize: 13 },
});
