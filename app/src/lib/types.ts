export type Role = 'ADMIN' | 'ADVOCATE' | 'ASSISTANT';

export type CaseStatus = 'ACTIVE' | 'STAYED' | 'RESERVED' | 'DISPOSED' | 'CLOSED';

export type HearingStatus = 'SCHEDULED' | 'COMPLETED' | 'NOT_CONDUCTED' | 'CANCELLED';

export type Outcome =
  | 'ADJOURNED'
  | 'EVIDENCE_RECORDED'
  | 'ARGUMENTS_HEARD'
  | 'NOTICE_ISSUED'
  | 'COUNTER_TO_BE_FILED'
  | 'ORDERS_RESERVED'
  | 'JUDGMENT_PRONOUNCED'
  | 'DISPOSED'
  | 'NEXT_DATE_AWAITED'
  | 'NOT_CONDUCTED';

export type TaskStatus = 'OPEN' | 'IN_PROGRESS' | 'DONE' | 'CANCELLED';

export type TaskPriority = 'NORMAL' | 'HIGH' | 'URGENT';

export type CasePriority = 'NORMAL' | 'HIGH' | 'URGENT';

export interface AuthUser {
  webAccess?: 'GRANTED' | 'REVOKED' | 'PENDING' | 'UNAVAILABLE' | 'MANUAL' | null;
  id: string;
  fullName: string;
  email: string;
  role: Role;
  active?: boolean;
}

export interface LoginResponse {
  token: string;
  user: AuthUser;
}

export interface RefItem {
  id: string;
  name: string;
}

export interface CourtRef extends RefItem {
  location?: string | null;
}

export interface AdvocateRef {
  id: string;
  fullName: string;
}

export interface ReferenceData {
  caseTypes: RefItem[];
  courts: CourtRef[];
  stages: RefItem[];
  purposes: RefItem[];
  advocates: AdvocateRef[];
}

export interface ClientRecord {
  id: string;
  fullName: string;
  mobile?: string | null;
  email?: string | null;
  address?: string | null;
  notes?: string | null;
}

export interface ClientCaseSummary {
  id: string;
  internalRef?: string;
  caseNumber: string;
  title?: string;
  status?: CaseStatus;
}

export interface ClientDetail extends ClientRecord {
  cases?: ClientCaseSummary[];
}

/** Case rows returned by list/detail endpoints; the backend returns the stored case. */
export interface CaseRecord {
  id: string;
  internalRef?: string;
  caseNumber: string;
  caseYear?: number | string | null;
  cnrNumber?: string | null;
  caseTypeId?: string | null;
  caseTypeName?: string | null;
  title?: string | null;
  courtId?: string | null;
  courtName?: string | null;
  courtHall?: string | null;
  judgeName?: string | null;
  clientId?: string | null;
  clientName?: string | null;
  clientMobile?: string | null;
  representingParty?: string | null;
  oppositeParty?: string | null;
  oppositeAdvocate?: string | null;
  filingDate?: string | null;
  registrationDate?: string | null;
  stageId?: string | null;
  stageName?: string | null;
  assignedAdvocateId?: string | null;
  assignedAdvocate?: string | null;
  assignedAdvocateName?: string | null;
  priority?: CasePriority | string | null;
  remarks?: string | null;
  status?: CaseStatus | string;
  previousHearingDate?: string | null;
  nextHearingDate?: string | null;
  filingDeadline?: string | null;
  createdAt?: string | null;
  updatedAt?: string | null;
}

export interface CaseHistoryProceedings {
  hearingId?: string;
  hearingDate?: string | null;
  outcome?: Outcome | string | null;
  stageName?: string | null;
  proceedings?: string | null;
  nextHearingDate?: string | null;
  recordedAt?: string | null;
  recordedByName?: string | null;
  remarks?: string | null;
}

export interface CaseTask {
  id: string;
  caseId?: string | null;
  caseNumber?: string | null;
  title: string;
  assignedToId?: string | null;
  assignedToName?: string | null;
  dueDate?: string | null;
  priority?: TaskPriority | string | null;
  status?: TaskStatus | string | null;
  completionRemarks?: string | null;
}

export interface DocumentMeta {
  id: string;
  caseId?: string;
  docType?: string | null;
  fileName?: string | null;
  contentType?: string | null;
  sizeBytes?: number | null;
  uploadedAt?: string | null;
}

export interface CaseNote {
  id?: string;
  note: string;
  createdAt?: string | null;
}

export interface CaseHearing {
  id: string;
  hearingDate: string;
  hearingStatus?: HearingStatus | string | null;
  purposeName?: string | null;
  hearingTime?: string | null;
  courtHall?: string | null;
  causeListNo?: string | null;
}

