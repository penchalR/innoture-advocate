import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { api } from '@/lib/api';
import { useSession } from '@/lib/session';
import type {
  AiJobView,
  ApprovalHistoryRow,
  AwaitingNextDateResponse,
  AuthUser,
  CaseDetail,
  CaseFilters,
  CaseHearing,
  CaseHistoryProceedings,
  CaseNote,
  CaseRecord,
  CaseTask,
  ClientDetail,
  ClientRecord,
  DashboardData,
  DaySummary,
  DiaryResponse,
  DocumentExtractionView,
  DocumentMeta,
  DraftView,
  DraftVersion,
  LegalTemplate,
  Page,
  ReferenceData,
  SummaryView,
  TaskFilters,
} from '@/lib/types';

function useSessionScope(): string | null {
  return useSession((state) => (state.user ? `${state.user.id}:${state.user.officeId ?? ''}` : null));
}

export const queryKeys = {
  reference: ['reference'] as const,
  dashboard: ['dashboard'] as const,
  cases: (filters: CaseFilters) => ['cases', filters] as const,
  case: (id: string) => ['case', id] as const,
  caseHistory: (id: string) => ['caseHistory', id] as const,
  diary: (date: string) => ['diary', date] as const,
  pendingUpdates: ['pendingUpdates'] as const,
  awaitingNextDate: ['awaitingNextDate'] as const,
  tasks: (filters: TaskFilters) => ['tasks', filters] as const,
  daySummary: (date: string) => ['daySummary', date] as const,
  clients: (q: string) => ['clients', q] as const,
  client: (id: string) => ['client', id] as const,
  notes: (caseId: string) => ['notes', caseId] as const,
  documents: (caseId: string) => ['documents', caseId] as const,
  users: ['users'] as const,
};

export function useReference() {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['reference', scope] as const,
    queryFn: ({ signal }) => api.get<ReferenceData>('/reference', undefined, signal),
    enabled: Boolean(scope),
    staleTime: 5 * 60_000,
  });
}

export function useDashboard() {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['dashboard', scope] as const,
    queryFn: ({ signal }) => api.get<DashboardData>('/dashboard', undefined, signal),
    enabled: Boolean(scope),
  });
}

export function useCases(filters: CaseFilters) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['cases', scope, filters] as const,
    queryFn: ({ signal }) =>
      api.get<Page<CaseRecord>>(
        '/cases',
        {
          q: filters.q,
          status: filters.status,
          courtId: filters.courtId,
          caseTypeId: filters.caseTypeId,
          stageId: filters.stageId,
          advocateId: filters.advocateId,
          priority: filters.priority,
          page: filters.page ?? 0,
          size: filters.size ?? 20,
        },
        signal,
      ),
    enabled: Boolean(scope),
  });
}

interface CaseDetailApi {
  self: CaseRecord;
  hearings?: (CaseHearing & { status?: string | null })[];
  latestProceedings?: CaseDetail['latestProceedings'];
  tasks?: CaseDetail['tasks'];
  documents?: DocumentMeta[];
  notes?: CaseNote[];
}
export function useCase(id: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['case', scope, id] as const,
    queryFn: async ({ signal }) => {
      const data = await api.get<CaseDetailApi>(`/cases/${id}`, undefined, signal);
      const self = data?.self ?? ({} as CaseRecord);
      return {
        ...self,
        assignedAdvocateName: self.assignedAdvocate ?? self.assignedAdvocateName,
        hearings: (data.hearings ?? []).map((hearing) => ({ ...hearing, hearingStatus: hearing.status })),
        latestProceedings: data.latestProceedings ?? null,
        tasks: data.tasks ?? [],
        documents: data.documents ?? [],
        notes: data.notes ?? [],
      } as CaseDetail;
    },
    enabled: Boolean(scope && id),
  });
}

export function useCaseHistory(id: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['caseHistory', scope, id] as const,
    queryFn: ({ signal }) => api.get<CaseHistoryProceedings[]>(`/cases/${id}/history`, undefined, signal),
    enabled: Boolean(scope && id),
  });
}

