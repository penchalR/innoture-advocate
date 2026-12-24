import type {
  ComparisonRow,
  FaqEntry,
  HearingWorkflowItem,
  MatterId,
  MatterRecord,
  ModalTopicKey,
  PracticeFeatureModule,
  PracticeScaleItem,
  ShowcaseTabContent,
  ShowcaseTabKey,
  WalkthroughStep,
} from './types';

/**
 * Fictional public demonstration fixtures for VakeelDesk.
 * Contains ZERO confidential or real client records.
 */

export const BRAND_INFO = {
  productName: 'VakeelDesk',
  companyName: 'Innoture',
  category: 'Legal Practice Management Software',
  description: 'Advocate Management System',
} as const;

export const DEMO_MATTERS: Record<MatterId, MatterRecord> = {
  cs412: {
    id: 'cs412',
    shortTitle: 'Mehta Textiles v. Apex Logistics',
    listLabel: 'Hon’ble High Court · Courtroom 06',
    courtShort: 'High Court · 06',
    dateBadge: '14 Jan',
    isUrgent: true,
    court: "Hon'ble High Court · Courtroom 06",
    title: 'Mehta Textiles Pvt. Ltd. v. Apex Logistics',
    stage: 'Arguments',
    caseNumber: 'CS (Comm) 412/2026',
    nextHearing: '14 Jan 2027 · 10:30 AM',
    clientSummary: 'R. Mehta · 14 Filings',
    opposingCounsel: 'M/s Verma & Co.',
    taskTitle: 'Verify certified copy of Reply Affidavit (Folio 48–72)',
    taskDueLabel: 'Due Today',
    latestLogDate: '18 Dec 2026',
    latestLogText: 'Rejoinder filed & served on opposing counsel; posted for arguments on interim relief.',
    hearingNextTitle: 'Final Arguments on Interim Relief',
    hearingNextDate: '14 Jan 2027',
    hearingPrevTitle: 'Rejoinder taken on record; matter posted for arguments',
    hearingPrevDate: '18 Dec 2026',
    filings: [
      { index: '01', title: 'Plaint & Commercial Affidavit (Folio 01–47)', category: 'Pleading', status: 'Indexed' },
      { index: '02', title: 'Reply Affidavit & Annexures (Folio 48–72)', category: 'Pleading', status: 'Verified' },
      { index: '03', title: 'Vakalatnama & Board Resolution', category: 'Authorization', status: 'On Record' },
    ],
  },
  arb118: {
    id: 'arb118',
    shortTitle: 'Narmada Infra v. State Corp.',
    listLabel: 'Commercial Division · Pleadings',
    courtShort: 'Commercial Div.',
    dateBadge: '21 Jan 2027',
    isUrgent: false,
    court: 'Commercial Division · Bench II',
    title: 'Narmada Infra Ltd. v. State Infrastructure Corp.',
    stage: 'Pleadings',
    caseNumber: 'ARB. P. 118/2026',
    nextHearing: '21 Jan 2027 · 02:15 PM',
    clientSummary: 'V. Deshmukh · 9 Filings',
    opposingCounsel: 'Standing Counsel Office',
    taskTitle: 'Compile Section 11 arbitration clause & notice annexures',
    taskDueLabel: '18 Jan',
    latestLogDate: '12 Dec 2026',
    latestLogText: 'Notice issued to respondent counsel; pleadings due before next listing.',
    hearingNextTitle: 'Completion of Pleadings & Arbitrator Appointment',
    hearingNextDate: '21 Jan 2027',
    hearingPrevTitle: 'Notice issued to respondent counsel',
    hearingPrevDate: '12 Dec 2026',
    filings: [
      { index: '01', title: 'Section 11 Petition & Arbitration Agreement', category: 'Petition', status: 'Indexed' },
      { index: '02', title: 'Invocation Notice & Postal Receipts', category: 'Notice', status: 'Verified' },
      { index: '03', title: 'Authorization & Vakalatnama', category: 'Authorization', status: 'On Record' },
    ],
  },
  wp894: {
    id: 'wp894',
    shortTitle: 'K. Subramanian v. Revenue Dept.',
    listLabel: 'Principal Bench · Evidence',
    courtShort: 'Principal Bench',
    dateBadge: '03 Feb 2027',
    isUrgent: false,
    court: 'Principal Bench · Courtroom 02',
    title: 'K. Subramanian v. State Revenue Department',
    stage: 'Evidence',
    caseNumber: 'WP (C) 894/2026',
    nextHearing: '03 Feb 2027 · 11:00 AM',
    clientSummary: 'K. Subramanian · 22 Filings',
    opposingCounsel: 'Government Pleader',
    taskTitle: 'Index certified assessment order & written submissions',
    taskDueLabel: '28 Jan',
    latestLogDate: '04 Dec 2026',
    latestLogText: 'Counter-affidavit received & logged under case record.',
    hearingNextTitle: 'Admission & Consideration of Stay Application',
    hearingNextDate: '03 Feb 2027',
    hearingPrevTitle: 'Counter-affidavit received & logged',
    hearingPrevDate: '04 Dec 2026',
    filings: [
      { index: '01', title: 'Writ Petition & Impugned Order Copy', category: 'Petition', status: 'Indexed' },
      { index: '02', title: 'Respondent Counter-Affidavit', category: 'Pleading', status: 'Verified' },
      { index: '03', title: 'Written Submissions & Case Citations', category: 'Submissions', status: 'Draft' },
    ],
  },
};

