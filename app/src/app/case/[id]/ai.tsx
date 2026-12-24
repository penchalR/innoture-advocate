import { useEffect, useMemo, useRef, useState } from 'react';
import { Pressable, StyleSheet, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useQueryClient } from '@tanstack/react-query';

import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import {
  Badge,
  Chip,
  ChipRow,
  ErrorView,
  LoadingView,
  Screen,
  SelectField,
  TextField,
} from '@/components/ui';
import { Fonts, Radius, Spacing, Workspace } from '@/constants/theme';
import { ApiError, errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { exportAuthenticatedFile } from '@/lib/file-export';
import {
  useAiJobs,
  useApproveDraft,
  useApproveSummary,
  useCancelAiJob,
  useCase,
  useDocuments,
  useDraft,
  useDraftApprovals,
  useDraftVersions,
  useDrafts,
  useExtractDocument,
  useSubmitAiJob,
  useSummaries,
  useSummary,
  useTemplates,
  useUpdateDraftSection,
} from '@/lib/queries';
import { useSession } from '@/lib/session';

const DOC_TYPES = [
  { value: 'AFFIDAVIT', label: 'Affidavit (starter)' },
  { value: 'LEGAL_NOTICE', label: 'Legal Notice (starter)' },
];

const SUMMARY_TYPES = [
  { value: 'BRIEF', label: 'Brief summary' },
  { value: 'DETAILED', label: 'Detailed summary' },
  { value: 'TIMELINE', label: 'Timeline' },
  { value: 'CASE_PREP', label: 'Case prep' },
];

const LANGUAGES = [
  { value: 'en', label: 'English' },
  { value: 'te', label: 'Telugu' },
  { value: 'hi', label: 'Hindi' },
];

function makeIdempotencyKey(): string {
  return `ui-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

function jobTone(status: string): 'neutral' | 'success' | 'danger' | 'gold' | 'navy' {
  switch (status) {
    case 'SUCCEEDED':
      return 'success';
    case 'FAILED':
    case 'CANCELLED':
      return 'danger';
    case 'RUNNING':
    case 'RETRY_WAIT':
      return 'gold';
    default:
      return 'navy';
  }
}

export default function CaseAiWorkspaceScreen() {
  const { width } = useWindowDimensions();
  const isWide = width >= 1180;
  const isSplit = width >= 900;
  const { id } = useLocalSearchParams<{ id: string }>();
  const caseId = id ?? '';
  const user = useSession((state) => state.user);
  const canGenerateAndApprove = user?.role === 'ADMIN' || user?.role === 'ADVOCATE';
  const queryClient = useQueryClient();
  const seenSucceededRef = useRef<Set<string>>(new Set());

  const caseQuery = useCase(caseId);
  const documentsQuery = useDocuments(caseId);
  const templatesQuery = useTemplates();
  const jobsQuery = useAiJobs(caseId);
  const draftsQuery = useDrafts(caseId);
  const summariesQuery = useSummaries(caseId);

  const extractDoc = useExtractDocument(caseId);
  const submitJob = useSubmitAiJob(caseId);
  const cancelJob = useCancelAiJob(caseId);

  const [mode, setMode] = useState<'DRAFT' | 'SUMMARY'>('DRAFT');
  const [selectedDocs, setSelectedDocs] = useState<string[]>([]);
  const [docType, setDocType] = useState('AFFIDAVIT');
  const [summaryType, setSummaryType] = useState('BRIEF');
  const [language, setLanguage] = useState('en');
  const [templateId, setTemplateId] = useState('');
  const [draftInstructions, setDraftInstructions] = useState('');
  const [summaryInstructions, setSummaryInstructions] = useState('');
  const instructions = mode === 'DRAFT' ? draftInstructions : summaryInstructions;
  const setInstructions = mode === 'DRAFT' ? setDraftInstructions : setSummaryInstructions;

  const [submitError, setSubmitError] = useState<string | null>(null);
  const [submitOk, setSubmitOk] = useState<string | null>(null);
  const [exportError, setExportError] = useState<string | null>(null);
  const [extractingDocId, setExtractingDocId] = useState<string | null>(null);
  const pendingIntentRef = useRef<{ signature: string; key: string } | null>(null);
  const submittingRef = useRef(false);

  const [selectedDraftId, setSelectedDraftId] = useState<string | null>(null);
  const [selectedSummaryId, setSelectedSummaryId] = useState<string | null>(null);
  const [editingSectionKey, setEditingSectionKey] = useState<string | null>(null);
  const [editingContent, setEditingContent] = useState('');
  const [editError, setEditError] = useState<string | null>(null);
  const [reviewMsg, setReviewMsg] = useState<string | null>(null);

  const activeDraftId =
    selectedDraftId ?? (!selectedSummaryId ? (draftsQuery.data?.[0]?.id ?? null) : null);
  const activeSummaryId =
    selectedSummaryId ?? (!activeDraftId ? (summariesQuery.data?.[0]?.id ?? null) : null);

  const draftDetail = useDraft(activeDraftId);
  const draftVersions = useDraftVersions(activeDraftId);
  const draftApprovals = useDraftApprovals(activeDraftId);
  const updateSection = useUpdateDraftSection(activeDraftId ?? '', caseId);
  const approveDraft = useApproveDraft(activeDraftId ?? '', caseId);

  const summaryDetail = useSummary(activeSummaryId);
  const approveSummary = useApproveSummary(activeSummaryId ?? '', caseId);

  useEffect(() => {
    const list = jobsQuery.data ?? [];
    let newDraft = false;
    let newSummary = false;
    for (const j of list) {
      if (j.status === 'SUCCEEDED' && !seenSucceededRef.current.has(j.id)) {
        seenSucceededRef.current.add(j.id);
        if (j.resultType === 'DRAFT') newDraft = true;
        if (j.resultType === 'SUMMARY') newSummary = true;
      }
    }
    if (newDraft) void queryClient.invalidateQueries({ queryKey: ['drafts'] });
    if (newSummary) void queryClient.invalidateQueries({ queryKey: ['summaries'] });
  }, [jobsQuery.data, queryClient, user?.id, caseId]);

  const filteredTemplates = useMemo(
    () =>
      (templatesQuery.data ?? [])
        .filter((t) => t.docType === docType)
        .map((t) => ({ value: t.id, label: `${t.title} (${t.approvalStatus})` })),
    [templatesQuery.data, docType],
  );

  if (caseQuery.isLoading || documentsQuery.isLoading) {
    return <LoadingView label="Loading drafting workspace…" />;
  }
  if (caseQuery.isError || !caseQuery.data) {
    return <ErrorView message={errorMessage(caseQuery.error)} onRetry={() => void caseQuery.refetch()} />;
  }

  const docs = documentsQuery.data ?? [];
  const jobs = jobsQuery.data ?? [];
  const drafts = draftsQuery.data ?? [];
  const summaries = summariesQuery.data ?? [];

  const toggleDoc = (docId: string) => {
    setSelectedDocs((prev) =>
      prev.includes(docId) ? prev.filter((item) => item !== docId) : [...prev, docId],
    );
  };

  const handleExtract = async (docId: string) => {
    setSubmitError(null);
    setSubmitOk(null);
    setExtractingDocId(docId);
    try {
      const res = await extractDoc.mutateAsync(docId);
      if (res.status === 'EXTRACTED') {
        setSubmitOk(`Extracted ${res.segmentCount} segment(s) ready for drafting.`);
      } else {
        setSubmitError(`Extraction: ${res.status}. ${res.warningMessage ?? 'No embedded text found.'}`);
      }
    } catch (error) {
      setSubmitError(errorMessage(error));
    } finally {
      setExtractingDocId(null);
    }
  };

  const handleGenerate = async () => {
    if (submittingRef.current) return;
    setSubmitError(null);
    setSubmitOk(null);
    if (selectedDocs.length === 0) {
      setSubmitError('Select at least one extracted source document.');
      return;
    }
    const unextracted = docs.filter((d) => selectedDocs.includes(d.id) && d.extractionStatus !== 'EXTRACTED');
    if (unextracted.length > 0) {
      setSubmitError(`Extract text first for: ${unextracted.map((d) => d.fileName ?? d.id).join(', ')}`);
      return;
    }
    submittingRef.current = true;
    try {
      const body: Record<string, unknown> = {
        caseId,
        operationType: mode,
        documentIds: [...selectedDocs].sort(),
        language,
        instructions: instructions.trim() || undefined,
      };
      if (mode === 'DRAFT') {
        body.docType = docType;
        if (templateId) body.templateId = templateId;
      } else {
        body.summaryType = summaryType;
      }
      const signature = JSON.stringify(body);
      if (!pendingIntentRef.current || pendingIntentRef.current.signature !== signature) {
        pendingIntentRef.current = { signature, key: makeIdempotencyKey() };
      }
      const created = await submitJob.mutateAsync({ body, idempotencyKey: pendingIntentRef.current.key });
      pendingIntentRef.current = null;
      setSubmitOk(`Submitted ${created.operationType} job (${created.status}).`);
    } catch (error) {
      setSubmitError(errorMessage(error));
    } finally {
      submittingRef.current = false;
    }
  };

  const handleSaveSection = async () => {
    if (!draftDetail.data || !editingSectionKey) return;
    setEditError(null);
    setReviewMsg(null);
    try {
      await updateSection.mutateAsync({
        sectionKey: editingSectionKey,
        expectedVersionLock: draftDetail.data.versionLock,
        content: editingContent,
      });
      setEditingSectionKey(null);
      setEditingContent('');
      setReviewMsg('Section saved as a new draft version.');
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setEditError('This draft changed elsewhere. Reloaded latest version.');
        void draftDetail.refetch();
      } else {
        setEditError(errorMessage(error));
      }
    }
  };

  const handleApproveDraft = async () => {
    if (!draftDetail.data) return;
    setEditError(null);
    setReviewMsg(null);
    try {
      await approveDraft.mutateAsync(draftDetail.data.versionLock);
      setReviewMsg(`Approved exact version v${draftDetail.data.currentVersion}.`);
    } catch (error) {
      if (error instanceof ApiError && error.status === 409) {
        setEditError('Version conflict: the draft changed since you opened it. Review before approving.');
        void draftDetail.refetch();
      } else {
        setEditError(errorMessage(error));
      }
    }
  };

  const handleApproveSummary = async () => {
    if (!summaryDetail.data) return;
    setEditError(null);
    setReviewMsg(null);
    try {
      await approveSummary.mutateAsync(summaryDetail.data.versionLock);
      setReviewMsg(`Approved summary v${summaryDetail.data.currentVersion}.`);
    } catch (error) {
      setEditError(errorMessage(error));
      void summaryDetail.refetch();
    }
  };

  const handleExport = async (
    kind: 'drafts' | 'summaries',
    resourceId: string,
    format: 'txt' | 'md' | 'docx' | 'pdf',
  ) => {
    setExportError(null);
    try {
      await exportAuthenticatedFile({
        path: `/${kind}/${resourceId}/export`,
        format,
        fileName: `${kind}-${resourceId.slice(0, 8)}.${format}`,
      });
    } catch (error) {
      setExportError(errorMessage(error));
    }
  };

  const refreshAll = () => {
    void documentsQuery.refetch();
    void jobsQuery.refetch();
    void draftsQuery.refetch();
    void summariesQuery.refetch();
    if (activeDraftId) {
      void draftDetail.refetch();
      void draftVersions.refetch();
      void draftApprovals.refetch();
    }
    if (activeSummaryId) void summaryDetail.refetch();
  };

  return (
    <Screen full refresh={refreshAll}>
      {/* Studio Header */}
      <View style={styles.studioHeader}>
        <View style={styles.studioHeaderLeft}>
          <ThemedButton
            title="← Back to case"
            variant="ghost"
            small
            onPress={() => (router.canGoBack() ? router.back() : router.replace(`/case/${caseId}`))}
          />
          <View style={styles.headerText}>
            <ThemedText style={styles.mono}>{caseQuery.data.caseNumber}</ThemedText>
            <ThemedText type="title" style={styles.studioTitle}>Drafting & Summary</ThemedText>
          </View>
        </View>
        <View style={styles.studioHeaderRight}>
          <ThemedButton title="Manage documents" variant="secondary" small onPress={() => router.push(`/case/${caseId}/documents`)} />
          <ThemedButton title="Refresh" variant="ghost" small onPress={refreshAll} />
        </View>
      </View>

      {/* 3-Pane Studio Layout on Wide Desktop */}
      <View style={[styles.studioGrid, isSplit ? styles.studioGridRow : null]}>
        {/* LEFT PANE: Evidence + Configure + Job Queue */}
        <View style={[styles.leftRail, isSplit ? { width: isWide ? 310 : 280 } : null]}>
          {canGenerateAndApprove ? (
            <>
              <View style={styles.paneSheet}>
                <View style={styles.paneHead}>
                  <ThemedText style={styles.paneLabel}>1. Source Evidence</ThemedText>
                  <ThemedText style={styles.paneCount}>{selectedDocs.length}/{docs.length}</ThemedText>
                </View>
                <View style={styles.paneBody}>
                  {docs.length === 0 ? (
                    <ThemedText type="muted">Upload case documents first to draft from verified evidence.</ThemedText>
                  ) : (
                    docs.map((doc) => {
                      const selected = selectedDocs.includes(doc.id);
                      const extracted = doc.extractionStatus === 'EXTRACTED';
                      return (
                        <View key={doc.id} style={[styles.docItem, selected ? styles.docItemSelected : null]}>
                          <Pressable
                            accessibilityRole="checkbox"
                            accessibilityState={{ checked: selected }}
                            onPress={() => toggleDoc(doc.id)}
                            style={styles.docCheck}
                          >
                            <View style={[styles.checkBox, selected ? styles.checkBoxOn : null]}>
                              {selected ? <ThemedText style={styles.checkTick}>✓</ThemedText> : null}
                            </View>
                            <View style={styles.docMeta}>
                              <ThemedText numberOfLines={1} style={styles.docName}>{doc.fileName ?? doc.id}</ThemedText>
                              <View style={styles.badgeRow}>
                                <Badge label={doc.extractionStatus ?? 'NOT_PROCESSED'} tone={extracted ? 'success' : 'gold'} />
                              </View>
                            </View>
                          </Pressable>
                          {!extracted ? (
                            <ThemedButton
                              title={extractingDocId === doc.id ? '…' : 'Extract'}
                              variant="ghost"
                              small
                              disabled={extractingDocId === doc.id}
                              onPress={() => void handleExtract(doc.id)}
                            />
                          ) : null}
                        </View>
                      );
                    })
                  )}
                </View>
              </View>

              <View style={styles.paneSheet}>
                <View style={styles.paneHead}>
                  <ThemedText style={styles.paneLabel}>2. Configure</ThemedText>
                </View>
                <View style={styles.paneBody}>
                  <ChipRow>
                    <Chip label="Draft" active={mode === 'DRAFT'} onPress={() => setMode('DRAFT')} />
                    <Chip label="Summary" active={mode === 'SUMMARY'} onPress={() => setMode('SUMMARY')} />
                  </ChipRow>
                  {mode === 'DRAFT' ? (
                    <>
                      <SelectField label="Document type" options={DOC_TYPES} value={docType} onChange={setDocType} allowClear={false} />
                      <SelectField label="Template" options={filteredTemplates} value={templateId} onChange={setTemplateId} />
                    </>
                  ) : (
                    <SelectField label="Summary type" options={SUMMARY_TYPES} value={summaryType} onChange={setSummaryType} allowClear={false} />
                  )}
                  <SelectField label="Language" options={LANGUAGES} value={language} onChange={setLanguage} allowClear={false} />
                  <TextField
                    label="Instructions"
                    value={instructions}
                    onChangeText={setInstructions}
                    multiline
                    placeholder="Key facts, dates, or points to emphasize"
                  />
                  {submitError ? <ThemedText style={styles.errorText}>{submitError}</ThemedText> : null}
                  {submitOk ? <ThemedText style={styles.okText}>{submitOk}</ThemedText> : null}
                  <ThemedButton
                    title={submitJob.isPending ? 'Submitting…' : mode === 'DRAFT' ? 'Generate draft' : 'Generate summary'}
                    variant="gold"
                    disabled={submitJob.isPending}
                    onPress={() => void handleGenerate()}
                  />
                </View>
              </View>

              <View style={styles.paneSheet}>
                <View style={styles.paneHead}>
                  <ThemedText style={styles.paneLabel}>3. Job Queue</ThemedText>
                  <ThemedText style={styles.paneCount}>{jobs.length}</ThemedText>
                </View>
                <View style={styles.paneBody}>
                  {jobs.length === 0 ? (
                    <ThemedText type="muted">No generation jobs submitted yet.</ThemedText>
                  ) : (
                    jobs.slice(0, 6).map((job) => (
                      <View key={job.id} style={styles.jobItem}>
                        <View style={styles.itemHead}>
                          <ThemedText style={styles.jobTitle}>{job.operationType}</ThemedText>
                          <Badge label={job.status} tone={jobTone(job.status)} />
                        </View>
                        <ThemedText type="muted">
                          Attempt {job.attemptCount}/{job.maxAttempts} · {formatFriendly(job.createdAt)}
                        </ThemedText>
                        {job.errorMessage ? <ThemedText style={styles.errorText}>{job.errorMessage}</ThemedText> : null}
                        {job.executionUncertain ? (
                          <ThemedText style={styles.errorText}>Provider status uncertain after timeout.</ThemedText>
                        ) : null}
                        <View style={styles.rowActions}>
                          {(job.status === 'QUEUED' || job.status === 'RUNNING' || job.status === 'RETRY_WAIT') ? (
                            <ThemedButton title="Cancel" variant="danger" small onPress={() => void cancelJob.mutateAsync(job.id)} />
                          ) : null}
                          {job.status === 'SUCCEEDED' && job.resultRef && job.resultType === 'DRAFT' ? (
                            <ThemedButton title="Open" variant="secondary" small onPress={() => { setSelectedSummaryId(null); setSelectedDraftId(job.resultRef ?? null); }} />
                          ) : null}
                          {job.status === 'SUCCEEDED' && job.resultRef && job.resultType === 'SUMMARY' ? (
                            <ThemedButton title="Open" variant="secondary" small onPress={() => { setSelectedDraftId(null); setSelectedSummaryId(job.resultRef ?? null); }} />
                          ) : null}
                        </View>
                      </View>
                    ))
                  )}
                </View>
              </View>
            </>
          ) : (
            <View style={styles.paneSheet}>
              <View style={styles.paneBody}>
                <ThemedText type="muted">
                  Assistants may review and edit drafts, but cannot start AI jobs, approve versions, or export files.
                </ThemedText>
              </View>
            </View>
          )}
        </View>

        {/* CENTER PANE: Saved Switcher + Paper Drafting Canvas */}
        <View style={styles.centerPane}>
          {/* Document Selector Strip */}
          <View style={styles.docTabs}>
            {drafts.map((d) => {
              const active = activeDraftId === d.id;
              return (
                <Pressable
                  key={d.id}
                  onPress={() => { setSelectedSummaryId(null); setSelectedDraftId(d.id); setEditingSectionKey(null); setEditError(null); setReviewMsg(null); }}
                  style={[styles.docTab, active ? styles.docTabActive : null]}
                >
                  <ThemedText numberOfLines={1} style={[styles.docTabText, active ? styles.docTabTextActive : null]}>
                    {d.title}
                  </ThemedText>
                  <Badge label={`v${d.currentVersion} ${d.status}`} tone={d.status === 'APPROVED' ? 'success' : 'gold'} />
                </Pressable>
              );
            })}
            {summaries.map((s) => {
              const active = activeSummaryId === s.id;
              return (
                <Pressable
                  key={s.id}
                  onPress={() => { setSelectedDraftId(null); setSelectedSummaryId(s.id); setEditingSectionKey(null); setEditError(null); setReviewMsg(null); }}
                  style={[styles.docTab, active ? styles.docTabActive : null]}
                >
                  <ThemedText numberOfLines={1} style={[styles.docTabText, active ? styles.docTabTextActive : null]}>
                    {s.title}
                  </ThemedText>
                  <Badge label={`SUMMARY v${s.currentVersion}`} tone={s.status === 'APPROVED' ? 'success' : 'navy'} />
                </Pressable>
              );
            })}
          </View>

          {activeDraftId && draftDetail.data ? (
            <View style={styles.paperSheet}>
              {/* Action toolbar */}
              <View style={styles.paperToolbar}>
                <View style={styles.paperMeta}>
                  <ThemedText style={styles.paperKicker}>
                    {draftDetail.data.docType} · {draftDetail.data.language.toUpperCase()} · Lock {draftDetail.data.versionLock}
                  </ThemedText>
                  <ThemedText type="section" style={styles.paperTitle}>{draftDetail.data.title}</ThemedText>
                </View>
                <View style={styles.paperActions}>
                  <Badge
                    label={`${draftDetail.data.status} · v${draftDetail.data.currentVersion}`}
                    tone={draftDetail.data.status === 'APPROVED' ? 'success' : 'gold'}
                  />
                  {canGenerateAndApprove && draftDetail.data.status !== 'APPROVED' ? (
                    <ThemedButton title={`Approve v${draftDetail.data.currentVersion}`} variant="primary" small onPress={() => void handleApproveDraft()} />
                  ) : null}
                </View>
              </View>

              {editError ? <View style={styles.alertBoxErr}><ThemedText style={styles.errorText}>{editError}</ThemedText></View> : null}
              {reviewMsg ? <View style={styles.alertBoxOk}><ThemedText style={styles.okText}>{reviewMsg}</ThemedText></View> : null}

              {/* Legal document body */}
              <View style={styles.paperBody}>
                {(draftDetail.data.latest?.sections ?? []).map((sec) => (
                  <View key={sec.key} style={styles.sectionBlock}>
                    <View style={styles.sectionHeadRow}>
                      <ThemedText style={styles.sectionHeading}>{sec.heading}</ThemedText>
                      {editingSectionKey !== sec.key ? (
                        <ThemedButton
                          title="Edit"
                          variant="ghost"
                          small
                          onPress={() => {
                            setEditingSectionKey(sec.key);
                            setEditingContent(sec.content);
                          }}
                        />
                      ) : null}
                    </View>
                    {editingSectionKey === sec.key ? (
                      <View style={styles.editArea}>
                        <TextField label="Section content" value={editingContent} onChangeText={setEditingContent} multiline />
                        <View style={styles.rowActions}>
                          <ThemedButton title="Save new version" variant="primary" small onPress={() => void handleSaveSection()} />
                          <ThemedButton title="Cancel" variant="ghost" small onPress={() => setEditingSectionKey(null)} />
                        </View>
                      </View>
                    ) : (
                      <ThemedText style={styles.prose}>{sec.content}</ThemedText>
                    )}
                  </View>
                ))}
              </View>

              {/* Export Bar */}
              {canGenerateAndApprove ? (
                <View style={styles.exportBar}>
                  <ThemedText style={styles.exportLabel}>Export</ThemedText>
                  <View style={styles.rowActions}>
                    <ThemedButton title="Word (.docx)" variant="secondary" small onPress={() => void handleExport('drafts', activeDraftId, 'docx')} />
                    <ThemedButton title="PDF (.pdf)" variant="secondary" small onPress={() => void handleExport('drafts', activeDraftId, 'pdf')} />
                    <ThemedButton title="Text (.txt)" variant="ghost" small onPress={() => void handleExport('drafts', activeDraftId, 'txt')} />
                    <ThemedButton title="Markdown (.md)" variant="ghost" small onPress={() => void handleExport('drafts', activeDraftId, 'md')} />
                  </View>
                  {exportError ? <ThemedText style={styles.errorText}>{exportError}</ThemedText> : null}
                </View>
              ) : null}
            </View>
          ) : activeSummaryId && summaryDetail.data ? (
            <View style={styles.paperSheet}>
              <View style={styles.paperToolbar}>
                <View style={styles.paperMeta}>
                  <ThemedText style={styles.paperKicker}>
                    {summaryDetail.data.summaryType} · {summaryDetail.data.language.toUpperCase()}
                  </ThemedText>
                  <ThemedText type="section" style={styles.paperTitle}>{summaryDetail.data.title}</ThemedText>
                </View>
                <View style={styles.paperActions}>
                  <Badge
                    label={`${summaryDetail.data.status} · v${summaryDetail.data.currentVersion}`}
                    tone={summaryDetail.data.status === 'APPROVED' ? 'success' : 'gold'}
                  />
                  {canGenerateAndApprove && summaryDetail.data.status !== 'APPROVED' ? (
                    <ThemedButton title={`Approve v${summaryDetail.data.currentVersion}`} variant="primary" small onPress={() => void handleApproveSummary()} />
                  ) : null}
                </View>
              </View>

              {editError ? <View style={styles.alertBoxErr}><ThemedText style={styles.errorText}>{editError}</ThemedText></View> : null}
              {reviewMsg ? <View style={styles.alertBoxOk}><ThemedText style={styles.okText}>{reviewMsg}</ThemedText></View> : null}

              <View style={styles.paperBody}>
                <ThemedText style={styles.prose}>
                  {String(summaryDetail.data.latest?.content?.summary ?? '—')}
                </ThemedText>
                {(summaryDetail.data.latest?.warnings ?? []).length > 0 ? (
                  <View style={styles.warnNote}>
                    <ThemedText style={styles.warnNoteTitle}>Review notes</ThemedText>
                    <ThemedText type="small">{summaryDetail.data.latest?.warnings.join('; ')}</ThemedText>
                  </View>
                ) : null}
              </View>

              {canGenerateAndApprove ? (
                <View style={styles.exportBar}>
                  <ThemedText style={styles.exportLabel}>Export</ThemedText>
                  <View style={styles.rowActions}>
                    <ThemedButton title="Word (.docx)" variant="secondary" small onPress={() => void handleExport('summaries', activeSummaryId, 'docx')} />
                    <ThemedButton title="PDF (.pdf)" variant="secondary" small onPress={() => void handleExport('summaries', activeSummaryId, 'pdf')} />
                    <ThemedButton title="Text (.txt)" variant="ghost" small onPress={() => void handleExport('summaries', activeSummaryId, 'txt')} />
                    <ThemedButton title="Markdown (.md)" variant="ghost" small onPress={() => void handleExport('summaries', activeSummaryId, 'md')} />
                  </View>
                  {exportError ? <ThemedText style={styles.errorText}>{exportError}</ThemedText> : null}
                </View>
              ) : null}
            </View>
          ) : (
            <View style={styles.emptyCanvas}>
              <ThemedText type="section">No draft selected</ThemedText>
              <ThemedText type="muted">
                Select extracted case documents on the left to generate a legal draft or summary, or choose an existing document tab above.
              </ThemedText>
            </View>
          )}
        </View>

        {/* RIGHT INSPECTOR: Evidence Verification + Version & Approval History */}
        <View style={[styles.rightRail, isWide ? { width: 270 } : isSplit ? { width: 240 } : null]}>
          <View style={styles.paneSheet}>
            <View style={styles.paneHead}>
              <ThemedText style={styles.paneLabel}>Evidence Refs</ThemedText>
            </View>
            <View style={styles.paneBody}>
              {activeDraftId && (draftDetail.data?.latest?.sourceRefs ?? []).length > 0 ? (
                (draftDetail.data?.latest?.sourceRefs ?? []).map((ref, idx) => {
                  const avail =
                    draftDetail.data?.latest?.sourceRefStatuses?.find((s) => s.documentId === ref.documentId)?.availability ?? 'ACTIVE';
                  return (
                    <View key={`${ref.documentId}-${idx}`} style={styles.refItem}>
                      <View style={styles.badgeRow}>
                        <Badge
                          label={ref.verificationStatus ?? 'UNVERIFIED'}
                          tone={ref.verificationStatus === 'VERIFIED_QUOTE' ? 'success' : 'neutral'}
                        />
                        <Badge label={avail} tone={avail === 'ACTIVE' ? 'navy' : 'danger'} />
                      </View>
                      <ThemedText style={styles.refMeta}>
                        {ref.locationType ?? 'DOC'} {ref.locationIndex ?? ''} · {ref.documentId.slice(0, 8)}
                      </ThemedText>
                      {ref.excerpt ? <ThemedText type="small">&ldquo;{ref.excerpt}&rdquo;</ThemedText> : null}
                    </View>
                  );
                })
              ) : (
                <ThemedText type="muted">No source citations attached to the selected document.</ThemedText>
              )}
            </View>
          </View>

          {activeDraftId && (draftDetail.data?.latest?.missingInfo ?? []).length > 0 ? (
            <View style={styles.paneSheet}>
              <View style={styles.paneHead}>
                <ThemedText style={styles.paneLabel}>Missing / Review</ThemedText>
              </View>
              <View style={styles.paneBody}>
                {(draftDetail.data?.latest?.missingInfo ?? []).map((note, idx) => (
                  <ThemedText key={idx} type="small">• {note}</ThemedText>
                ))}
              </View>
            </View>
          ) : null}

          {activeDraftId ? (
            <View style={styles.paneSheet}>
              <View style={styles.paneHead}>
                <ThemedText style={styles.paneLabel}>Versions ({draftVersions.data?.length ?? 0})</ThemedText>
              </View>
              <View style={styles.paneBody}>
                {(draftVersions.data ?? []).map((v) => (
                  <View key={v.id} style={styles.historyRow}>
                    <ThemedText style={styles.historyVer}>v{v.versionNumber}</ThemedText>
                    <ThemedText type="muted">{formatFriendly(v.createdAt)}</ThemedText>
                  </View>
                ))}
                {(draftVersions.data ?? []).length === 0 ? <ThemedText type="muted">—</ThemedText> : null}
              </View>
            </View>
          ) : null}

          {activeDraftId ? (
            <View style={styles.paneSheet}>
              <View style={styles.paneHead}>
                <ThemedText style={styles.paneLabel}>Approvals ({draftApprovals.data?.length ?? 0})</ThemedText>
              </View>
              <View style={styles.paneBody}>
                {(draftApprovals.data ?? []).map((a) => (
                  <View key={a.id} style={styles.historyRow}>
                    <ThemedText style={styles.historyVer}>Approved v{a.approvedVersion}</ThemedText>
                    <ThemedText type="muted">{formatFriendly(a.approvedAt)}</ThemedText>
                  </View>
                ))}
                {(draftApprovals.data ?? []).length === 0 ? (
                  <ThemedText type="muted">Not yet approved.</ThemedText>
                ) : null}
              </View>
            </View>
          ) : null}
        </View>
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  studioHeader: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingBottom: Spacing.m,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  studioHeaderLeft: { flexDirection: 'row', alignItems: 'center', gap: Spacing.l, flexWrap: 'wrap' },
  studioHeaderRight: { flexDirection: 'row', gap: Spacing.s },
  headerText: { gap: 1 },
  studioTitle: { fontSize: 28, lineHeight: 32 },
  mono: { fontFamily: Fonts.mono, fontSize: 11, color: Workspace.brass },
  studioGrid: { gap: Spacing.l },
  studioGridRow: { flexDirection: 'row', alignItems: 'flex-start' },
  leftRail: { gap: Spacing.m },
  centerPane: { flex: 1, gap: Spacing.m, minWidth: 0 },
  rightRail: { gap: Spacing.m },
  paneSheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
  },
  paneHead: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: Spacing.m,
    paddingVertical: 10,
    backgroundColor: Workspace.surfaceMuted,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
  },
  paneLabel: {
    fontFamily: Fonts.mono,
    fontSize: 10,
    fontWeight: '600',
    letterSpacing: 0.9,
    textTransform: 'uppercase',
    color: Workspace.inkMuted,
  },
  paneCount: { fontFamily: Fonts.mono, fontSize: 10.5, color: Workspace.brass },
  paneBody: { padding: Spacing.m, gap: Spacing.s },
  docItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    padding: 8,
    borderWidth: 1,
    borderColor: Workspace.borderSubtle,
    borderRadius: Radius.sharp,
    backgroundColor: Workspace.surfaceSubtle,
  },
  docItemSelected: { borderColor: Workspace.brass, backgroundColor: Workspace.brassSoft },
  docCheck: { flex: 1, flexDirection: 'row', alignItems: 'center', gap: 8, minWidth: 0 },
  checkBox: {
    width: 16,
    height: 16,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: 2,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: Workspace.surface,
  },
  checkBoxOn: { backgroundColor: Workspace.brass, borderColor: Workspace.brass },
  checkTick: { color: '#FFFFFF', fontSize: 11, fontWeight: '700', lineHeight: 13 },
  docMeta: { flex: 1, gap: 3, minWidth: 0 },
  docName: { fontSize: 12.5, fontWeight: '500', color: Workspace.ink },
  badgeRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 4 },
  jobItem: {
    gap: 4,
    paddingBottom: 10,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  itemHead: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: 6 },
  jobTitle: { fontSize: 12.5, fontWeight: '600', color: Workspace.ink },
  rowActions: { flexDirection: 'row', flexWrap: 'wrap', gap: 6, paddingTop: 2 },
  docTabs: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  docTab: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 12,
    paddingVertical: 8,
    backgroundColor: Workspace.surfaceSubtle,
    borderWidth: 1,
    borderColor: Workspace.border,
    borderRadius: Radius.sharp,
    maxWidth: 320,
  },
  docTabActive: { backgroundColor: Workspace.surface, borderColor: Workspace.brass },
  docTabText: { fontSize: 13, fontWeight: '500', color: Workspace.inkBody, flexShrink: 1 },
  docTabTextActive: { color: Workspace.ink, fontWeight: '600' },
  paperSheet: {
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
  },
  paperToolbar: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: Spacing.m,
    paddingHorizontal: Spacing.xl,
    paddingVertical: Spacing.l,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    backgroundColor: Workspace.surfaceSubtle,
  },
  paperMeta: { flex: 1, minWidth: 200, gap: 2 },
  paperKicker: { fontFamily: Fonts.mono, fontSize: 10.5, letterSpacing: 0.7, color: Workspace.brass, textTransform: 'uppercase' },
  paperTitle: { fontSize: 24, lineHeight: 28 },
  paperActions: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  paperBody: { padding: Spacing.xl, gap: Spacing.xl },
  sectionBlock: { gap: 8, paddingBottom: Spacing.l, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  sectionHeadRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.s },
  sectionHeading: {
    fontFamily: Fonts.mono,
    fontSize: 11.5,
    fontWeight: '600',
    letterSpacing: 0.7,
    textTransform: 'uppercase',
    color: Workspace.ink,
  },
  prose: { fontSize: 14.5, lineHeight: 23, color: Workspace.inkBody },
  editArea: { gap: Spacing.s },
  exportBar: {
    paddingHorizontal: Spacing.xl,
    paddingVertical: Spacing.m,
    borderTopWidth: 1,
    borderTopColor: Workspace.border,
    backgroundColor: Workspace.surfaceSubtle,
    gap: 8,
  },
  exportLabel: { fontFamily: Fonts.mono, fontSize: 10, letterSpacing: 0.9, textTransform: 'uppercase', color: Workspace.inkMuted },
  emptyCanvas: {
    padding: Spacing.xxl,
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderStyle: 'dashed',
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    gap: Spacing.s,
    alignItems: 'center',
  },
  refItem: { gap: 4, paddingBottom: 10, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  refMeta: { fontFamily: Fonts.mono, fontSize: 10.5, color: Workspace.inkMuted },
  historyRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingVertical: 4,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  historyVer: { fontFamily: Fonts.mono, fontSize: 11.5, fontWeight: '600', color: Workspace.ink },
  warnNote: {
    padding: Spacing.m,
    backgroundColor: Workspace.warningBg,
    borderWidth: 1,
    borderColor: Workspace.warningBorder,
    borderRadius: Radius.sharp,
    gap: 4,
  },
  warnNoteTitle: { fontFamily: Fonts.mono, fontSize: 10.5, fontWeight: '600', color: Workspace.warning, textTransform: 'uppercase' },
  alertBoxErr: { margin: Spacing.l, marginBottom: 0, padding: Spacing.m, backgroundColor: Workspace.dangerBg, borderWidth: 1, borderColor: Workspace.dangerBorder, borderRadius: Radius.sharp },
  alertBoxOk: { margin: Spacing.l, marginBottom: 0, padding: Spacing.m, backgroundColor: Workspace.successBg, borderWidth: 1, borderColor: Workspace.successBorder, borderRadius: Radius.sharp },
  errorText: { color: Workspace.danger, fontSize: 12.5, lineHeight: 18 },
  okText: { color: Workspace.success, fontSize: 12.5, lineHeight: 18 },
});
