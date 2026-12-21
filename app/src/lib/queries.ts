import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import { api } from '@/lib/api';
import type {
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
  DocumentMeta,
  Page,
  ReferenceData,
  TaskFilters,
} from '@/lib/types';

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
  return useQuery({
    queryKey: queryKeys.reference,
    queryFn: () => api.get<ReferenceData>('/reference'),
    staleTime: 5 * 60_000,
  });
}

export function useDashboard() {
  return useQuery({
    queryKey: queryKeys.dashboard,
    queryFn: () => api.get<DashboardData>('/dashboard'),
  });
}

export function useCases(filters: CaseFilters) {
  return useQuery({
    queryKey: queryKeys.cases(filters),
    queryFn: () =>
      api.get<Page<CaseRecord>>('/cases', {
        q: filters.q,
        status: filters.status,
        courtId: filters.courtId,
        caseTypeId: filters.caseTypeId,
        stageId: filters.stageId,
        advocateId: filters.advocateId,
        priority: filters.priority,
        page: filters.page ?? 0,
        size: filters.size ?? 20,
      }),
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
  return useQuery({
    queryKey: queryKeys.case(id),
    queryFn: async () => {
      const data = await api.get<CaseDetailApi>(`/cases/${id}`);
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
    enabled: Boolean(id),
  });
}

export function useCaseHistory(id: string) {
  return useQuery({
    queryKey: queryKeys.caseHistory(id),
    queryFn: () => api.get<CaseHistoryProceedings[]>(`/cases/${id}/history`),
    enabled: Boolean(id),
  });
}

export function useDiary(date: string) {
  return useQuery({
    queryKey: queryKeys.diary(date),
    queryFn: () => api.get<DiaryResponse>('/diary', { date, groupBy: 'court' }),
    enabled: Boolean(date),
    staleTime: 60_000,
  });
}

export function usePendingUpdates() {
  return useQuery({
    queryKey: queryKeys.pendingUpdates,
    queryFn: () => api.get<DiaryResponse>('/diary/pending-updates'),
  });
}

export function useAwaitingNextDate() {
  return useQuery({
    queryKey: queryKeys.awaitingNextDate,
    queryFn: () => api.get<AwaitingNextDateResponse>('/diary/awaiting-next-date'),
  });
}

export function useTasks(filters: TaskFilters) {
  return useQuery({
    queryKey: queryKeys.tasks(filters),
    queryFn: () =>
      api.get<Page<CaseTask> | CaseTask[]>('/tasks', {
        status: filters.status,
        overdue: filters.overdue === undefined ? undefined : String(filters.overdue),
        caseId: filters.caseId,
      }),
  });
}

export function useDaySummary(date: string) {
  return useQuery({
    queryKey: queryKeys.daySummary(date),
    queryFn: () => api.get<DaySummary>('/summary/day', { date }),
    enabled: Boolean(date),
  });
}

export function useClients(q: string) {
  return useQuery({
    queryKey: queryKeys.clients(q),
    queryFn: () => api.get<ClientRecord[] | Page<ClientRecord>>('/clients', { q }),
  });
}

export function useClient(id: string) {
  return useQuery({
    queryKey: queryKeys.client(id),
    queryFn: async () => {
      const data = await api.get<
        { client?: ClientRecord; cases?: ClientDetail['cases'] } | ClientDetail
      >(`/clients/${id}`);
      if (data && typeof data === 'object' && 'client' in data && data.client) {
        return { ...data.client, cases: data.cases ?? [] } as ClientDetail;
      }
      return data as ClientDetail;
    },
    enabled: Boolean(id),
  });
}

export function useNotes(caseId: string) {
  return useQuery({
    queryKey: queryKeys.notes(caseId),
    queryFn: () => api.get<CaseNote[]>(`/cases/${caseId}/notes`),
    enabled: Boolean(caseId),
  });
}

export function useDocuments(caseId: string) {
  return useQuery({
    queryKey: queryKeys.documents(caseId),
    queryFn: () => api.get<DocumentMeta[]>(`/cases/${caseId}/documents`),
    enabled: Boolean(caseId),
  });
}

export function useUsers() {
  return useQuery({
    queryKey: queryKeys.users,
    queryFn: () => api.get<AuthUser[]>('/auth/users'),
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

export function useCreateNote(caseId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (note: string) => api.post(`/cases/${caseId}/notes`, { note }),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.notes(caseId) }),
  });
}

export function useUploadDocument(caseId: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ formData }: { formData: FormData }) =>
      api.postForm<DocumentMeta>(`/cases/${caseId}/documents`, formData),
    onSuccess: () => void qc.invalidateQueries({ queryKey: queryKeys.documents(caseId) }),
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