export const DEMO_MATTER_ORDER: MatterId[] = ['cs412', 'arb118', 'wp894'];

export const INITIAL_HEARING_WORKFLOW: HearingWorkflowItem[] = [
  {
    id: 'hrg-1',
    date: '14 Jan 2027',
    time: '10:30 AM',
    courtroom: 'Court 04',
    caseNumber: 'CS (Comm) 418 / 2026',
    parties: 'Mehta Textiles Pvt. Ltd. v. Apex Logistics',
    purpose: 'Final Arguments on Interim Relief',
    counsel: 'Adv. R. Deshmukh',
    clerkNote: 'Brief, reply affidavit & citations ready for bench',
    statusLabel: 'Upcoming',
    defaultPrepared: true,
    isUpcoming: true,
    hasMorningNote: false,
  },
  {
    id: 'hrg-2',
    date: '14 Jan 2027',
    time: '11:15 AM',
    courtroom: 'Court 09',
    caseNumber: 'WP (C) 1092 / 2026',
    parties: 'S. Kulkarni v. Municipal Authority',
    purpose: 'Notice Returnable',
    counsel: 'Junior Counsel',
    clerkNote: 'Same-morning bench listing noted manually for coordination',
    statusLabel: 'Same-Morning Note',
    defaultPrepared: false,
    isUpcoming: true,
    hasMorningNote: true,
  },
  {
    id: 'hrg-3',
    date: '18 Dec 2026',
    time: '02:30 PM',
    courtroom: 'Court 04',
    caseNumber: 'CS (Comm) 418 / 2026',
    parties: 'Mehta Textiles Pvt. Ltd. v. Apex Logistics',
    purpose: 'Rejoinder Taken on Record',
    counsel: 'Adv. R. Deshmukh',
    clerkNote: 'Outcome logged · Next date recorded as 14 Jan 2027',
    statusLabel: 'Logged',
    defaultPrepared: true,
    isUpcoming: false,
    hasMorningNote: false,
  },
  {
    id: 'hrg-4',
    date: '04 Nov 2026',
    time: '11:00 AM',
    courtroom: 'Court 04',
    caseNumber: 'CS (Comm) 418 / 2026',
    parties: 'Mehta Textiles Pvt. Ltd. v. Apex Logistics',
    purpose: 'Plaint Admitted & Notice Issued',
    counsel: 'Chamber Clerk',
    clerkNote: 'Service tracking assigned to chamber clerk',
    statusLabel: 'Logged',
    defaultPrepared: true,
    isUpcoming: false,
    hasMorningNote: false,
  },
];

