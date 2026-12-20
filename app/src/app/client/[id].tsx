import { Pressable, StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Badge, Card, EmptyView, ErrorView, KeyValue, LoadingView, Screen, SectionTitle } from '@/components/ui';
import { Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useClient } from '@/lib/queries';

export default function ClientDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const clientQuery = useClient(id ?? '');

  if (clientQuery.isLoading) {
    return <LoadingView label="Loading client…" />;
  }
  if (clientQuery.isError || !clientQuery.data) {
    return <ErrorView message={errorMessage(clientQuery.error)} onRetry={() => void clientQuery.refetch()} />;
  }

  const client = clientQuery.data;
  const cases = client.cases ?? [];

  return (
    <Screen refresh={() => void clientQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">{client.fullName}</ThemedText>
        <ThemedText type="muted">Client register entry with linked cases.</ThemedText>
      </ThemedView>

      <SectionTitle>Details</SectionTitle>
      <Card>
        <KeyValue label="Mobile" value={client.mobile} />
        <KeyValue label="Email" value={client.email} />
        <KeyValue label="Address" value={client.address} />
        <KeyValue label="Notes" value={client.notes} />
      </Card>

      <SectionTitle>Cases</SectionTitle>
      {cases.map((item) => (
        <Pressable key={item.id} accessibilityRole="button" onPress={() => router.push(`/case/${item.id}`)}>
          <Card>
            <View style={styles.rowHeader}>
              <ThemedText type="cardTitle">{item.caseNumber}</ThemedText>
              <Badge label={item.status ?? 'ACTIVE'} tone={item.status === 'DISPOSED' ? 'success' : 'navy'} />
            </View>
            {item.title ? <ThemedText type="small">{item.title}</ThemedText> : null}
            {item.internalRef ? <ThemedText type="muted">Ref {item.internalRef}</ThemedText> : null}
          </Card>
        </Pressable>
      ))}
      {cases.length === 0 ? <EmptyView message="No cases linked to this client yet." /> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  rowHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
});