export function useDiary(date: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['diary', scope, date] as const,
    queryFn: ({ signal }) => api.get<DiaryResponse>('/diary', { date, groupBy: 'court' }, signal),
    enabled: Boolean(scope && date),
    staleTime: 60_000,
  });
}

export function usePendingUpdates() {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['pendingUpdates', scope] as const,
    queryFn: ({ signal }) => api.get<DiaryResponse>('/diary/pending-updates', undefined, signal),
    enabled: Boolean(scope),
  });
}

export function useAwaitingNextDate() {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['awaitingNextDate', scope] as const,
    queryFn: ({ signal }) =>
      api.get<AwaitingNextDateResponse>('/diary/awaiting-next-date', undefined, signal),
    enabled: Boolean(scope),
  });
}

export function useTasks(filters: TaskFilters) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['tasks', scope, filters] as const,
    queryFn: ({ signal }) =>
      api.get<Page<CaseTask> | CaseTask[]>(
        '/tasks',
        {
          status: filters.status,
          overdue: filters.overdue === undefined ? undefined : String(filters.overdue),
          caseId: filters.caseId,
        },
        signal,
      ),
    enabled: Boolean(scope),
  });
}

export function useDaySummary(date: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['daySummary', scope, date] as const,
    queryFn: ({ signal }) => api.get<DaySummary>('/summary/day', { date }, signal),
    enabled: Boolean(scope && date),
  });
}

export function useClients(q: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['clients', scope, q] as const,
    queryFn: ({ signal }) => api.get<ClientRecord[] | Page<ClientRecord>>('/clients', { q }, signal),
    enabled: Boolean(scope),
  });
}

export function useClient(id: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['client', scope, id] as const,
    queryFn: async ({ signal }) => {
      const data = await api.get<
        { client?: ClientRecord; cases?: ClientDetail['cases'] } | ClientDetail
      >(`/clients/${id}`, undefined, signal);
      if (data && typeof data === 'object' && 'client' in data && data.client) {
        return { ...data.client, cases: data.cases ?? [] } as ClientDetail;
      }
      return data as ClientDetail;
    },
    enabled: Boolean(scope && id),
  });
}

export function useNotes(caseId: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['notes', scope, caseId] as const,
    queryFn: ({ signal }) => api.get<CaseNote[]>(`/cases/${caseId}/notes`, undefined, signal),
    enabled: Boolean(scope && caseId),
  });
}

export function useDocuments(caseId: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['documents', scope, caseId] as const,
    queryFn: ({ signal }) => api.get<DocumentMeta[]>(`/cases/${caseId}/documents`, undefined, signal),
    enabled: Boolean(scope && caseId),
  });
}

export function useUsers() {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['users', scope] as const,
    queryFn: ({ signal }) => api.get<AuthUser[]>('/auth/users', undefined, signal),
    enabled: Boolean(scope),
  });
}

/** Invalidate everything that changes when hearing proceedings or case data change. */
export function useInvalidateCaseData() {
  const qc = useQueryClient();
  return () => {
    void qc.invalidateQueries({ queryKey: ['diary'] });
    void qc.invalidateQueries({ queryKey: queryKeys.dashboard });
    void qc.invalidateQueries({ queryKey: queryKeys.pendingUpdates });
    void qc.invalidateQueries({ queryKey: queryKeys.awaitingNextDate });
    void qc.invalidateQueries({ queryKey: ['cases'] });
    void qc.invalidateQueries({ queryKey: ['case'] });
    void qc.invalidateQueries({ queryKey: ['caseHistory'] });
    void qc.invalidateQueries({ queryKey: ['tasks'] });
    void qc.invalidateQueries({ queryKey: ['daySummary'] });
  };
}

export function useCreateCase() {
  const qc = useQueryClient();
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.post<CaseRecord>('/cases', body),
    onSuccess: () => {
      invalidate();
      void qc.invalidateQueries({ queryKey: ['clients'] });
    },
  });
}

export function useUpdateCase(id: string) {
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.put<CaseRecord>(`/cases/${id}`, body),
    onSuccess: invalidate,
  });
}

export function useUpdateCaseStatus(id: string) {
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: (body: { status: string; remarks?: string }) =>
      api.patch<CaseRecord>(`/cases/${id}/status`, body),
    onSuccess: invalidate,
  });
}