export const COMPARISON_ROWS: ComparisonRow[] = [
  {
    number: '01',
    manualTitle: 'Searching physical case registers',
    manualDesc: 'Flipping through bound ledgers and index books to verify party names, court numbers, or current matter status.',
    digitalTitle: 'Organized digital case records',
    digitalDesc: 'Each matter is indexed by case number, court, parties, and stage so advocates and clerks locate records cleanly.',
  },
  {
    number: '02',
    manualTitle: 'Tracking dates across notebooks',
    manualDesc: 'Maintaining separate desk diaries and handwritten margin notes across multiple courts and counsel.',
    digitalTitle: 'Centralized hearing schedules',
    digitalDesc: 'Upcoming court dates, courtroom details, and chronological appearance histories stay unified in one daily schedule.',
  },
  {
    number: '03',
    manualTitle: 'Searching through document folders',
    manualDesc: 'Sorting through physical bundles and nested local folders to pull pleadings, orders, or notices before court.',
    digitalTitle: 'Case-linked document organization',
    digitalDesc: 'Pleadings, interim orders, and annexures are categorized and attached directly to their parent case record.',
  },
  {
    number: '04',
    manualTitle: 'Verbal task coordination',
    manualDesc: 'Passing filing deadlines, drafting follow-ups, and clerk instructions through informal calls or corridor reminders.',
    digitalTitle: 'Structured task assignment',
    digitalDesc: 'Chamber responsibilities are recorded with clear due dates, matter context, and visible completion status.',
  },
  {
    number: '05',
    manualTitle: 'Scattered office information',
    manualDesc: 'Client notes, case updates, and filing statuses held separately across individual desks and personal devices.',
    digitalTitle: 'Shared office workspace with controlled access',
    digitalDesc: 'Advocates and clerks collaborate from one chamber workspace with role-based permissions where configured.',
  },
];

