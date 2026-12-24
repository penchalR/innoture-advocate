import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { CaseForm } from '@/components/case-form';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Screen } from '@/components/ui';
import { Radius, Spacing, Workspace } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useCreateCase } from '@/lib/queries';

export default function NewCaseScreen() {
  const createCase = useCreateCase();
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState('');

  return (
    <Screen>
      <View style={styles.topRow}>
        <ThemedButton
          title="← Back to cases"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/(tabs)/cases'))}
        />
      </View>
      <View style={styles.header}>
        <ThemedText type="title">New case</ThemedText>
        <ThemedText type="muted">Register a matter, link a client, and optionally schedule its first hearing date.</ThemedText>
      </View>

      {formError ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{formError}</ThemedText>
        </View>
      ) : null}

      <CaseForm
        includeFirstHearing
        submitLabel={busy ? 'Creating case…' : 'Create case'}
        onSubmit={async (values) => {
          setBusy(true);
          setFormError('');
          try {
            const created = await createCase.mutateAsync(values);
            if (created?.id) {
              router.replace(`/case/${created.id}`);
            } else {
              router.back();
            }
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
