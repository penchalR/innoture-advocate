import { useState } from 'react';
import { Alert, Pressable, StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  Card,
  ErrorView,
  KeyValue,
  LoadingView,
  Screen,
  SectionTitle,
  TextField,
} from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import {
  useCase,
  useCaseHistory,
  useCreateNote,
  useNotes,
  useUpdateCaseStatus,
} from '@/lib/queries';
import { isAdmin, useSession } from '@/lib/session';
import { CASE_STATUS_OPTIONS, type CaseStatus } from '@/lib/types';

export default function CaseDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';
  const caseQuery = useCase(caseId);
  const historyQuery = useCaseHistory(caseId);
  const notesQuery = useNotes(caseId);
  const createNote = useCreateNote(caseId);
  const updateStatus = useUpdateCaseStatus(caseId);
  const user = useSession((state) => state.user);

  const [noteText, setNoteText] = useState('');
  const [statusRemarks, setStatusRemarks] = useState('');
  const [statusChoice, setStatusChoice] = useState<CaseStatus>('DISPOSED');

  if (caseQuery.isLoading) {
    return <LoadingView label="Loading case…" />;
  }
  if (caseQuery.isError || !caseQuery.data) {
    return <ErrorView message={errorMessage(caseQuery.error)} onRetry={() => void caseQuery.refetch()} />;
  }

  const record = caseQuery.data;
  const history = Array.isArray(historyQuery.data) ? historyQuery.data : [];
  const notes = Array.isArray(notesQuery.data) ? notesQuery.data : [];

  const changeStatus = async (status: CaseStatus) => {
    try {
      await updateStatus.mutateAsync({ status, remarks: statusRemarks.trim() || undefined });
      Alert.alert('Status updated', `Case marked ${status}.`);
      setStatusRemarks('');
    } catch (error) {
      Alert.alert('Status change failed', errorMessage(error));
    }
  };

  return (
    <Screen refresh={() => {
      void caseQuery.refetch();
      void historyQuery.refetch();
      void notesQuery.refetch();
    }}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">{record.caseNumber}</ThemedText>
        <ThemedText type="muted">{record.title ?? ''}</ThemedText>
        <View style={styles.badgeRow}>
          <Badge label={record.status ?? 'ACTIVE'} tone={record.status === 'DISPOSED' ? 'success' : 'navy'} />
          {record.stageName ? <Badge label={record.stageName} tone="gold" /> : null}
          {record.priority ? <Badge label={`Priority ${record.priority}`} tone="neutral" /> : null}
        </View>
      </ThemedView>

      <View style={styles.actions}>
        <ThemedButton title="Edit case" variant="secondary" small onPress={() => router.push(`/case/${caseId}/edit`)} />
        {isAdmin(user) ? <ThemedButton title="New task" variant="ghost" small onPress={() => router.push('/tasks')} /> : null}
      </View>

      <SectionTitle>Overview</SectionTitle>
      <Card>
        <KeyValue label="Internal reference" value={record.internalRef} />
        <KeyValue label="CNR number" value={record.cnrNumber} />
        <KeyValue label="Court" value={record.courtName ?? record.courtId} />
        <KeyValue label="Court hall / judge" value={[record.courtHall, record.judgeName].filter(Boolean).join(' · ') || null} />
        <KeyValue label="Filing date" value={formatFriendly(record.filingDate)} />
        <KeyValue label="Registration date" value={formatFriendly(record.registrationDate)} />
        <KeyValue label="Assigned advocate" value={record.assignedAdvocateName ?? record.assignedAdvocateId} />
        <KeyValue label="Previous hearing" value={formatFriendly(record.previousHearingDate)} />
        <KeyValue label="Next hearing" value={formatFriendly(record.nextHearingDate)} />
        <KeyValue label="Representing" value={record.representingParty} />
        <KeyValue label="Opposite party" value={record.oppositeParty} />
        <KeyValue label="Opposite advocate" value={record.oppositeAdvocate} />
        <KeyValue label="Remarks" value={record.remarks} />
      </Card>

      <SectionTitle>Client</SectionTitle>
      <Card>
        {record.clientId ? (
          <Pressable accessibilityRole="button" onPress={() => router.push(`/client/${record.clientId}`)}>
            <ThemedText style={styles.link}>{record.clientName ?? record.clientId}</ThemedText>
            {record.clientMobile ? <ThemedText type="muted">{record.clientMobile}</ThemedText> : null}
          </Pressable>
        ) : (
          <ThemedText type="muted">No client linked to this case.</ThemedText>
        )}
      </Card>

      <SectionTitle>Hearings</SectionTitle>
      <Card>
        {(record.hearings ?? []).map((hearing) => (
          <View key={hearing.id} style={styles.hearingRow}>
            <ThemedText>{formatFriendly(hearing.hearingDate)}</ThemedText>
            <Badge label={String(hearing.hearingStatus ?? 'SCHEDULED')} tone={hearing.hearingStatus === 'COMPLETED' ? 'success' : 'navy'} />
          </View>
        ))}
        {(record.hearings ?? []).length === 0 ? (
          <ThemedText type="muted">No hearings scheduled yet.</ThemedText>
        ) : null}
      </Card>

      {record.latestProceedings ? (
        <>
          <SectionTitle>Latest proceedings</SectionTitle>
          <Card>
            <KeyValue label="Recorded" value={formatFriendly(record.latestProceedings.recordedAt ?? record.latestProceedings.hearingDate)} />
            <KeyValue label="Outcome" value={String(record.latestProceedings.outcome ?? '—')} />
            <KeyValue label="Proceedings" value={record.latestProceedings.proceedings} />
            <KeyValue label="Next hearing" value={formatFriendly(record.latestProceedings.nextHearingDate)} />
          </Card>
        </>
      ) : null}

      <SectionTitle>Proceedings history</SectionTitle>
      <Card>
        {history.map((entry, index) => (
          <View key={`${entry.hearingId ?? index}-${index}`} style={styles.historyRow}>
            <ThemedText type="cardTitle">{formatFriendly(entry.hearingDate)}</ThemedText>
            <Badge label={String(entry.outcome ?? '—')} tone="neutral" />
            {entry.proceedings ? <ThemedText type="small">{entry.proceedings}</ThemedText> : null}
            {entry.nextHearingDate ? (
              <ThemedText type="muted">Next date set: {formatFriendly(entry.nextHearingDate)}</ThemedText>
            ) : null}
            {entry.stageName ? <ThemedText type="muted">Stage: {entry.stageName}</ThemedText> : null}
          </View>
        ))}
        {history.length === 0 ? <ThemedText type="muted">No recorded proceedings yet.</ThemedText> : null}
      </Card>

      <SectionTitle>Tasks</SectionTitle>
      <Card>
        {(record.tasks ?? []).map((task) => (
          <View key={task.id} style={styles.hearingRow}>
            <ThemedText>{task.title}</ThemedText>
            <Badge label={String(task.status ?? 'OPEN')} tone={task.status === 'DONE' ? 'success' : 'neutral'} />
          </View>
        ))}
        {(record.tasks ?? []).length === 0 ? (
          <ThemedText type="muted">No tasks linked to this case.</ThemedText>
        ) : null}
      </Card>

      <SectionTitle>Documents</SectionTitle>
      <Card>
        {(record.documents ?? []).map((document) => (
          <View key={document.id} style={styles.hearingRow}>
            <ThemedText>{document.fileName ?? document.docType ?? document.id}</ThemedText>
            <ThemedText type="muted">{document.docType ?? ''}</ThemedText>
          </View>
        ))}
        {(record.documents ?? []).length === 0 ? (
          <ThemedText type="muted">No documents uploaded.</ThemedText>
        ) : null}
        <ThemedButton
          title="Upload document"
          variant="gold"
          small
          onPress={() => router.push(`/case/${caseId}/documents`)}
        />
      </Card>

      <SectionTitle>Notes</SectionTitle>
      <Card>
        {notes.map((note, index) => (
          <View key={note.id ?? `note-${index}`} style={styles.historyRow}>
            <ThemedText type="small">{note.note}</ThemedText>
            <ThemedText type="muted">
              {'Staff'}
              {note.createdAt ? ` · ${formatFriendly(note.createdAt)}` : ''}
            </ThemedText>
          </View>
        ))}
        {notes.length === 0 ? <ThemedText type="muted">No notes yet.</ThemedText> : null}
        <TextField label="Add note" value={noteText} onChangeText={setNoteText} multiline />
        <ThemedButton
          title="Save note"
          variant="secondary"
          small
          onPress={async () => {
            const text = noteText.trim();
            if (!text) {
              return;
            }
            try {
              await createNote.mutateAsync(text);
              setNoteText('');
            } catch (error) {
              Alert.alert('Could not save note', errorMessage(error));
            }
          }}
        />
      </Card>

      {isAdmin(user) ? (
        <>
          <SectionTitle>Status actions (admin)</SectionTitle>
          <Card>
            {CASE_STATUS_OPTIONS.map((option) => (
              <View key={option.value} style={styles.statusRow}>
                <ThemedText>{option.label}</ThemedText>
                <ThemedButton
                  title="Apply"
                  variant={option.value === 'DISPOSED' ? 'danger' : 'ghost'}
                  small
                  onPress={() => {
                    setStatusChoice(option.value);
                    void changeStatus(option.value);
                  }}
                />
              </View>
            ))}
            <TextField
              label="Status remarks"
              value={statusRemarks}
              onChangeText={setStatusRemarks}
              multiline
              hint={`Applied to the next status change. Selected: ${statusChoice}`}
            />
          </Card>
        </>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  badgeRow: { flexDirection: 'row', gap: Spacing.s, flexWrap: 'wrap' },
  actions: { flexDirection: 'row', gap: Spacing.m, flexWrap: 'wrap' },
  link: { color: '#0f2a5c', fontWeight: '600', textDecorationLine: 'underline' },
  hearingRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s, paddingVertical: Spacing.xs },
  historyRow: { gap: 2, paddingVertical: Spacing.xs, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: '#dfe4ee' },
  statusRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', paddingVertical: Spacing.xs },
});