export const FEATURE_MODULES: PracticeFeatureModule[] = [
  {
    id: '01',
    shortLabel: 'Case Management',
    num: 'Module 01 · Core Ledger',
    category: 'Core Ledger',
    status: 'Indexed',
    title: 'Case Management',
    desc: 'Maintain a complete, structured record for every matter from initial filing through final disposal.',
    capabilities: [
      'Create and organize cases systematically',
      'Track case numbers, court names, and bench details',
      'Monitor current case status and stage progression',
      'Maintain chronological case history and counsel notes',
    ],
    metaFields: 'Case No · Court Name · Stage · Opposing Counsel',
  },
  {
    id: '02',
    shortLabel: 'Hearing & Calendar Management',
    num: 'Module 02 · Docket Schedule',
    category: 'Docket',
    status: 'Chronological',
    title: 'Hearing & Calendar Management',
    desc: 'Keep daily court appearances and critical dates visible across your entire practice.',
    capabilities: [
      'View upcoming hearings by day, week, or court',
      'Manage court schedules and adjournment updates',
      'Track important filing and limitation dates',
      'Configure reminders where supported in deployment',
    ],
    metaFields: 'Next Hearing Tracker · Court-Wise View',
  },
  {
    id: '03',
    shortLabel: 'Client Management',
    num: 'Module 03 · Directory',
    category: 'Directory',
    status: 'Client-Linked',
    title: 'Client Management',
    desc: 'Organize individual and corporate client profiles with complete matter context.',
    capabilities: [
      'Structured client profiles & contact information',
      'View associated cases linked to each client',
      'Maintain a chronological log of client interactions',
    ],
    metaFields: 'Client-to-Case Linking',
  },
  {
    id: '04',
    shortLabel: 'Document Management',
    num: 'Module 04 · Records',
    category: 'Repository',
    status: 'Categorized',
    title: 'Document Management',
    desc: 'Keep pleadings, orders, vakalatnamas, and evidence cleanly filed under each matter.',
    capabilities: [
      'Upload and categorize legal documents',
      'Associate files directly with case records',
      'Search, retrieve, and manage document access where configured',
    ],
    metaFields: 'Case-Indexed Repository',
  },
  {
    id: '05',
    shortLabel: 'Task & Deadline Management',
    num: 'Module 05 · Follow-Ups',
    category: 'Follow-Ups',
    status: 'Accountable',
    title: 'Task & Deadline Management',
    desc: 'Ensure drafting, filing, and clerk follow-ups are tracked before every hearing date.',
    capabilities: [
      'Create case-linked tasks and follow-ups',
      'Set clear priorities and due dates',
      'Track pending versus completed office work',
    ],
    metaFields: 'Chamber Accountability',
  },
  {
    id: '06',
    shortLabel: 'Dashboard & Overview',
    num: 'Module 06 · Overview',
    category: 'Visibility',
    status: 'Unified',
    title: 'Dashboard & Overview',
    desc: 'Monitor active and closed cases, upcoming hearings, and pending tasks from one clear summary view.',
    capabilities: [
      'Summary count of active and disposed matters',
      'Upcoming court appearances in chronological sequence',
      'Pending chamber tasks and recent case updates',
    ],
    metaFields: 'Practice Visibility',
  },
  {
    id: '07',
    shortLabel: 'Search & Filtering',
    num: 'Module 07 · Retrieval',
    category: 'Retrieval',
    status: 'Filtered',
    title: 'Search & Filtering',
    desc: 'Locate cases, clients, and documents using case number, court name, status, or keyword filters.',
    capabilities: [
      'Search across case numbers, parties, and courts',
      'Filter by procedural stage or assigned advocate',
      'Retrieve details without opening physical bundles',
    ],
    metaFields: 'Structured Retrieval',
  },
  {
    id: '08',
    shortLabel: 'Team & Role Coordination',
    num: 'Module 08 · Permissions',
    category: 'Permissions',
    status: 'Role-Scoped',
    title: 'Team & Role Coordination',
    desc: 'Assign matters, coordinate legal assistants and junior advocates, and configure role access where supported.',
    capabilities: [
      'Scoped visibility for senior counsel, juniors, and assistants',
      'Clear task delegation and completion tracking',
      'Centralized chamber oversight',
    ],
    metaFields: 'Structured Permissions',
  },
];

export const SHOWCASE_TABS: ShowcaseTabKey[] = ['dashboard', 'cases', 'clients', 'hearings', 'documents'];