export interface CaseDetail extends CaseRecord {
  hearings?: CaseHearing[];
  latestProceedings?: CaseHistoryProceedings | null;
  tasks?: CaseTask[];
  documents?: DocumentMeta[];
  notes?: CaseNote[];
}

export interface DiaryItem {
  hearingId: string;
  caseId: string;
  internalRef?: string;
  caseNumber: string;
  title?: string | null;
  courtName?: string | null;
  courtHall?: string | null;
  hearingTime?: string | null;
  causeListNo?: string | null;
  clientName?: string | null;
  clientMobile?: string | null;
  stageName?: string | null;
  purposeName?: string | null;
  assignedAdvocate?: string | null;
  previousRemarks?: string | null;
  hearingStatus?: HearingStatus | string | null;
  updated?: boolean;
}

export interface DiaryGroup {
  key: string;
  count: number;
}

export interface DiaryResponse {
  date?: string;
  items: DiaryItem[];
  groups?: DiaryGroup[];
}

export interface AwaitingNextDateItem {
  caseId: string;
  internalRef?: string;
  caseNumber: string;
  title?: string | null;
  courtName?: string | null;
  lastHearingDate?: string | null;
  lastOutcome?: string | null;
  stageName?: string | null;
  clientName?: string | null;
}

export interface AwaitingNextDateResponse {
  items: AwaitingNextDateItem[];
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
}

export interface DashboardData {
  activeCases: number;
  todaysHearings: number;
  tomorrowsHearings: number;
  weekHearings: number;
  updatedToday: number;
  pendingUpdates: number;
  awaitingNextDate: number;
  upcomingFilingDeadlines: number;
  overdueTasks: number;
  disposedThisMonth: number;
  courtWiseToday?: { court: string; count: number }[];
  advocateWorkload?: { advocate: string; activeCases: number; upcomingHearings: number }[];
}

export interface DaySummaryRow {
  caseNumber?: string | null;
  court?: string | null;
  client?: string | null;
  outcome?: string | null;
  nextHearingDate?: string | null;
  nextPurpose?: string | null;
  remarks?: string | null;
}

export interface DaySummary {
  totals: {
    scheduled: number;
    attended: number;
    notConducted: number;
    updated: number;
    adjourned: number;
    disposed: number;
    nextDatesAssigned: number;
    awaitingNextDate: number;
    pendingUpdates: number;
  };
  rows: DaySummaryRow[];
}

export interface CaseFilters {
  q?: string;
  status?: string;
  courtId?: string;
  caseTypeId?: string;
  stageId?: string;
  advocateId?: string;
  priority?: string;
  page?: number;
  size?: number;
}

export interface TaskFilters {
  status?: string;
  overdue?: boolean;
  caseId?: string;
}

export const OUTCOME_OPTIONS: { value: Outcome; label: string }[] = [
  { value: 'ADJOURNED', label: 'Adjourned' },
  { value: 'EVIDENCE_RECORDED', label: 'Evidence recorded' },
  { value: 'ARGUMENTS_HEARD', label: 'Arguments heard' },
  { value: 'NOTICE_ISSUED', label: 'Notice issued' },
  { value: 'COUNTER_TO_BE_FILED', label: 'Counter to be filed' },
  { value: 'ORDERS_RESERVED', label: 'Orders reserved' },
  { value: 'JUDGMENT_PRONOUNCED', label: 'Judgment pronounced' },
  { value: 'DISPOSED', label: 'Disposed' },
  { value: 'NEXT_DATE_AWAITED', label: 'Next date awaited' },
  { value: 'NOT_CONDUCTED', label: 'Hearing not conducted' },
];

export const CASE_STATUS_OPTIONS: { value: CaseStatus; label: string }[] = [
  { value: 'ACTIVE', label: 'Active' },
  { value: 'STAYED', label: 'Stayed' },
  { value: 'RESERVED', label: 'Reserved' },
  { value: 'DISPOSED', label: 'Disposed' },
  { value: 'CLOSED', label: 'Closed' },
];
export const TASK_STATUS_OPTIONS: { value: TaskStatus; label: string }[] = [
  { value: 'OPEN', label: 'Open' },
  { value: 'IN_PROGRESS', label: 'In progress' },
  { value: 'DONE', label: 'Done' },
  { value: 'CANCELLED', label: 'Cancelled' },
];
export const TASK_PRIORITY_OPTIONS: { value: TaskPriority; label: string }[] = [
  { value: 'NORMAL', label: 'Normal' },
  { value: 'HIGH', label: 'High' },
  { value: 'URGENT', label: 'Urgent' },
];
export const CASE_PRIORITY_OPTIONS: { value: CasePriority; label: string }[] = [
  { value: 'NORMAL', label: 'Normal' },
  { value: 'HIGH', label: 'High' },
  { value: 'URGENT', label: 'Urgent' },
];
