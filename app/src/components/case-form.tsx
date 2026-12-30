import { StyleSheet, View, useWindowDimensions } from 'react-native';
import { Controller, useForm } from 'react-hook-form';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { ErrorView, LoadingView, SelectField, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { caseFormSchema, zodMessage, type CaseFormValues } from '@/lib/schemas';
import { useClients, useReference } from '@/lib/queries';
import { errorMessage } from '@/lib/api';
import { CASE_PRIORITY_OPTIONS, type ClientRecord, type Page } from '@/lib/types';

export interface CaseFormProps {
  initial?: Partial<Record<keyof CaseFormValues, string>>;
  includeFirstHearing?: boolean;
  submitLabel: string;
  onSubmit: (values: Record<string, unknown>) => Promise<void> | void;
}

export function CaseForm({ initial, includeFirstHearing = false, submitLabel, onSubmit }: CaseFormProps) {
  const { width } = useWindowDimensions();
  const isWide = width >= 860;
  const reference = useReference();
  const clientsQuery = useClients('');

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

  const rawClients = clientsQuery.data;
  const clientsList: ClientRecord[] = Array.isArray(rawClients)
    ? rawClients
    : ((rawClients as Page<ClientRecord> | undefined)?.content ?? []);
  const clientOptions = clientsList.map((c) => ({
    value: c.id,
    label: c.mobile ? `${c.fullName} (${c.mobile})` : c.fullName,
  }));

  const submit = handleSubmit(async (rawValues) => {
    const parsed = caseFormSchema.safeParse(rawValues);
    if (!parsed.success) {
      const message = zodMessage(parsed.error) ?? 'Please review the highlighted fields.';
      const field = parsed.error.issues[0]?.path[0] as keyof CaseFormValues | undefined;
      setError(field ?? 'caseNumber', { message });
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

  const gridStyle = isWide ? styles.gridRow : styles.gridCol;

  return (
    <View style={styles.container}>
      {reference.isLoading ? <LoadingView label="Loading office reference options…" /> : null}
      {reference.isError ? <ErrorView message={errorMessage(reference.error)} onRetry={() => void reference.refetch()} /> : null}
      <View style={styles.section}>
        <ThemedText style={styles.sectionLabel}>Identification</ThemedText>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="caseNumber"
              render={({ field: { value, onChange }, fieldState }) => (
                <TextField label="Case number *" value={value ?? ''} onChangeText={onChange} error={fieldState.error?.message} placeholder="e.g. OS 142/2026" />
              )}
            />
          </View>
          <View style={styles.cellSmall}>
            <Controller
              control={control}
              name="caseYear"
              render={({ field: { value, onChange }, fieldState }) => (
                <TextField label="Case year" value={String(value ?? '')} onChangeText={onChange} keyboardType="numeric" placeholder="2026" error={fieldState.error?.message} />
              )}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="cnrNumber"
              render={({ field: { value, onChange } }) => (
                <TextField label="CNR number" value={value ?? ''} onChangeText={onChange} autoCapitalize="none" placeholder="e.g. APGU010012342026" />
              )}
            />
          </View>
        </View>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="caseTypeId"
              render={({ field: { value, onChange }, fieldState }) => (
                <SelectField label="Case type *" options={caseTypeOptions} value={value ?? ''} onChange={onChange} allowClear={false} error={fieldState.error?.message} />
              )}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="priority"
              render={({ field: { value, onChange } }) => (
                <SelectField label="Priority" options={CASE_PRIORITY_OPTIONS} value={value ?? ''} onChange={onChange} />
              )}
            />
          </View>
        </View>
        <Controller
          control={control}
          name="title"
          render={({ field: { value, onChange }, fieldState }) => (
            <TextField label="Case title *" value={value ?? ''} onChangeText={onChange} error={fieldState.error?.message} placeholder="e.g. Lakshmi Devi vs. Venkat Rao" />
          )}
        />
      </View>

      <View style={styles.section}>
        <ThemedText style={styles.sectionLabel}>Court & listing</ThemedText>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="courtId"
              render={({ field: { value, onChange }, fieldState }) => (
                <SelectField label="Court *" options={courtOptions} value={value ?? ''} onChange={onChange} allowClear={false} error={fieldState.error?.message} />
              )}
            />
          </View>
          <View style={styles.cellSmall}>
            <Controller
              control={control}
              name="courtHall"
              render={({ field: { value, onChange } }) => <TextField label="Court hall" value={value ?? ''} onChangeText={onChange} placeholder="e.g. Hall 3" />}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="judgeName"
              render={({ field: { value, onChange } }) => <TextField label="Presiding judge" value={value ?? ''} onChangeText={onChange} />}
            />
          </View>
        </View>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="stageId"
              render={({ field: { value, onChange } }) => (
                <SelectField label="Current stage" options={stageOptions} value={value ?? ''} onChange={onChange} />
              )}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="assignedAdvocateId"
              render={({ field: { value, onChange } }) => (
                <SelectField label="Assigned advocate" options={advocateOptions} value={value ?? ''} onChange={onChange} />
              )}
            />
          </View>
        </View>
      </View>

      <View style={styles.section}>
        <ThemedText style={styles.sectionLabel}>Parties & client</ThemedText>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="clientId"
              render={({ field: { value, onChange } }) => (
                <SelectField
                  label="Linked client"
                  options={clientOptions}
                  value={value ?? ''}
                  onChange={onChange}
                  placeholder="Select from client register…"
                />
              )}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="representingParty"
              render={({ field: { value, onChange } }) => <TextField label="Representing party" value={value ?? ''} onChangeText={onChange} placeholder="Plaintiff / Petitioner" />}
            />
          </View>
        </View>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="oppositeParty"
              render={({ field: { value, onChange } }) => <TextField label="Opposite party" value={value ?? ''} onChangeText={onChange} />}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="oppositeAdvocate"
              render={({ field: { value, onChange } }) => <TextField label="Opposite advocate" value={value ?? ''} onChangeText={onChange} />}
            />
          </View>
        </View>
      </View>

      <View style={styles.section}>
        <ThemedText style={styles.sectionLabel}>Dates & notes</ThemedText>
        <View style={gridStyle}>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="filingDate"
              render={({ field: { value, onChange }, fieldState }) => (
                <TextField label="Filing date" value={value ?? ''} onChangeText={onChange} placeholder="YYYY-MM-DD" error={fieldState.error?.message} />
              )}
            />
          </View>
          <View style={styles.cell}>
            <Controller
              control={control}
              name="registrationDate"
              render={({ field: { value, onChange }, fieldState }) => (
                <TextField label="Registration date" value={value ?? ''} onChangeText={onChange} placeholder="YYYY-MM-DD" error={fieldState.error?.message} />
              )}
            />
          </View>
        </View>

        {includeFirstHearing ? (
          <View style={gridStyle}>
            <View style={styles.cell}>
              <Controller
                control={control}
                name="firstHearingDate"
                render={({ field: { value, onChange }, fieldState }) => (
                  <TextField label="First hearing date" value={value ?? ''} onChangeText={onChange} placeholder="YYYY-MM-DD" hint="Optional initial listing" error={fieldState.error?.message} />
                )}
              />
            </View>
            <View style={styles.cell}>
              <Controller
                control={control}
                name="firstHearingPurposeId"
                render={({ field: { value, onChange } }) => (
                  <SelectField label="First hearing purpose" options={purposeOptions} value={value ?? ''} onChange={onChange} />
                )}
              />
            </View>
          </View>
        ) : null}

        <Controller
          control={control}
          name="remarks"
          render={({ field: { value, onChange } }) => (
            <TextField label="Remarks" value={value ?? ''} onChangeText={onChange} multiline placeholder="Internal notes or filing background" />
          )}
        />
      </View>

      <View style={styles.footerBar}>
        <ThemedButton
          title={formState.isSubmitting ? 'Saving…' : submitLabel}
          variant="primary"
          onPress={() => void submit()}
          disabled={formState.isSubmitting || !reference.data}
        />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { gap: Spacing.l },
  section: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    padding: Spacing.xl,
    gap: Spacing.m,
  },
  sectionLabel: {
    fontFamily: Fonts.mono,
    fontSize: 10.5,
    fontWeight: '600',
    letterSpacing: 1.0,
    textTransform: 'uppercase',
    color: Workspace.brass,
    paddingBottom: 6,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  gridRow: { flexDirection: 'row', gap: Spacing.m, alignItems: 'flex-start' },
  gridCol: { gap: Spacing.m },
  cell: { flex: 1, minWidth: 0 },
  cellSmall: { flex: 0.55, minWidth: 0 },
  footerBar: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    paddingTop: Spacing.xs,
  },
});