export const SHOWCASE_DATA: Record<ShowcaseTabKey, ShowcaseTabContent> = {
  dashboard: {
    key: 'dashboard',
    tabLabel: '01. Dashboard',
    eyebrow: 'Module 01 · Central Overview',
    title: 'Unified Daily Practice Dashboard',
    desc: 'Start each morning with clarity over active cases, scheduled court hearings, and pending chamber tasks—without digging through separate registers.',
    bullets: [
      'At-a-glance count of active and disposed matters',
      'Chronological list of upcoming court appearances',
      'Pending filing and client follow-up task queue',
    ],
    rows: [
      {
        primary: 'CS (Comm) 412/2026 — Mehta Textiles v. Apex Logistics',
        status: 'Arguments',
        detail: "Hon'ble High Court · Next Hearing: 14 Jan 2027 · Task: Verify Reply Affidavit",
        highlight: true,
      },
      {
        primary: 'Arb. P. 118/2026 — Narmada Infra v. State Corp.',
        status: 'Pleadings',
        detail: 'Commercial Division · Next Hearing: 21 Jan 2027 · 9 Indexed Filings',
      },
      {
        primary: 'WP (C) 894/2026 — K. Subramanian v. Revenue Dept.',
        status: 'Evidence',
        detail: 'Principal Bench · Next Hearing: 03 Feb 2027 · Counter-affidavit logged',
      },
    ],
  },
  cases: {
    key: 'cases',
    tabLabel: '02. Cases',
    eyebrow: 'Module 02 · Matter Ledger',
    title: 'Structured Case Management',
    desc: 'Maintain complete case profiles with case number, court name, parties, status, chronological history, and internal advocate notes.',
    bullets: [
      'Filter matters by court name, case status, or assigned advocate',
      'Record hearing outcomes and stage transitions chronologically',
      'Keep case notes, linked clients, and filings together',
    ],
    rows: [
      {
        primary: 'Case Profile: CS (Comm) 412/2026',
        status: 'Active',
        detail: "Court: Hon'ble High Court · Opposing Counsel: M/s Verma & Co.",
        highlight: true,
      },
      {
        primary: 'Chronological Stage Log',
        status: 'Updated',
        detail: '18 Dec 2026: Rejoinder taken on record; posted for interim arguments',
      },
    ],
  },
  clients: {
    key: 'clients',
    tabLabel: '03. Clients',
    eyebrow: 'Module 03 · Client Directory',
    title: 'Organized Client Records',
    desc: 'View every individual or corporate client alongside their contact information, associated cases, and documented communication history.',
    bullets: [
      'Centralized contact records for clients and authorized representatives',
      'Visibility into active and past matters per client',
      'Structured log of client meetings and document handoffs',
    ],
    rows: [
      {
        primary: 'Mehta Textiles Pvt. Ltd. (Rep: R. Mehta)',
        status: 'Corporate',
        detail: '3 Active Matters · Last Briefing: 17 Dec 2026 · Vakalatnama On Record',
        highlight: true,
      },
      {
        primary: 'K. Subramanian',
        status: 'Individual',
        detail: '1 Active Writ Matter · Assessment Appeal & Stay Application',
      },
    ],
  },
  hearings: {
    key: 'hearings',
    tabLabel: '04. Hearings',
    eyebrow: 'Module 04 · Court Calendar',
    title: 'Hearing & Date Schedules',
    desc: 'View upcoming court appearances in chronological order, prepare required briefs in advance, and update next hearing dates after court.',
    bullets: [
      'Chronological list of upcoming hearing dates',
      'Courtroom, bench, and purpose of hearing visible at a glance',
      'Linked preparation tasks before every scheduled appearance',
    ],
    rows: [
      {
        primary: '14 Jan 2027 · 10:30 AM — CS (Comm) 412/2026',
        status: 'Next Day',
        detail: 'Courtroom 06 · Purpose: Final Arguments on Interim Relief',
        highlight: true,
      },
      {
        primary: '21 Jan 2027 · 02:15 PM — Arb. P. 118/2026',
        status: 'Scheduled',
        detail: 'Commercial Division · Purpose: Completion of Pleadings',
      },
    ],
  },
  documents: {
    key: 'documents',
    tabLabel: '05. Documents',
    eyebrow: 'Module 05 · Document Repository',
    title: 'Case-Linked Document Organization',
    desc: 'Store pleadings, interim orders, vakalatnamas, and supporting exhibits directly inside each matter record for structured retrieval.',
    bullets: [
      'Categorize files by pleading, order, notice, or correspondence',
      'Filter and retrieve documents by case number or file title',
      'Manage document access across team roles where configured',
    ],
    rows: [
      {
        primary: 'Reply_Affidavit_Folio_48_72.pdf',
        status: 'Verified',
        detail: 'Linked to CS (Comm) 412/2026 · Category: Pleading',
        highlight: true,
      },
      {
        primary: 'Interim_Order_18Dec2026.pdf',
        status: 'Indexed',
        detail: 'Linked to CS (Comm) 412/2026 · Category: Court Order',
      },
    ],
  },
};

