/**
 * Platform-independent domain types for VakeelDesk public landing page and demonstrations.
 * Contains zero DOM or browser globals so modules import cleanly into Expo / React Native.
 */

export type MatterId = 'cs412' | 'arb118' | 'wp894';
export type DossierTabKey = 'overview' | 'hearings' | 'filings';
export type ShowcaseTabKey = 'dashboard' | 'cases' | 'clients' | 'hearings' | 'documents';
export type OfficeSizeOption = '' | 'solo' | '2-5' | '6-20' | '21+';
export type ModalTopicKey = 'login' | 'privacy' | 'terms' | 'support';
export type HearingFilterKey = 'all' | 'upcoming' | 'morning-note';

export interface MatterFiling {
  index: string;
  title: string;
  category: string;
  status: string;
}

export interface MatterRecord {
  id: MatterId;
  shortTitle: string;
  listLabel: string;
  courtShort: string;
  dateBadge: string;
  isUrgent: boolean;
  court: string;
  title: string;
  stage: string;
  caseNumber: string;
  nextHearing: string;
  clientSummary: string;
  opposingCounsel: string;
  taskTitle: string;
  taskDueLabel: string;
  latestLogDate: string;
  latestLogText: string;
  hearingNextTitle: string;
  hearingNextDate: string;
  hearingPrevTitle: string;
  hearingPrevDate: string;
  filings: MatterFiling[];
}

export interface PracticeFeatureModule {
  id: string;
  shortLabel: string;
  num: string;
  category: string;
  status: string;
  title: string;
  desc: string;
  capabilities: string[];
  metaFields: string;
}

export interface ShowcaseRow {
  primary: string;
  status: string;
  detail: string;
  highlight?: boolean;
}

export interface ShowcaseTabContent {
  key: ShowcaseTabKey;
  tabLabel: string;
  eyebrow: string;
  title: string;
  desc: string;
  bullets: string[];
  rows: ShowcaseRow[];
}

export interface HearingWorkflowItem {
  id: string;
  date: string;
  time: string;
  courtroom: string;
  caseNumber: string;
  parties: string;
  purpose: string;
  counsel: string;
  clerkNote: string;
  statusLabel: 'Upcoming' | 'Same-Morning Note' | 'Logged';
  defaultPrepared: boolean;
  isUpcoming: boolean;
  hasMorningNote: boolean;
}

export interface WalkthroughStep {
  index: number;
  code: string;
  eyebrow: string;
  badge: string;
  title: string;
  desc: string;
  fieldOneLabel: string;
  fieldOneValue: string;
  fieldTwoLabel: string;
  fieldTwoValue: string;
}

export interface ComparisonRow {
  number: string;
  manualTitle: string;
  manualDesc: string;
  digitalTitle: string;
  digitalDesc: string;
}

export interface PracticeScaleItem {
  category: string;
  sizeLabel: string;
  title: string;
  desc: string;
  points: string[];
  featured?: boolean;
}

export interface FaqEntry {
  id: string;
  question: string;
  answer: string;
}

export interface DemoRequestPayload {
  fullName: string;
  email: string;
  firmName?: string;
  officeSize?: Exclude<OfficeSizeOption, ''>;
  phone?: string;
  additionalRequirements?: string;
  submittedAt: string;
}

export interface DemoRequestErrors {
  fullName?: string;
  email?: string;
  phone?: string;
}

export interface DemoRequestResult {
  ok: boolean;
  simulated?: boolean;
  statusCode?: number;
  errorKind?: 'validation' | 'duplicate' | 'rate-limit' | 'unavailable' | 'network' | 'unknown';
  message: string;
}
