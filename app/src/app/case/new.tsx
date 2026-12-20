import { useState } from 'react';
import { Alert, ScrollView, StyleSheet } from 'react-native';
import { router } from 'expo-router';

import { CaseForm } from '@/components/case-form';
import { ThemedView } from '@/components/themed-view';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCreateCase } from '@/lib/queries';

export default function NewCaseScreen() {
  const createCase = useCreateCase();
  const [busy, setBusy] = useState(false);

  return (
    <ThemedView style={styles.page}>
      <ScrollView contentContainerStyle={styles.content}>
        <CaseForm
          includeFirstHearing
          submitLabel={busy ? 'Saving…' : 'Create case'}
          onSubmit={async (values) => {
            setBusy(true);
            try {
              const created = await createCase.mutateAsync(values);
              Alert.alert('Case created', created?.internalRef ? `Internal reference ${created.internalRef}` : 'Done');
              router.back();
            } catch (error) {
              Alert.alert('Could not create case', errorMessage(error));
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