export const WALKTHROUGH_STEPS: WalkthroughStep[] = [
  {
    index: 0,
    code: '01 · Chamber Entry',
    eyebrow: 'Step 01 · Chamber Entry',
    badge: 'Authenticated',
    title: 'Access your workspace.',
    desc: "Sign in securely to your chamber's dedicated practice environment using your authorized credentials.",
    fieldOneLabel: 'Integration Route',
    fieldOneValue: 'Configured Expo Router Login',
    fieldTwoLabel: 'Role Scope',
    fieldTwoValue: 'Advocate / Junior / Assistant',
  },
  {
    index: 1,
    code: '02 · Record Indexing',
    eyebrow: 'Step 02 · Record Indexing',
    badge: 'Structured',
    title: 'Add cases and organize client information.',
    desc: 'Enter case numbers, court names, party details, and client profiles into structured digital records.',
    fieldOneLabel: 'Case Entry (Sample)',
    fieldOneValue: 'CS (Comm) 412/2026 · High Court',
    fieldTwoLabel: 'Client Profile (Sample)',
    fieldTwoValue: 'Mehta Textiles Pvt. Ltd.',
  },
  {
    index: 2,
    code: '03 · Daily Preparation',
    eyebrow: 'Step 03 · Daily Preparation',
    badge: 'Scheduled',
    title: 'Manage hearings, documents and daily tasks.',
    desc: 'Record upcoming hearing dates, attach pleadings and orders, and assign follow-up tasks with deadlines.',
    fieldOneLabel: 'Upcoming Hearing (Sample)',
    fieldOneValue: '14 Jan 2027 · Courtroom 06',
    fieldTwoLabel: 'Preparation Task',
    fieldTwoValue: 'Verify Reply Affidavit (Folio 48–72)',
  },
  {
    index: 3,
    code: '04 · Unified Oversight',
    eyebrow: 'Step 04 · Unified Oversight',
    badge: 'Centralized',
    title: 'Track your legal practice from one dashboard.',
    desc: 'Review case statuses, upcoming court appearances, and pending chamber responsibilities in one view.',
    fieldOneLabel: 'Dashboard View',
    fieldOneValue: 'Active Matters & Cause List',
    fieldTwoLabel: 'Chamber Oversight',
    fieldTwoValue: 'Deadlines & Statuses Visible',
  },
];

export const PRACTICE_SCALES: PracticeScaleItem[] = [
  {
    category: 'Solo Practice',
    sizeLabel: '1 Advocate',
    title: 'Individual Advocates',
    desc: 'Organize daily cases, clients and schedules without relying on scattered notebooks or manual spreadsheets.',
    points: [
      'Personal digital matter & hearing ledger',
      'Structured access at chambers or court',
    ],
  },
  {
    category: 'Chamber Collaboration',
    sizeLabel: '2–15 Members',
    title: 'Legal Teams',
    desc: 'Coordinate case-related work and responsibilities across senior counsel, junior advocates, and legal assistants.',
    points: [
      'Shared dockets & clerk task handoffs',
      'Chronological daily bench review',
    ],
  },
  {
    category: 'Multi-Matter Operations',
    sizeLabel: '15+ Staff',
    title: 'Law Firms',
    desc: 'Maintain visibility into legal operations and team activities across multiple practice groups and active matters.',
    points: [
      'Role-based document & case permissions',
      'Structured firm-wide operational oversight',
    ],
    featured: true,
  },
];

export const PRACTICE_OUTCOMES: string[] = [
  'Keep legal information organized',
  'Reduce repetitive administrative work',
  'Stay informed about upcoming hearings',
  'Find important case information more easily',
  'Improve visibility into case progress',
  'Coordinate responsibilities more effectively',
  'Maintain a structured legal workflow',
];

