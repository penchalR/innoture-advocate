import { useMemo, useState } from 'react';
import { Alert, StyleSheet, View } from 'react-native';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  Card,
  Chip,
  ChipRow,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SectionTitle,
  SelectField,
  TextField,
} from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { formatFriendly, todayISO } from '@/lib/date';
import { useCreateTask, useReference, useTasks, useUpdateTask } from '@/lib/queries';
import { TASK_PRIORITY_OPTIONS, TASK_STATUS_OPTIONS, type CaseTask } from '@/lib/types';

export default function TasksScreen() {
  const [status, setStatus] = useState('');
  const [overdue, setOverdue] = useState(false);
  const [creating, setCreating] = useState(false);
  const [title, setTitle] = useState('');
  const [caseId, setCaseId] = useState('');
  const [assignedToId, setAssignedToId] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [priority, setPriority] = useState('');
  const [completionFor, setCompletionFor] = useState('');
  const [completionRemarks, setCompletionRemarks] = useState('');

  const filters = useMemo(() => ({ status, overdue: overdue ? true : undefined }), [status, overdue]);
  const tasksQuery = useTasks(filters);
  const reference = useReference();
  const createTask = useCreateTask();
  const updateTask = useUpdateTask();

  const advocateOptions = (reference.data?.advocates ?? []).map((item) => ({
    value: item.id,
    label: item.fullName,
  }));

  const raw = tasksQuery.data;
  const tasks: CaseTask[] = Array.isArray(raw) ? raw : (raw?.content ?? []);

  const submitTask = async () => {
    if (!title.trim()) {
      return;
    }
    try {
      await createTask.mutateAsync({
        title: title.trim(),
        caseId: caseId.trim() || undefined,
        assignedToId: assignedToId || undefined,
        dueDate: dueDate.trim() || undefined,
        priority: priority || undefined,
      });
      setTitle('');
      setCaseId('');
      setAssignedToId('');
      setDueDate('');
      setPriority('');
      setCreating(false);
    } catch (error) {
      Alert.alert('Could not create task', errorMessage(error));
    }
  };

  return (
    <Screen refresh={() => void tasksQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Tasks</ThemedText>
        <ThemedText type="muted">Case-linked follow-ups with due dates.</ThemedText>
      </ThemedView>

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

      {tasks.map((task) => (
        <Card key={task.id}>
          <View style={styles.rowHeader}>
            <ThemedText type="cardTitle">{task.title}</ThemedText>
            <Badge label={String(task.status ?? 'OPEN')} tone={task.status === 'DONE' ? 'success' : 'neutral'} />
          </View>
          <ThemedText type="muted">
            Due {formatFriendly(task.dueDate)}
            {task.priority ? ` · ${task.priority}` : ''}
            {task.assignedToName ? ` · ${task.assignedToName}` : ''}
          </ThemedText>
          {task.completionRemarks ? (
            <ThemedText type="muted">Completed: {task.completionRemarks}</ThemedText>
          ) : null}
          {task.status !== 'DONE' ? (
            <View style={styles.actions}>
              <ThemedButton
                title="Mark complete"
                variant="gold"
                small
                onPress={async () => {
                  const remarks =
                    completionFor === task.id ? completionRemarks.trim() : undefined;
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
                    Alert.alert('Could not update task', errorMessage(error));
                  }
                }}
              />
              <ThemedButton
                title="Add remarks"
                variant="ghost"
                small
                onPress={() => setCompletionFor(completionFor === task.id ? '' : task.id)}
              />
            </View>
          ) : null}
          {completionFor === task.id ? (
            <TextField
              label="Completion remarks"
              value={completionRemarks}
              onChangeText={setCompletionRemarks}
              multiline
              hint={`Marking complete on ${todayISO()}`}
            />
          ) : null}
        </Card>
      ))}

      <SectionTitle>New task</SectionTitle>
      <Card>
        <ThemedButton
          title={creating ? 'Hide form' : 'Create task'}
          variant="secondary"
          small
          onPress={() => setCreating(!creating)}
        />
        {creating ? (
          <View style={styles.form}>
            <TextField label="Title *" value={title} onChangeText={setTitle} />
            <TextField label="Case ID" value={caseId} onChangeText={setCaseId} hint="Optional case link" />
            <SelectField label="Assign to" options={advocateOptions} value={assignedToId} onChange={setAssignedToId} />
            <TextField label="Due date" value={dueDate} onChangeText={setDueDate} hint="YYYY-MM-DD" />
            <SelectField label="Priority" options={TASK_PRIORITY_OPTIONS} value={priority} onChange={setPriority} />
            <ThemedButton title="Save task" variant="gold" small onPress={() => void submitTask()} disabled={createTask.isPending} />
          </View>
        ) : null}
      </Card>
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  actions: { flexDirection: 'row', gap: Spacing.m, paddingTop: Spacing.xs },
  form: { gap: Spacing.l },
});
