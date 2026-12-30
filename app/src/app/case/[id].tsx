import { useState } from 'react';
import { Pressable, StyleSheet, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  ErrorView,
  KeyValue,
  LoadingView,
  Screen,
  SelectField,
  TextField,
} from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { DATE_INPUT_HINT, formatFriendly, normalizeDateInput } from '@/lib/date';
import {
  useCase,
  useCaseHistory,
  useCreateNote,
  useNotes,
  useReference,
  useScheduleHearing,
  useUpdateCaseStatus,
} from '@/lib/queries';
import { isAdmin, useSession } from '@/lib/session';
import { CASE_STATUS_OPTIONS, type CaseStatus } from '@/lib/types';

export default function CaseDetailScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 980;
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';

  const caseQuery = useCase(caseId);
  const historyQuery = useCaseHistory(caseId);
  const notesQuery = useNotes(caseId);
  const reference = useReference();
  const createNote = useCreateNote(caseId);
  const updateStatus = useUpdateCaseStatus(caseId);
  const scheduleHearing = useScheduleHearing(caseId);
  const user = useSession((state) => state.user);
  const canSchedule = user?.role === 'ADMIN' || user?.role === 'ADVOCATE';

  const [noteText, setNoteText] = useState('');
  const [statusChoice, setStatusChoice] = useState<string>('ACTIVE');
  const [statusRemarks, setStatusRemarks] = useState('');
  const [statusMsg, setStatusMsg] = useState('');
  const [statusError, setStatusError] = useState('');

  const [scheduling, setScheduling] = useState(false);
  const [hearingDate, setHearingDate] = useState('');
  const [hearingPurposeId, setHearingPurposeId] = useState('');
  const [hearingTime, setHearingTime] = useState('');
  const [courtHall, setCourtHall] = useState('');
  const [causeListNo, setCauseListNo] = useState('');
  const [scheduleError, setScheduleError] = useState('');

  if (caseQuery.isLoading) return <LoadingView label="Loading case record…" />;
  if (caseQuery.isError || !caseQuery.data) {
    return <ErrorView message={errorMessage(caseQuery.error)} onRetry={() => void caseQuery.refetch()} />;
  }

  const record = caseQuery.data;
  const history = Array.isArray(historyQuery.data) ? historyQuery.data : [];
  const notes = Array.isArray(notesQuery.data) ? notesQuery.data : [];
  const purposeOptions = (reference.data?.purposes ?? []).map((item) => ({ value: item.id, label: item.name }));

  const applyStatus = async () => {
    setStatusError('');
    setStatusMsg('');
    try {
      await updateStatus.mutateAsync({
        status: statusChoice as CaseStatus,
        remarks: statusRemarks.trim() || undefined,
      });
      setStatusMsg(`Case status updated to ${statusChoice}.`);
      setStatusRemarks('');
    } catch (error) {
      setStatusError(errorMessage(error));
    }
  };

  const submitHearing = async () => {
    if (scheduleHearing.isPending) return;
    const date = normalizeDateInput(hearingDate);
    if (date === null) {
      setScheduleError(`Hearing date: ${DATE_INPUT_HINT}`);
      return;
    }
    setScheduleError('');
    try {
      await scheduleHearing.mutateAsync({
        hearingDate: date,
        hearingPurposeId: hearingPurposeId || undefined,
        hearingTime: hearingTime.trim() || undefined,
        courtHall: courtHall.trim() || undefined,
        causeListNo: causeListNo.trim() || undefined,
      });
      setHearingDate('');
      setHearingPurposeId('');
      setHearingTime('');
      setCourtHall('');
      setCauseListNo('');
      setScheduling(false);
    } catch (error) {
      setScheduleError(errorMessage(error));
    }
  };

  return (
    <Screen
      wide
      refresh={() => {
        void caseQuery.refetch();
        void historyQuery.refetch();
        void notesQuery.refetch();
      }}
    >
      {/* Dossier header */}
      <View style={styles.dossierHeader}>
        <View style={styles.headerTop}>
          <ThemedButton
            title="← Cases"
            variant="ghost"
            small
            onPress={() => (router.canGoBack() ? router.back() : router.replace('/(tabs)/cases'))}
          />
          <View style={styles.headerActions}>
            <ThemedButton title="Edit case" variant="secondary" small onPress={() => router.push(`/case/${caseId}/edit`)} />
            <ThemedButton title="Documents" variant="secondary" small onPress={() => router.push(`/case/${caseId}/documents`)} />
            <ThemedButton title="Drafting & Summary" variant="gold" small onPress={() => router.push(`/case/${caseId}/ai`)} />
          </View>
        </View>

        <View style={styles.titleBlock}>
          <View style={styles.metaLine}>
            <ThemedText style={styles.monoRef}>{record.internalRef ?? 'CASE'}</ThemedText>
            {record.cnrNumber ? <ThemedText style={styles.monoMuted}>CNR {record.cnrNumber}</ThemedText> : null}
          </View>
          <ThemedText type="title">{record.caseNumber}</ThemedText>
          {record.title ? <ThemedText style={styles.caseTitle}>{record.title}</ThemedText> : null}
          <View style={styles.badgeRow}>
            <Badge label={record.status ?? 'ACTIVE'} tone={record.status === 'DISPOSED' ? 'success' : 'gold'} />
            {record.stageName ? <Badge label={record.stageName} tone="navy" /> : null}
            {record.priority ? <Badge label={`Priority: ${record.priority}`} tone="neutral" /> : null}
          </View>
        </View>
      </View>

      {/* 2-Column Legal Dossier */}
      <View style={[styles.columns, isDesktop ? styles.columnsDesktop : null]}>
        {/* Main Column */}
        <View style={[styles.colMain, isDesktop ? { flex: 1.45 } : null]}>
          {/* Overview grid */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Matter overview</ThemedText>
            </View>
            <View style={styles.kvGrid}>
              <View style={styles.kvCell}><KeyValue label="Court" value={record.courtName} /></View>
              <View style={styles.kvCell}>
                <KeyValue
                  label="Hall / Judge"
                  value={[record.courtHall, record.judgeName].filter(Boolean).join(' · ') || null}
                />
              </View>
              <View style={styles.kvCell}><KeyValue label="Case type" value={record.caseTypeName} /></View>
              <View style={styles.kvCell}><KeyValue label="Assigned advocate" value={record.assignedAdvocateName ?? record.assignedAdvocate} /></View>
              <View style={styles.kvCell}><KeyValue label="Filing date" value={formatFriendly(record.filingDate)} /></View>
              <View style={styles.kvCell}><KeyValue label="Registration date" value={formatFriendly(record.registrationDate)} /></View>
              <View style={styles.kvCell}><KeyValue label="Previous hearing" value={formatFriendly(record.previousHearingDate)} /></View>
              <View style={styles.kvCell}><KeyValue label="Next hearing" value={formatFriendly(record.nextHearingDate)} /></View>
              <View style={styles.kvCell}><KeyValue label="Representing party" value={record.representingParty} /></View>
              <View style={styles.kvCell}><KeyValue label="Opposite party" value={record.oppositeParty} /></View>
              <View style={styles.kvCell}><KeyValue label="Opposite advocate" value={record.oppositeAdvocate} /></View>
              {record.remarks ? <View style={styles.kvFull}><KeyValue label="Remarks" value={record.remarks} /></View> : null}
            </View>
          </View>

          {/* Hearings & Inline Schedule */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Hearings ({(record.hearings ?? []).length})</ThemedText>
              {canSchedule ? (
                <ThemedButton
                  title={scheduling ? 'Close' : '+ Schedule hearing'}
                  variant="secondary"
                  small
                  onPress={() => setScheduling((v) => !v)}
                />
              ) : null}
            </View>

            {scheduling ? (
              <View style={styles.inlineForm}>
                <View style={isDesktop ? styles.formRow : styles.formCol}>
                  <View style={styles.flexOne}>
                    <TextField label="Hearing date *" value={hearingDate} onChangeText={setHearingDate} placeholder="DD/MM/YYYY or YYYY-MM-DD" />
                  </View>
                  <View style={styles.flexOne}>
                    <SelectField label="Purpose" options={purposeOptions} value={hearingPurposeId} onChange={setHearingPurposeId} />
                  </View>
                </View>
                <View style={isDesktop ? styles.formRow : styles.formCol}>
                  <View style={styles.flexOne}>
                    <TextField label="Time" value={hearingTime} onChangeText={setHearingTime} placeholder="e.g. 10:30 AM" />
                  </View>
                  <View style={styles.flexOne}>
                    <TextField label="Court hall" value={courtHall} onChangeText={setCourtHall} placeholder={record.courtHall ?? 'Hall'} />
                  </View>
                  <View style={styles.flexOne}>
                    <TextField label="Cause list #" value={causeListNo} onChangeText={setCauseListNo} placeholder="e.g. 14" />
                  </View>
                </View>
                {scheduleError ? <ThemedText style={styles.errorText}>{scheduleError}</ThemedText> : null}
                <View style={styles.formEnd}>
                  <ThemedButton
                    title={scheduleHearing.isPending ? 'Scheduling…' : 'Save hearing'}
                    variant="primary"
                    small
                    disabled={scheduleHearing.isPending}
                    onPress={() => void submitHearing()}
                  />
                </View>
              </View>
            ) : null}

            {(record.hearings ?? []).length === 0 ? (
              <View style={styles.pad}><ThemedText type="muted">No hearings scheduled yet.</ThemedText></View>
            ) : (
              (record.hearings ?? []).map((hearing) => (
                <Pressable
                  key={hearing.id}
                  accessibilityRole="button"
                  onPress={() =>
                    router.push({
                      pathname: '/hearing/[id]',
                      params: {
                        id: hearing.id,
                        caseId,
                        caseNumber: record.caseNumber,
                        caseTitle: record.title ?? '',
                        hearingDate: hearing.hearingDate,
                        hearingStatus: String(hearing.hearingStatus ?? 'SCHEDULED'),
                      },
                    })
                  }
                  style={({ pressed }) => [styles.listRow, pressed ? styles.rowHover : null]}
                >
                  <View style={styles.rowMain}>
                    <ThemedText style={styles.dateMono}>{formatFriendly(hearing.hearingDate)}</ThemedText>
                    <ThemedText type="muted">
                      {[hearing.purposeName, hearing.hearingTime, hearing.courtHall ? `Hall ${hearing.courtHall}` : null, hearing.causeListNo ? `List #${hearing.causeListNo}` : null]
                        .filter(Boolean)
                        .join(' · ') || 'Scheduled listing'}
                    </ThemedText>
                  </View>
                  <View style={styles.rowRight}>
                    <Badge
                      label={String(hearing.hearingStatus ?? 'SCHEDULED')}
                      tone={hearing.hearingStatus === 'COMPLETED' ? 'success' : 'navy'}
                    />
                    <ThemedText style={styles.rowArrow}>→</ThemedText>
                  </View>
                </Pressable>
              ))
            )}
          </View>

          {/* Proceedings history */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Proceedings history ({history.length})</ThemedText>
            </View>
            {history.length === 0 ? (
              <View style={styles.pad}><ThemedText type="muted">No recorded proceedings yet.</ThemedText></View>
            ) : (
              history.map((entry, index) => (
                <View key={`${entry.hearingId ?? index}-${index}`} style={styles.historyItem}>
                  <View style={styles.historyHead}>
                    <ThemedText style={styles.dateMono}>{formatFriendly(entry.hearingDate)}</ThemedText>
                    <Badge label={String(entry.outcome ?? 'RECORDED')} tone="neutral" />
                  </View>
                  {entry.proceedings ? <ThemedText type="small">{entry.proceedings}</ThemedText> : null}
                  <ThemedText type="muted">
                    {[
                      entry.nextHearingDate ? `Next date: ${formatFriendly(entry.nextHearingDate)}` : null,
                      entry.stageName ? `Stage: ${entry.stageName}` : null,
                    ]
                      .filter(Boolean)
                      .join(' · ')}
                  </ThemedText>
                </View>
              ))
            )}
          </View>
        </View>

        {/* Side Column */}
        <View style={[styles.colSide, isDesktop ? { flex: 1 } : null]}>
          {/* Client */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Client</ThemedText>
            </View>
            <View style={styles.pad}>
              {record.clientId ? (
                <Pressable accessibilityRole="button" onPress={() => router.push(`/client/${record.clientId}`)} style={styles.clientBlock}>
                  <ThemedText style={styles.clientLink}>{record.clientName ?? 'Open client record'}</ThemedText>
                  {record.clientMobile ? <ThemedText type="muted">{record.clientMobile}</ThemedText> : null}
                </Pressable>
              ) : (
                <ThemedText type="muted">No client linked. Edit the case to attach a client.</ThemedText>
              )}
            </View>
          </View>

          {/* Documents */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Documents ({(record.documents ?? []).length})</ThemedText>
              <Pressable accessibilityRole="button" onPress={() => router.push(`/case/${caseId}/documents`)}>
                <ThemedText style={styles.sheetLink}>Manage →</ThemedText>
              </Pressable>
            </View>
            {(record.documents ?? []).length === 0 ? (
              <View style={styles.pad}><ThemedText type="muted">No documents uploaded.</ThemedText></View>
            ) : (
              (record.documents ?? []).map((doc) => (
                <Pressable
                  key={doc.id}
                  accessibilityRole="button"
                  onPress={() => router.push(`/case/${caseId}/documents`)}
                  style={({ pressed }) => [styles.listRow, pressed ? styles.rowHover : null]}
                >
                  <View style={styles.rowMain}>
                    <ThemedText numberOfLines={1} style={styles.itemTitle}>{doc.fileName ?? doc.id}</ThemedText>
                    <ThemedText type="muted">
                      {doc.docType ?? 'OTHER'} · v{doc.versionNumber ?? 1}
                    </ThemedText>
                  </View>
                  <View style={styles.docBadges}>
                    {doc.extractionStatus === 'EXTRACTED' ? <Badge label="Extracted" tone="success" /> : null}
                    {doc.scanStatus === 'INFECTED' ? <Badge label="Blocked" tone="danger" /> : null}
                  </View>
                </Pressable>
              ))
            )}
          </View>

          {/* Linked tasks */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Tasks ({(record.tasks ?? []).length})</ThemedText>
              <Pressable accessibilityRole="button" onPress={() => router.push('/tasks')}>
                <ThemedText style={styles.sheetLink}>Open tasks →</ThemedText>
              </Pressable>
            </View>
            {(record.tasks ?? []).length === 0 ? (
              <View style={styles.pad}><ThemedText type="muted">No tasks linked to this case.</ThemedText></View>
            ) : (
              (record.tasks ?? []).map((task) => (
                <View key={task.id} style={styles.listRow}>
                  <View style={styles.rowMain}>
                    <ThemedText style={styles.itemTitle}>{task.title}</ThemedText>
                    {task.dueDate ? <ThemedText type="muted">Due {formatFriendly(task.dueDate)}</ThemedText> : null}
                  </View>
                  <Badge label={String(task.status ?? 'OPEN')} tone={task.status === 'DONE' ? 'success' : 'neutral'} />
                </View>
              ))
            )}
          </View>

          {/* Case notes */}
          <View style={styles.sheet}>
            <View style={styles.sheetHead}>
              <ThemedText type="section">Internal notes ({notes.length})</ThemedText>
            </View>
            {notes.map((note, index) => (
              <View key={note.id ?? `note-${index}`} style={styles.historyItem}>
                <ThemedText type="small">{note.note}</ThemedText>
                {note.createdAt ? <ThemedText type="muted">{formatFriendly(note.createdAt)}</ThemedText> : null}
              </View>
            ))}
            <View style={styles.pad}>
              <TextField label="Add note" value={noteText} onChangeText={setNoteText} multiline placeholder="Chambers note or instruction…" />
              <View style={styles.formEnd}>
                <ThemedButton
                  title={createNote.isPending ? 'Saving…' : 'Save note'}
                  variant="secondary"
                  small
                  disabled={!noteText.trim() || createNote.isPending}
                  onPress={async () => {
                    const text = noteText.trim();
                    if (!text) return;
                    await createNote.mutateAsync(text);
                    setNoteText('');
                  }}
                />
              </View>
            </View>
          </View>

          {/* Admin status change */}
          {isAdmin(user) ? (
            <View style={styles.sheet}>
              <View style={styles.sheetHead}>
                <ThemedText type="section">Case status</ThemedText>
              </View>
              <View style={[styles.pad, { gap: Spacing.m }]}>
                <SelectField
                  label="New status"
                  options={CASE_STATUS_OPTIONS}
                  value={statusChoice}
                  onChange={setStatusChoice}
                  allowClear={false}
                />
                <TextField label="Remarks (optional)" value={statusRemarks} onChangeText={setStatusRemarks} multiline />
                {statusError ? <ThemedText style={styles.errorText}>{statusError}</ThemedText> : null}
                {statusMsg ? <ThemedText style={styles.successText}>{statusMsg}</ThemedText> : null}
                <View style={styles.formEnd}>
                  <ThemedButton
                    title={updateStatus.isPending ? 'Updating…' : 'Update status'}
                    variant="primary"
                    small
                    disabled={updateStatus.isPending}
                    onPress={() => void applyStatus()}
                  />
                </View>
              </View>
            </View>
          ) : null}
        </View>
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  dossierHeader: {
    gap: Spacing.m,
    paddingBottom: Spacing.l,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  headerTop: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.s,
  },
  headerActions: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s },
  titleBlock: { gap: 4 },
  metaLine: { flexDirection: 'row', gap: Spacing.m, alignItems: 'center', flexWrap: 'wrap' },
  monoRef: { fontFamily: Fonts.mono, fontSize: 11.5, fontWeight: '600', color: Workspace.brass, letterSpacing: 0.6 },
  monoMuted: { fontFamily: Fonts.mono, fontSize: 11.5, color: Workspace.inkMuted },
  caseTitle: { fontSize: 16, color: Workspace.inkBody, lineHeight: 22 },
  badgeRow: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.s, paddingTop: 4 },
  columns: { gap: Spacing.l },
  columnsDesktop: { flexDirection: 'row', alignItems: 'flex-start' },
  colMain: { gap: Spacing.l },
  colSide: { gap: Spacing.l },
  sheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  sheetHead: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 12,
    backgroundColor: Workspace.surfaceSubtle,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: Spacing.s,
  },
  sheetLink: { fontFamily: Fonts.mono, fontSize: 11.5, color: Workspace.brass, fontWeight: '500' },
  kvGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    padding: Spacing.l,
    rowGap: Spacing.m,
    columnGap: Spacing.l,
  },
  kvCell: { width: '46%', minWidth: 160 },
  kvFull: { width: '100%' },
  pad: { padding: Spacing.l, gap: Spacing.s },
  inlineForm: {
    padding: Spacing.l,
    gap: Spacing.m,
    backgroundColor: Workspace.surfaceSubtle,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  formRow: { flexDirection: 'row', gap: Spacing.m },
  formCol: { gap: Spacing.m },
  flexOne: { flex: 1 },
  formEnd: { flexDirection: 'row', justifyContent: 'flex-end', paddingTop: 4 },
  listRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 12,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowHover: { backgroundColor: Workspace.surfaceHover },
  rowMain: { flex: 1, gap: 2, minWidth: 0 },
  rowRight: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  rowArrow: { fontFamily: Fonts.mono, color: Workspace.brass, fontSize: 12 },
  dateMono: { fontFamily: Fonts.mono, fontSize: 13, fontWeight: '600', color: Workspace.ink },
  itemTitle: { fontSize: 13.5, fontWeight: '500', color: Workspace.ink },
  docBadges: { flexDirection: 'row', gap: 4, flexWrap: 'wrap' },
  historyItem: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 12,
    gap: 4,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  historyHead: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  clientBlock: { gap: 2 },
  clientLink: { fontSize: 15, fontWeight: '600', color: Workspace.brass, textDecorationLine: 'underline' },
  errorText: { color: Workspace.danger, fontSize: 13 },
  successText: { color: Workspace.success, fontSize: 13 },
});
