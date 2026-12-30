import { useMemo, useState } from 'react';
import { StyleSheet, View } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  Chip,
  ChipRow,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SelectField,
  TextField,
} from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { DATE_INPUT_HINT, formatFriendly, normalizeDateInput, todayISO } from '@/lib/date';
import { useCases, useCreateTask, useDeleteTask, useReference, useTasks, useUpdateTask } from '@/lib/queries';
import { useSession } from '@/lib/session';
import { TASK_PRIORITY_OPTIONS, TASK_STATUS_OPTIONS, type CaseTask } from '@/lib/types';

export default function TasksScreen() {
  const user = useSession((state) => state.user);
  const canDelete = user?.role === 'ADMIN' || user?.role === 'ADVOCATE';

  const [status, setStatus] = useState('');
  const [overdue, setOverdue] = useState(false);
  const [creating, setCreating] = useState(false);
  const [title, setTitle] = useState('');
  const [caseId, setCaseId] = useState('');
  const [assignedToId, setAssignedToId] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [dueDateError, setDueDateError] = useState('');
  const [priority, setPriority] = useState('NORMAL');
  const [completionFor, setCompletionFor] = useState('');
  const [completionRemarks, setCompletionRemarks] = useState('');
  const [actionError, setActionError] = useState('');

  const filters = useMemo(() => ({ status, overdue: overdue ? true : undefined }), [status, overdue]);
  const tasksQuery = useTasks(filters);
  const casesQuery = useCases({ size: 100, page: 0 });
  const reference = useReference();
  const createTask = useCreateTask();
  const updateTask = useUpdateTask();
  const deleteTask = useDeleteTask();

  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({
    value: item.id,
    label: item.fullName,
  }));
  const caseOptions = (casesQuery.data?.content ?? []).map((c) => ({
    value: c.id,
    label: `${c.caseNumber} — ${c.title ?? ''}`.trim(),
  }));
  const caseLabelById = new Map((casesQuery.data?.content ?? []).map((c) => [c.id, c.caseNumber]));

  const raw = tasksQuery.data;
  const tasks: CaseTask[] = Array.isArray(raw) ? raw : (raw?.content ?? []);

  const submitTask = async () => {
    if (createTask.isPending) return;
    setDueDateError('');
    if (!title.trim()) {
      setActionError('Task title is required.');
      return;
    }
    setActionError('');
    const date = dueDate.trim() ? normalizeDateInput(dueDate) : undefined;
    if (date === null) {
      setDueDateError(DATE_INPUT_HINT);
      return;
    }
    try {
      await createTask.mutateAsync({
        title: title.trim(),
        caseId: caseId || undefined,
        assignedToId: assignedToId || undefined,
        dueDate: date,
        priority: priority || undefined,
      });
      setTitle('');
      setCaseId('');
      setAssignedToId('');
      setDueDate('');
      setPriority('NORMAL');
      setCreating(false);
    } catch (error) {
      setActionError(errorMessage(error));
    }
  };

  return (
    <Screen wide refresh={() => void tasksQuery.refetch()}>
      <View style={styles.headerRow}>
        <View style={styles.headerMeta}>
          <ThemedText type="title">Tasks</ThemedText>
          <ThemedText type="muted">Case-linked follow-ups, filing tasks, and due dates.</ThemedText>
        </View>
        <ThemedButton
          title={creating ? 'Close form' : '+ New task'}
          variant="primary"
          small
          onPress={() => {
            setCreating((v) => !v);
            setActionError('');
          }}
        />
      </View>

      {creating ? (
        <View style={styles.formSheet}>
          <ThemedText type="section">New task</ThemedText>
          <TextField label="Title *" value={title} onChangeText={setTitle} placeholder="e.g. File counter affidavit" />
          <View style={styles.formGrid}>
            <View style={styles.flexOne}>
              <SelectField label="Link to case (optional)" options={caseOptions} value={caseId} onChange={setCaseId} />
            </View>
            <View style={styles.flexOne}>
              <SelectField label="Assign to" options={advocateOptions} value={assignedToId} onChange={setAssignedToId} />
            </View>
          </View>
          <View style={styles.formGrid}>
            <View style={styles.flexOne}>
              <TextField label="Due date" value={dueDate} onChangeText={(value) => { setDueDate(value); setDueDateError(''); }} placeholder="DD/MM/YYYY or YYYY-MM-DD" error={dueDateError} />
            </View>
            <View style={styles.flexOne}>
              <SelectField label="Priority" options={TASK_PRIORITY_OPTIONS} value={priority} onChange={setPriority} allowClear={false} />
            </View>
          </View>
          <View style={styles.endRow}>
            <ThemedButton title={createTask.isPending ? 'Saving…' : 'Save task'} variant="primary" small onPress={() => void submitTask()} disabled={createTask.isPending} />
          </View>
        </View>
      ) : null}

      {actionError ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{actionError}</ThemedText>
        </View>
      ) : null}

      <ChipRow>
        <Chip label="All" active={!status && !overdue} onPress={() => { setStatus(''); setOverdue(false); }} />
        {TASK_STATUS_OPTIONS.map((option) => (
          <Chip
            key={option.value}
            label={option.label}
            active={status === option.value}
            onPress={() => setStatus(status === option.value ? '' : option.value)}
          />
        ))}
        <Chip label="Overdue only" active={overdue} onPress={() => setOverdue(!overdue)} />
      </ChipRow>

      {tasksQuery.isLoading ? <LoadingView label="Loading tasks…" /> : null}
      {tasksQuery.isError ? (
        <ErrorView message={errorMessage(tasksQuery.error)} onRetry={() => void tasksQuery.refetch()} />
      ) : null}
      {!tasksQuery.isLoading && !tasksQuery.isError && tasks.length === 0 ? (
        <EmptyView message="No tasks match the current filters." />
      ) : null}

      {tasks.length > 0 ? (
        <View style={styles.ledger}>
          {tasks.map((task) => {
            const linkedCaseNo = task.caseId ? caseLabelById.get(task.caseId) : null;
            return (
              <View key={task.id} style={styles.row}>
                <View style={styles.rowMain}>
                  <View style={styles.rowTop}>
                    <ThemedText style={[styles.taskTitle, task.status === 'DONE' ? styles.taskDone : null]}>
                      {task.title}
                    </ThemedText>
                    <Badge label={String(task.status ?? 'OPEN')} tone={task.status === 'DONE' ? 'success' : 'navy'} />
                    {task.priority && task.priority !== 'NORMAL' ? (
                      <Badge label={String(task.priority)} tone={task.priority === 'URGENT' ? 'danger' : 'gold'} />
                    ) : null}
                  </View>
                  <ThemedText type="muted">
                    {[
                      task.dueDate ? `Due ${formatFriendly(task.dueDate)}` : 'No due date',
                      linkedCaseNo ? `Case ${linkedCaseNo}` : null,
                      task.assignedToName ? task.assignedToName : null,
                    ]
                      .filter(Boolean)
                      .join(' · ')}
                  </ThemedText>
                  {task.completionRemarks ? (
                    <ThemedText type="small">Remarks: {task.completionRemarks}</ThemedText>
                  ) : null}
                  {completionFor === task.id ? (
                    <View style={styles.remarksWrap}>
                      <TextField
                        label="Completion remarks"
                        value={completionRemarks}
                        onChangeText={setCompletionRemarks}
                        multiline
                        hint={`Completing on ${todayISO()}`}
                      />
                    </View>
                  ) : null}
                </View>

                <View style={styles.actions}>
                  {task.status !== 'DONE' ? (
                    <>
                      <ThemedButton
                        title="Complete"
                        variant="gold"
                        small
                        onPress={async () => {
                          setActionError('');
                          const remarks = completionFor === task.id ? completionRemarks.trim() : undefined;
                          try {
                            await updateTask.mutateAsync({
                              id: task.id,
                              body: { status: 'DONE', completionRemarks: remarks },
                            });
                            if (completionFor === task.id) {
                              setCompletionFor('');
                              setCompletionRemarks('');
                            }
                          } catch (error) {
                            setActionError(errorMessage(error));
                          }
                        }}
                      />
                      <ThemedButton
                        title="Remarks"
                        variant="ghost"
                        small
                        onPress={() => setCompletionFor(completionFor === task.id ? '' : task.id)}
                      />
                    </>
                  ) : null}
                  {canDelete ? (
                    <ThemedButton
                      title="Delete"
                      variant="danger"
                      small
                      onPress={async () => {
                        setActionError('');
                        try {
                          await deleteTask.mutateAsync(task.id);
                        } catch (error) {
                          setActionError(errorMessage(error));
                        }
                      }}
                    />
                  ) : null}
                </View>
              </View>
            );
          })}
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  headerRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    gap: Spacing.m,
  },
  headerMeta: { gap: 2 },
  formSheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    padding: Spacing.xl,
    gap: Spacing.m,
  },
  formGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  flexOne: { flex: 1, minWidth: 200 },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end' },
  ledger: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  row: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    gap: Spacing.m,
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  rowMain: { flex: 1, minWidth: 240, gap: 4 },
  rowTop: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  taskTitle: { fontSize: 14.5, fontWeight: '600', color: Workspace.ink },
  taskDone: { textDecorationLine: 'line-through', color: Workspace.inkMuted },
  remarksWrap: { paddingTop: Spacing.s, maxWidth: 420 },
  actions: { flexDirection: 'row', gap: Spacing.s, flexWrap: 'wrap' },
  errorBox: {
    backgroundColor: Workspace.dangerBg,
    borderWidth: 1,
    borderColor: Workspace.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Workspace.danger, fontSize: 13, fontFamily: Fonts.body },
});