export const FAQ_ENTRIES: FaqEntry[] = [
  {
    id: 'faq-1',
    question: 'Is VakeelDesk suitable for independent advocates and law firms?',
    answer:
      'Yes. Solo practitioners can use it as a personal digital chamber ledger for cases, hearings, and documents, while multi-advocate offices and law firms can configure shared workspaces with team roles where supported.',
  },
  {
    id: 'faq-2',
    question: 'Can multiple advocates and clerks collaborate within an office?',
    answer:
      'Yes. Where multi-user office accounts are enabled, senior advocates, junior counsel, and clerks can share case records, assign follow-up tasks with deadlines, and coordinate upcoming court appearances from one workspace.',
  },
  {
    id: 'faq-3',
    question: 'How are case documents organized?',
    answer:
      'Pleadings, orders, notices, and supporting files are uploaded to their parent case record and grouped by category so you do not have to search through disconnected local folders before a hearing.',
  },
  {
    id: 'faq-4',
    question: 'How are hearing dates managed?',
    answer:
      'Each hearing is linked to its case record with date, court, stage, and appearance notes. You can review upcoming appearances chronologically, coordinate attending counsel across benches, and log outcomes and next dates after court.',
  },
  {
    id: 'faq-5',
    question: 'Can administrators control access to confidential documents?',
    answer:
      'Where role-based permissions are configured for your deployment, workspace administrators can manage user accounts and scope access to sensitive matters and restricted documents according to office roles.',
  },
  {
    id: 'faq-6',
    question: 'Can the platform be used on different devices?',
    answer:
      'VakeelDesk is designed for web browsers across desktop, laptop, tablet, and mobile screens as part of its Expo-compatible frontend architecture, letting practitioners review schedules and notes in chambers or at court.',
  },
  {
    id: 'faq-7',
    question: 'How does office onboarding work?',
    answer:
      'Onboarding begins with a guided walkthrough of your chamber’s workflow, followed by setting up your office workspace, team roles, and initial case structure so advocates and clerks can adopt it without disrupting active matters.',
  },
  {
    id: 'faq-8',
    question: 'How is confidential client information handled?',
    answer:
      'Client and matter records sit behind authenticated workspace login and configured access controls. Specific hosting architecture, encryption standards, and backup schedules are reviewed against your deployment agreement during evaluation.',
  },
  {
    id: 'faq-9',
    question: 'Are AI features optional?',
    answer:
      'Yes. Core case, hearing, client, document, and task workflows operate completely without AI. Where optional AI-assisted capabilities are supported in a deployment, they remain configurable by the office administrator and are never mandatory.',
  },
  {
    id: 'faq-10',
    question: 'How can an office request a demonstration?',
    answer:
      'Submit the walkthrough request form below with your name, professional email, and office details. Existing workspace users can sign in through the Login action in the header.',
  },
];

export const MODAL_TOPICS: Record<
  ModalTopicKey,
  { eyebrow: string; title: string; body: string; note?: string }
> = {
  login: {
    eyebrow: 'Expo Router Integration Hand-Off',
    title: 'Login to VakeelDesk',
    body: 'This public landing preview does not duplicate the authenticated login screen. In the integrated Expo Router application, this action navigates directly to your verified login route.',
    note: 'Integration note: Set VITE_LOGIN_ROUTE to match your existing Expo Router path before production deployment.',
  },
  privacy: {
    eyebrow: 'Draft Integration Placeholder',
    title: 'Privacy Policy',
    body: 'This notice is a placeholder for development preview only and does not constitute a legally approved Privacy Policy. Connect your approved legal policy document before publishing VakeelDesk publicly.',
    note: 'Integration note: Set VITE_PRIVACY_ROUTE to link directly to your verified Privacy Policy page.',
  },
  terms: {
    eyebrow: 'Draft Integration Placeholder',
    title: 'Terms and Conditions',
    body: 'This notice is a placeholder for development preview only and does not constitute legally approved Terms and Conditions. Link your reviewed customer agreement prior to commercial launch.',
    note: 'Integration note: Set VITE_TERMS_ROUTE to link directly to your verified Terms and Conditions page.',
  },
  support: {
    eyebrow: 'Draft Integration Placeholder',
    title: 'Onboarding & Support',
    body: 'Guided workspace setup and role configuration channels are finalized per chamber deployment. Connect your verified Innoture support route or email contact before production release.',
    note: 'Integration note: Set VITE_SUPPORT_ROUTE to point to your live support destination.',
  },
};
