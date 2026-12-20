import { useState } from 'react';
import { Alert, Platform, StyleSheet, View } from 'react-native';
import { useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { ThemedButton } from '@/components/themed-touchable';
import { Card, ErrorView, KeyValue, LoadingView, Screen, SectionTitle, TextField } from '@/components/ui';
import { Palette, Spacing } from '@/constants/theme';
import { errorMessage, API_BASE } from '@/lib/api';
import { useDocuments, useUploadDocument } from '@/lib/queries';

export default function CaseDocumentsScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';
  const documentsQuery = useDocuments(caseId);
  const upload = useUploadDocument(caseId);
  const [docType, setDocType] = useState('');
  const [busy, setBusy] = useState(false);

  const pickAndUpload = async () => {
    setBusy(true);
    try {
      const { getDocumentAsync } = await import('expo-document-picker');
      const result = await getDocumentAsync({ type: '*/*', copyToCacheDirectory: false });
      if (result.canceled || !result.assets || result.assets.length === 0) {
        setBusy(false);
        return;
      }
      const asset = result.assets[0];
      const formData = new FormData();
      const fileBlob = asset.file as unknown as Blob | undefined;
      if (Platform.OS === 'web' && fileBlob) {
        formData.append('file', fileBlob, asset.name ?? 'document');
      } else {
        formData.append('file', {
          uri: asset.uri,
          name: asset.name ?? 'document',
          type: asset.mimeType ?? 'application/octet-stream',
        } as unknown as Blob);
      }
      formData.append('docType', docType.trim() || 'OTHER');
      await upload.mutateAsync({ formData });
      Alert.alert('Uploaded', 'Document stored and metadata recorded.');
    } catch (error) {
      Alert.alert('Upload failed', errorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  if (documentsQuery.isLoading) {
    return <LoadingView label="Loading documents…" />;
  }
  if (documentsQuery.isError) {
    return <ErrorView message={errorMessage(documentsQuery.error)} onRetry={() => void documentsQuery.refetch()} />;
  }

  const documents = documentsQuery.data ?? [];

  return (
    <Screen refresh={() => void documentsQuery.refetch()}>
      <ThemedView style={styles.header}>
        <ThemedText type="title">Documents</ThemedText>
        <ThemedText type="muted">Case {caseId}. Upload stores the file through the backend storage adapter.</ThemedText>
      </ThemedView>

      <SectionTitle>Upload</SectionTitle>
      <Card>
        <TextField label="Document type" value={docType} onChangeText={setDocType} hint="e.g. WRIT, VAKALATNAMA, EVIDENCE" />
        <ThemedButton
          title={busy ? 'Uploading…' : 'Choose file and upload'}
          variant="gold"
          onPress={() => void pickAndUpload()}
          disabled={busy}
        />
      </Card>

      <SectionTitle>Stored documents</SectionTitle>
      {documents.map((document) => (
        <Card key={document.id}>
          <KeyValue label="File" value={document.fileName ?? document.id} />
          <KeyValue label="Type" value={document.docType} />
          <KeyValue label="Uploaded" value={document.uploadedAt ?? null} />
          <View style={styles.row}>
            <ThemedText type="muted" style={styles.link}>
              Download endpoint: {API_BASE}/documents/{document.id}/download
            </ThemedText>
          </View>
        </Card>
      ))}
      {documents.length === 0 ? <ThemedText type="muted">No documents stored for this case yet.</ThemedText> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: Spacing.xs },
  row: { flexDirection: 'row', justifyContent: 'flex-end', paddingTop: Spacing.xs },
  link: { color: Palette.navy, fontWeight: '600' },
});