export interface HearingProceedingsBody {
  attendedAdvocateId?: string;
  proceedings?: string;
  courtDirections?: string;
  outcome: string;
  stageId?: string;
  nextHearingDate?: string;
  nextHearingPurposeId?: string;
  documentsRequired?: string;
  filingDeadline?: string;
  followUpActions?: string;
  remarks?: string;
}

export function useRecordProceedings() {
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: ({ hearingId, body }: { hearingId: string; body: HearingProceedingsBody }) =>
      api.post(`/hearings/${hearingId}/proceedings`, body),
    onSuccess: invalidate,
  });
}

export function useCreateTask() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.post<CaseTask>('/tasks', body),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['tasks'] });
      void qc.invalidateQueries({ queryKey: queryKeys.dashboard });
      void qc.invalidateQueries({ queryKey: ['case'] });
    },
  });
}

export function useUpdateTask() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: Record<string, unknown> }) =>
      api.patch<CaseTask>(`/tasks/${id}`, body),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['tasks'] });
      void qc.invalidateQueries({ queryKey: queryKeys.dashboard });
      void qc.invalidateQueries({ queryKey: ['case'] });
    },
  });
}

export function useCreateClient() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.post<ClientRecord>('/clients', body),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['clients'] }),
  });
}

export function useUpdateClient(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.put<ClientRecord>(`/clients/${id}`, body),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['clients'] });
      void qc.invalidateQueries({ queryKey: ['client'] });
      void qc.invalidateQueries({ queryKey: ['cases'] });
      void qc.invalidateQueries({ queryKey: ['case'] });
    },
  });
}

export function useDeleteTask() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.delete(`/tasks/${id}`),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['tasks'] });
      void qc.invalidateQueries({ queryKey: queryKeys.dashboard });
      void qc.invalidateQueries({ queryKey: ['case'] });
    },
  });
}

export function useScheduleHearing(caseId: string) {
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: (body: {
      hearingDate: string;
      hearingPurposeId?: string;
      hearingTime?: string;
      courtHall?: string;
      causeListNo?: string;
    }) => api.post(`/cases/${caseId}/hearings`, body),
    onSuccess: invalidate,
  });
}

export function useRescheduleHearing() {
  const invalidate = useInvalidateCaseData();
  return useMutation({
    mutationFn: ({ hearingId, hearingDate, reason }: { hearingId: string; hearingDate: string; reason?: string }) =>
      api.post(`/hearings/${hearingId}/reschedule`, { hearingDate, reason }),
    onSuccess: invalidate,
  });
}

export function useCreateNote(caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: (note: string) => api.post(`/cases/${caseId}/notes`, { note }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['notes', scope, caseId] }),
  });
}

export function useUploadDocument(caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: ({ formData }: { formData: FormData }) =>
      api.postForm<DocumentMeta>(`/cases/${caseId}/documents`, formData),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['documents', scope, caseId] }),
  });
}

export function useCreateUser() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) => api.post<AuthUser>('/auth/users', body),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.users }),
  });
}

export function useSyncWebAccess() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => api.post<AuthUser>(`/auth/users/${id}/web-access`),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.users }),
  });
}

export function useUpdateUser() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, body }: { id: string; body: Record<string, unknown> }) =>
      api.patch<AuthUser>(`/auth/users/${id}`, body),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.users }),
  });
}

export function useCreateReference(kind: 'courts' | 'case-types' | 'stages' | 'purposes') {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: Record<string, unknown>) =>
      api.post(`/reference/${kind}`, body),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.reference }),
  });
}

// --- AI Drafting, Summarization, Extraction & Exact-Version Approvals ---

export function useExtractDocument(caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: (documentId: string) =>
      api.post<DocumentExtractionView>(`/documents/${documentId}/extract`),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['documents', scope, caseId] }),
  });
}

export function useTemplates(docType?: string, language?: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['templates', scope, docType ?? '', language ?? ''] as const,
    queryFn: ({ signal }) => api.get<LegalTemplate[]>('/templates', { docType, language }, signal),
    enabled: Boolean(scope),
  });
}

