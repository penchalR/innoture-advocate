import { useState } from 'react';
import { Linking, Platform, StyleSheet, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge, EmptyView, ErrorView, LoadingView, Screen, TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { API_BASE, api, errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { useCase, useDocuments, useExtractDocument, useUploadDocument } from '@/lib/queries';
import { useSession } from '@/lib/session';

export default function CaseDocumentsScreen() {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 960;
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';
  const user = useSession((state) => state.user);
  const isPrivileged = user?.role === 'ADMIN' || user?.role === 'ADVOCATE';

  const caseQuery = useCase(caseId);
  const documentsQuery = useDocuments(caseId);
  const upload = useUploadDocument(caseId);
  const extract = useExtractDocument(caseId);

  const [docType, setDocType] = useState('');
  const [busy, setBusy] = useState(false);
  const [actionId, setActionId] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [actionMsg, setActionMsg] = useState<string | null>(null);

  const downloadDocument = async (documentId: string) => {
    setActionError(null);
    setActionMsg(null);
    try {
      const { url } = await api.get<{ url: string }>(`/documents/${documentId}/download-link`);
      await Linking.openURL(new URL(url, API_BASE).toString());
    } catch (error) {
      setActionError(errorMessage(error));
    }
  };

  const extractText = async (documentId: string) => {
    setActionError(null);
    setActionMsg(null);
    setActionId(documentId);
    try {
      const res = await extract.mutateAsync(documentId);
      if (res.status === 'EXTRACTED') {
        setActionMsg(`Extracted ${res.segmentCount} segment(s) (${res.charCount} characters).`);
      } else {
        setActionError(`Extraction status: ${res.status}. ${res.warningMessage ?? 'No embedded text available.'}`);
      }
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setActionId(null);
    }
  };

  const runAction = async (documentId: string, path: string, method: 'post' | 'delete', okLabel: string) => {
    setActionError(null);
    setActionMsg(null);
    setActionId(documentId);
    try {
      if (method === 'delete') {
        await api.delete(path);
      } else {
        await api.post(path);
      }
      setActionMsg(okLabel);
      await documentsQuery.refetch();
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setActionId(null);
    }
  };

  const pickFileFormData = async (): Promise<FormData | null> => {
    const { getDocumentAsync } = await import('expo-document-picker');
    const result = await getDocumentAsync({ type: '*/*', copyToCacheDirectory: false });
    if (result.canceled || !result.assets || result.assets.length === 0) return null;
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
    return formData;
  };

  const pickAndUpload = async () => {
    setActionError(null);
    setActionMsg(null);
    setBusy(true);
    try {
      const formData = await pickFileFormData();
      if (!formData) return;
      formData.append('docType', docType.trim() || 'OTHER');
      await upload.mutateAsync({ formData });
      setDocType('');
      setActionMsg('Document scanned and stored.');
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setBusy(false);
    }
  };

  const replaceDocument = async (documentId: string, existingType?: string | null) => {
    setActionError(null);
    setActionMsg(null);
    setActionId(documentId);
    try {
      const formData = await pickFileFormData();
      if (!formData) return;
      if (existingType) formData.append('docType', existingType);
      await api.postForm(`/documents/${documentId}/replace`, formData);
      setActionMsg('Document replaced with new version.');
      await documentsQuery.refetch();
    } catch (error) {
      setActionError(errorMessage(error));
    } finally {
      setActionId(null);
    }
  };

  if (documentsQuery.isLoading) return <LoadingView label="Loading documents…" />;
  if (documentsQuery.isError) {
    return <ErrorView message={errorMessage(documentsQuery.error)} onRetry={() => void documentsQuery.refetch()} />;
  }

  const documents = documentsQuery.data ?? [];

  return (
    <Screen wide refresh={() => void documentsQuery.refetch()}>
      <View style={styles.topRow}>
        <ThemedButton
          title="← Back to case"
          variant="ghost"
          small
          onPress={() => (router.canGoBack() ? router.back() : router.replace(`/case/${caseId}`))}
        />
        <ThemedButton
          title="Open Drafting & Summary →"
          variant="gold"
          small
          onPress={() => router.push(`/case/${caseId}/ai`)}
        />
      </View>

      <View style={styles.header}>
        <ThemedText style={styles.mono}>{caseQuery.data?.caseNumber ?? 'CASE'}</ThemedText>
        <ThemedText type="title">Case Documents</ThemedText>
        <ThemedText type="muted">
          Upload, malware-scan, extract text, version, archive, and download case records.
        </ThemedText>
      </View>

      {/* Inline Upload Sheet */}
      <View style={styles.uploadBar}>
        <View style={styles.uploadField}>
          <TextField
            label="Document category"
            value={docType}
            onChangeText={setDocType}
            placeholder="e.g. WRIT, NOTICE, EVIDENCE, ORDER"
          />
        </View>
        <ThemedButton
          title={busy ? 'Uploading…' : 'Choose file & upload'}
          variant="primary"
          disabled={busy}
          onPress={() => void pickAndUpload()}
        />
      </View>

      {actionError ? (
        <View style={styles.errorBox}><ThemedText style={styles.errorText}>{actionError}</ThemedText></View>
      ) : null}
      {actionMsg ? (
        <View style={styles.okBox}><ThemedText style={styles.okText}>{actionMsg}</ThemedText></View>
      ) : null}

      {documents.length === 0 ? (
        <EmptyView message="No documents uploaded for this case yet." />
      ) : (
        <View style={styles.ledger}>
          {isDesktop ? (
            <View style={styles.tableHead}>
              <ThemedText style={[styles.colHead, { flex: 1.8 }]}>File & Metadata</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.2 }]}>Scan & Extraction</ThemedText>
              <ThemedText style={[styles.colHead, { flex: 1.6, textAlign: 'right' }]}>Actions</ThemedText>
            </View>
          ) : null}

          {documents.map((doc) => {
            const isWorking = actionId === doc.id;
            return (
              <View key={doc.id} style={[styles.docRow, isDesktop ? styles.docRowDesktop : null]}>
                <View style={styles.fileCol}>
                  <ThemedText style={styles.fileName}>{doc.fileName ?? doc.id}</ThemedText>
                  <ThemedText type="muted">
                    {doc.docType ?? 'OTHER'} · v{doc.versionNumber ?? 1}
                    {doc.uploadedAt ? ` · ${formatFriendly(doc.uploadedAt)}` : ''}
                  </ThemedText>
                </View>

                <View style={styles.statusCol}>
                  <Badge
                    label={doc.scanStatus ?? 'SCAN_PENDING'}
                    tone={
                      doc.scanStatus === 'CLEAN'
                        ? 'success'
                        : doc.scanStatus === 'INFECTED' || doc.scanStatus === 'SCAN_FAILED'
                          ? 'danger'
                          : 'gold'
                    }
                  />
                  <Badge
                    label={doc.extractionStatus ?? 'NOT_PROCESSED'}
                    tone={
                      doc.extractionStatus === 'EXTRACTED'
                        ? 'success'
                        : doc.extractionStatus === 'OCR_REQUIRED'
                          ? 'gold'
                          : doc.extractionStatus === 'FAILED'
                            ? 'danger'
                            : 'neutral'
                    }
                  />
                  {doc.supersededByDocumentId ? <Badge label="OUTDATED" tone="danger" /> : null}
                  {doc.archivedAt ? <Badge label="ARCHIVED" tone="neutral" /> : null}
                </View>

                <View style={styles.actionsCol}>
                  <ThemedButton
                    title={isWorking ? 'Working…' : 'Extract'}
                    variant="secondary"
                    small
                    disabled={isWorking}
                    onPress={() => void extractText(doc.id)}
                  />
                  <ThemedButton
                    title="Download"
                    variant="ghost"
                    small
                    onPress={() => void downloadDocument(doc.id)}
                  />
                  <ThemedButton
                    title="Rescan"
                    variant="ghost"
                    small
                    disabled={isWorking}
                    onPress={() => void runAction(doc.id, `/documents/${doc.id}/rescan`, 'post', 'Document rescanned.')}
                  />
                  {isPrivileged && !doc.supersededByDocumentId ? (
                    <ThemedButton
                      title="Replace"
                      variant="ghost"
                      small
                      disabled={isWorking}
                      onPress={() => void replaceDocument(doc.id, doc.docType)}
                    />
                  ) : null}
                  {isPrivileged && !doc.archivedAt ? (
                    <ThemedButton
                      title="Archive"
                      variant="ghost"
                      small
                      disabled={isWorking}
                      onPress={() => void runAction(doc.id, `/documents/${doc.id}/archive`, 'post', 'Document archived.')}
                    />
                  ) : null}
                  {isPrivileged ? (
                    <ThemedButton
                      title="Delete"
                      variant="danger"
                      small
                      disabled={isWorking}
                      onPress={() => void runAction(doc.id, `/documents/${doc.id}`, 'delete', 'Document moved to trash.')}
                    />
                  ) : null}
                </View>
              </View>
            );
          })}
        </View>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  topRow: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  header: { gap: 3 },
  mono: { fontFamily: Fonts.mono, fontSize: 12, color: Workspace.brass },
  uploadBar: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'flex-end',
    gap: Spacing.m,
    padding: Spacing.l,
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  uploadField: { flex: 1, minWidth: 240 },
  errorBox: {
    backgroundColor: Workspace.dangerBg,
    borderWidth: 1,
    borderColor: Workspace.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Workspace.danger, fontSize: 13 },
  okBox: {
    backgroundColor: Workspace.successBg,
    borderWidth: 1,
    borderColor: Workspace.successBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  okText: { color: Workspace.success, fontSize: 13 },
  ledger: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  tableHead: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.l,
    paddingVertical: 9,
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    gap: Spacing.m,
  },
  colHead: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  docRow: {
    paddingHorizontal: Spacing.l,
    paddingVertical: 14,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
    gap: Spacing.m,
  },
  docRowDesktop: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  fileCol: { flex: 1.8, gap: 2, minWidth: 0 },
  fileName: { fontSize: 14, fontWeight: '600', color: Workspace.ink },
  statusCol: { flex: 1.2, flexDirection: 'row', flexWrap: 'wrap', gap: 6 },
  actionsCol: { flex: 1.6, flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'flex-end', gap: 6 },
});
