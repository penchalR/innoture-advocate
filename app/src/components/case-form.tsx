import { Controller, useForm } from 'react-hook-form';

import { ThemedButton } from '@/components/themed-touchable';
import { SelectField, TextField } from '@/components/ui';
import { caseFormSchema, zodMessage, type CaseFormValues } from '@/lib/schemas';
import { useReference } from '@/lib/queries';
import { CASE_PRIORITY_OPTIONS } from '@/lib/types';

export interface CaseFormProps {
  initial?: Partial<Record<keyof CaseFormValues, string>>;
  includeFirstHearing?: boolean;
  submitLabel: string;
  onSubmit: (values: Record<string, unknown>) => Promise<void> | void;
}

export function CaseForm({ initial, includeFirstHearing = false, submitLabel, onSubmit }: CaseFormProps) {
  const reference = useReference();
  const { control, handleSubmit, setError, formState } = useForm<CaseFormValues>({
    defaultValues: {
      caseNumber: initial?.caseNumber ?? '',
      caseYear: initial?.caseYear ?? '',
      cnrNumber: initial?.cnrNumber ?? '',
      caseTypeId: initial?.caseTypeId ?? '',
      title: initial?.title ?? '',
      courtId: initial?.courtId ?? '',
      courtHall: initial?.courtHall ?? '',
      judgeName: initial?.judgeName ?? '',
      clientId: initial?.clientId ?? '',
      representingParty: initial?.representingParty ?? '',
      oppositeParty: initial?.oppositeParty ?? '',
      oppositeAdvocate: initial?.oppositeAdvocate ?? '',
      filingDate: initial?.filingDate ?? '',
      registrationDate: initial?.registrationDate ?? '',
      stageId: initial?.stageId ?? '',
      assignedAdvocateId: initial?.assignedAdvocateId ?? '',
      priority: initial?.priority ?? '',
      remarks: initial?.remarks ?? '',
      firstHearingDate: initial?.firstHearingDate ?? '',
      firstHearingPurposeId: initial?.firstHearingPurposeId ?? '',
    },
  });

  const caseTypeOptions = (reference.data?.caseTypes ?? []).map((item) => ({ value: item.id, label: item.name }));
  const courtOptions = (reference.data?.courts ?? []).map((item) => ({
    value: item.id,
    label: item.location ? `${item.name} (${item.location})` : item.name,
  }));
  const stageOptions = (reference.data?.stages ?? []).map((item) => ({ value: item.id, label: item.name }));
  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({
    value: item.id,
    label: item.fullName,
  }));
  const purposeOptions = (reference.data?.purposes ?? []).map((item) => ({ value: item.id, label: item.name }));

  const submit = handleSubmit(async (rawValues) => {
    const parsed = caseFormSchema.safeParse(rawValues);
    if (!parsed.success) {
      const message = zodMessage(parsed.error) ?? 'Please review the form.';
      setError('caseNumber', { message });
      return;
    }
    const values: Record<string, unknown> = { ...parsed.data };
    if (parsed.data.caseYear !== undefined) {
      values.caseYear = parsed.data.caseYear;
    }
    if (!includeFirstHearing) {
      delete values.firstHearingDate;
      delete values.firstHearingPurposeId;
    }
    await onSubmit(values);
  });

  return (
    <>
      <Controller
        control={control}
        name="caseNumber"
        render={({ field: { value, onChange }, fieldState }) => (
          <TextField label="Case number *" value={value ?? ''} onChangeText={onChange} error={fieldState.error?.message} />
        )}
      />
      <Controller
        control={control}
        name="caseYear"
        render={({ field: { value, onChange } }) => (
          <TextField label="Case year" value={String(value ?? '')} onChangeText={onChange} keyboardType="numeric" hint="e.g. 2025" />
        )}
      />
      <Controller
        control={control}
        name="cnrNumber"
        render={({ field: { value, onChange } }) => (
          <TextField label="CNR number" value={value ?? ''} onChangeText={onChange} autoCapitalize="none" />
        )}
      />
      <Controller
        control={control}
        name="caseTypeId"
        render={({ field: { value, onChange }, fieldState }) => (
          <SelectField label="Case type *" options={caseTypeOptions} value={value ?? ''} onChange={onChange} allowClear={false} error={fieldState.error?.message} />
        )}
      />
      <Controller
        control={control}
        name="title"
        render={({ field: { value, onChange }, fieldState }) => (
          <TextField label="Title *" value={value ?? ''} onChangeText={onChange} error={fieldState.error?.message} multiline />
        )}
      />
      <Controller
        control={control}
        name="courtId"
        render={({ field: { value, onChange }, fieldState }) => (
          <SelectField label="Court *" options={courtOptions} value={value ?? ''} onChange={onChange} allowClear={false} error={fieldState.error?.message} />
        )}
      />
      <Controller
        control={control}
        name="courtHall"
        render={({ field: { value, onChange } }) => <TextField label="Court hall" value={value ?? ''} onChangeText={onChange} />}
      />
      <Controller
        control={control}
        name="judgeName"
        render={({ field: { value, onChange } }) => <TextField label="Judge name" value={value ?? ''} onChangeText={onChange} />}
      />
      <Controller
        control={control}
        name="clientId"
        render={({ field: { value, onChange } }) => (
          <TextField label="Client ID" value={value ?? ''} onChangeText={onChange} autoCapitalize="none" hint="Optional; copy from the client register." />
        )}
      />
      <Controller
        control={control}
        name="representingParty"
        render={({ field: { value, onChange } }) => <TextField label="Representing party" value={value ?? ''} onChangeText={onChange} />}
      />
      <Controller
        control={control}
        name="oppositeParty"
        render={({ field: { value, onChange } }) => <TextField label="Opposite party" value={value ?? ''} onChangeText={onChange} />}
      />
      <Controller
        control={control}
        name="oppositeAdvocate"
        render={({ field: { value, onChange } }) => <TextField label="Opposite advocate" value={value ?? ''} onChangeText={onChange} />}
      />
      <Controller
        control={control}
        name="filingDate"
        render={({ field: { value, onChange }, fieldState }) => (
          <TextField label="Filing date" value={value ?? ''} onChangeText={onChange} hint="YYYY-MM-DD" error={fieldState.error?.message} />
        )}
      />
      <Controller
        control={control}
        name="registrationDate"
        render={({ field: { value, onChange }, fieldState }) => (
          <TextField label="Registration date" value={value ?? ''} onChangeText={onChange} hint="YYYY-MM-DD" error={fieldState.error?.message} />
        )}
      />
      <Controller
        control={control}
        name="stageId"
        render={({ field: { value, onChange } }) => (
          <SelectField label="Stage" options={stageOptions} value={value ?? ''} onChange={onChange} />
        )}
      />
      <Controller
        control={control}
        name="assignedAdvocateId"
        render={({ field: { value, onChange } }) => (
          <SelectField label="Assigned advocate" options={advocateOptions} value={value ?? ''} onChange={onChange} />
        )}
      />
      <Controller
        control={control}
        name="priority"
        render={({ field: { value, onChange } }) => (
          <SelectField label="Priority" options={CASE_PRIORITY_OPTIONS} value={value ?? ''} onChange={onChange} />
        )}
      />
      <Controller
        control={control}
        name="remarks"
        render={({ field: { value, onChange } }) => (
          <TextField label="Remarks" value={value ?? ''} onChangeText={onChange} multiline />
        )}
      />
      {includeFirstHearing ? (
        <>
          <Controller
            control={control}
            name="firstHearingDate"
            render={({ field: { value, onChange }, fieldState }) => (
              <TextField label="First hearing date" value={value ?? ''} onChangeText={onChange} hint="YYYY-MM-DD, optional" error={fieldState.error?.message} />
            )}
          />
          <Controller
            control={control}
            name="firstHearingPurposeId"
            render={({ field: { value, onChange } }) => (
              <SelectField label="First hearing purpose" options={purposeOptions} value={value ?? ''} onChange={onChange} />
            )}
          />
        </>
      ) : null}
      <ThemedButton
        title={formState.isSubmitting ? 'Saving…' : submitLabel}
        onPress={() => void submit()}
        disabled={formState.isSubmitting}
      />
    </>
  );
}