export function useAiJobs(caseId: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['aiJobs', scope, caseId] as const,
    queryFn: ({ signal }) => api.get<AiJobView[]>('/ai/jobs', { caseId }, signal),
    enabled: Boolean(scope && caseId),
    refetchInterval: (query) => {
      const items = query.state.data ?? [];
      const active = items.some((j) => j.status === 'QUEUED' || j.status === 'RUNNING' || j.status === 'RETRY_WAIT');
      return active ? 3000 : false;
    },
  });
}

export function useSubmitAiJob(caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: ({ body, idempotencyKey }: { body: Record<string, unknown>; idempotencyKey: string }) =>
      api.post<AiJobView>('/ai/jobs', body, undefined, { 'Idempotency-Key': idempotencyKey }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['aiJobs', scope, caseId] });
      void qc.invalidateQueries({ queryKey: ['drafts', scope, caseId] });
      void qc.invalidateQueries({ queryKey: ['summaries', scope, caseId] });
    },
  });
}

export function useCancelAiJob(caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: (jobId: string) => api.post<AiJobView>(`/ai/jobs/${jobId}/cancel`),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ['aiJobs', scope, caseId] }),
  });
}

export function useDrafts(caseId: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['drafts', scope, caseId] as const,
    queryFn: ({ signal }) => api.get<DraftView[]>('/drafts', { caseId }, signal),
    enabled: Boolean(scope && caseId),
  });
}

export function useDraft(draftId: string | null) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['draft', scope, draftId] as const,
    queryFn: ({ signal }) => api.get<DraftView>(`/drafts/${draftId}`, undefined, signal),
    enabled: Boolean(scope && draftId),
  });
}

export function useDraftVersions(draftId: string | null) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['draftVersions', scope, draftId] as const,
    queryFn: ({ signal }) => api.get<DraftVersion[]>(`/drafts/${draftId}/versions`, undefined, signal),
    enabled: Boolean(scope && draftId),
  });
}

export function useDraftApprovals(draftId: string | null) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['draftApprovals', scope, draftId] as const,
    queryFn: ({ signal }) => api.get<ApprovalHistoryRow[]>(`/drafts/${draftId}/approvals`, undefined, signal),
    enabled: Boolean(scope && draftId),
  });
}

export function useUpdateDraftSection(draftId: string, caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: ({ sectionKey, expectedVersionLock, content, reviewNotes }: {
      sectionKey: string; expectedVersionLock: number; content: string; reviewNotes?: string;
    }) => api.patch<DraftView>(`/drafts/${draftId}/sections/${encodeURIComponent(sectionKey)}`, {
      expectedVersionLock, content, reviewNotes,
    }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['draft', scope, draftId] });
      void qc.invalidateQueries({ queryKey: ['drafts', scope, caseId] });
      void qc.invalidateQueries({ queryKey: ['draftVersions', scope, draftId] });
    },
  });
}

export function useApproveDraft(draftId: string, caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: (expectedVersionLock: number) =>
      api.post<DraftView>(`/drafts/${draftId}/approve`, { expectedVersionLock }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['draft', scope, draftId] });
      void qc.invalidateQueries({ queryKey: ['drafts', scope, caseId] });
      void qc.invalidateQueries({ queryKey: ['draftApprovals', scope, draftId] });
    },
  });
}

export function useSummaries(caseId: string) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['summaries', scope, caseId] as const,
    queryFn: ({ signal }) => api.get<SummaryView[]>('/summaries', { caseId }, signal),
    enabled: Boolean(scope && caseId),
  });
}

export function useSummary(summaryId: string | null) {
  const scope = useSessionScope();
  return useQuery({
    queryKey: ['summary', scope, summaryId] as const,
    queryFn: ({ signal }) => api.get<SummaryView>(`/summaries/${summaryId}`, undefined, signal),
    enabled: Boolean(scope && summaryId),
  });
}

export function useApproveSummary(summaryId: string, caseId: string) {
  const qc = useQueryClient();
  const scope = useSessionScope();
  return useMutation({
    mutationFn: (expectedVersionLock: number) =>
      api.post<SummaryView>(`/summaries/${summaryId}/approve`, { expectedVersionLock }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ['summary', scope, summaryId] });
      void qc.invalidateQueries({ queryKey: ['summaries', scope, caseId] });
    },
  });
}
