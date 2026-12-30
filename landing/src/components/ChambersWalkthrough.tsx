import { useRef, useState, type CSSProperties } from 'react';
import { ArrowRight, Check } from 'lucide-react';
import { DEMO_MATTER_ORDER, DEMO_MATTERS } from '../core/fixtures';
import type { DossierTabKey, MatterId } from '../core/types';
import { SceneBackdrop } from '../web/SceneBackdrop';

interface ChambersWalkthroughProps {
  onOpenLogin: () => void;
}

const DOSSIER_TABS: { key: DossierTabKey; label: string }[] = [
  { key: 'overview', label: 'Overview' },
  { key: 'hearings', label: 'Hearings' },
  { key: 'filings', label: 'Filings' },
];

export function ChambersWalkthrough({ onOpenLogin }: ChambersWalkthroughProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const [viewMode, setViewMode] = useState<'digital' | 'paper'>('digital');
  const [selectedId, setSelectedId] = useState<MatterId>('cs412');
  const [activeTab, setActiveTab] = useState<DossierTabKey>('overview');
  const [completedTasks, setCompletedTasks] = useState<Record<MatterId, boolean>>({
    cs412: false,
    arb118: false,
    wp894: false,
  });

  const matter = DEMO_MATTERS[selectedId];
  const isTaskDone = completedTasks[selectedId];

  const toggleTask = (id: MatterId) => {
    setCompletedTasks((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  return (
    <section
      id="workflow-reveal"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_2_study"
        containerRef={sectionRef}
        variant="balanced"
        imageOpacityClass="opacity-55"
        parallaxDistance={32}
      />

      <div className="relative z-10 mx-auto max-w-7xl px-5 sm:px-6 lg:px-10">
        {/* Section header split */}
        <div className="grid grid-cols-1 items-end gap-6 pb-8 lg:grid-cols-12">
          <div className="vd-reveal-left lg:col-span-7">
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 01 · Chambers Walkthrough
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              From scattered registers to a calm, living docket.
            </h2>
          </div>

          <div className="vd-reveal-right flex flex-col items-start gap-2.5 lg:col-span-5 lg:items-end">
            <div
              role="group"
              aria-label="Compare traditional paper files with organized VakeelDesk workspace"
              className="inline-flex border-b border-outline-strong pb-1"
            >
              <button
                type="button"
                aria-pressed={viewMode === 'paper'}
                onClick={() => setViewMode('paper')}
                className={`vd-btn relative min-h-[40px] whitespace-nowrap px-4 text-xs font-semibold tracking-[0.06em] uppercase ${
                  viewMode === 'paper'
                    ? 'text-champagne after:absolute after:inset-x-0 after:-bottom-[5px] after:h-[2px] after:bg-champagne'
                    : 'text-parchment-muted hover:text-parchment'
                }`}
              >
                Traditional Files
              </button>
              <button
                type="button"
                aria-pressed={viewMode === 'digital'}
                onClick={() => setViewMode('digital')}
                className={`vd-btn relative min-h-[40px] whitespace-nowrap px-4 text-xs font-semibold tracking-[0.06em] uppercase ${
                  viewMode === 'digital'
                    ? 'text-champagne after:absolute after:inset-x-0 after:-bottom-[5px] after:h-[2px] after:bg-champagne'
                    : 'text-parchment-muted hover:text-parchment'
                }`}
              >
                Organized Workspace
              </button>
            </div>
            <p className="font-mono text-xs text-parchment-muted">
              Interactive preview · Fictional sample matters
            </p>
          </div>
        </div>

        <div className="vd-hairline-draw mb-10 h-px w-full bg-champagne/45" aria-hidden="true" />

        {viewMode === 'digital' ? (
          <div
            key="mode-digital"
            className="vd-state-fade grid grid-cols-1 border-y border-outline-strong bg-charcoal/92 lg:grid-cols-12"
          >
            {/* Left rail: Directional entrance from left + staggered rows */}
            <div className="vd-reveal-left flex flex-col border-b border-outline lg:col-span-5 lg:border-r lg:border-b-0">
              <div className="flex items-center justify-between border-b border-outline bg-obsidian-deep/85 px-6 py-4">
                <span className="font-mono text-xs font-semibold tracking-[0.12em] text-parchment uppercase">
                  Matter Register
                </span>
                <span className="font-mono text-xs tabular-nums text-champagne">
                  {DEMO_MATTER_ORDER.length} Active Sample
                </span>
              </div>

              <div className="flex-1 divide-y divide-outline-subtle" role="list" aria-label="Sample matters">
                {DEMO_MATTER_ORDER.map((id, idx) => {
                  const item = DEMO_MATTERS[id];
                  const selected = selectedId === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => setSelectedId(id)}
                      style={{ '--vd-delay': `${idx * 85}ms` } as CSSProperties}
                      className={`vd-reveal group relative flex w-full flex-col px-6 py-5 text-left transition-colors duration-150 focus-visible:outline-2 focus-visible:outline-inset focus-visible:outline-champagne ${
                        selected
                          ? 'bg-charcoal-elevated'
                          : 'bg-transparent hover:bg-charcoal-elevated/45'
                      }`}
                    >
                      {selected && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-y-0 left-0 w-[2px] bg-champagne"
                        />
                      )}
                      <div className="flex w-full items-baseline justify-between gap-3">
                        <span
                          className={`font-mono text-xs font-semibold tabular-nums tracking-[0.04em] ${
                            selected ? 'text-champagne' : 'text-stone group-hover:text-parchment'
                          }`}
                        >
                          0{idx + 1} · {item.caseNumber}
                        </span>
                        <span
                          className={`shrink-0 font-mono text-xs tabular-nums ${
                            item.isUrgent ? 'font-semibold text-champagne' : 'text-stone'
                          }`}
                        >
                          {item.dateBadge}
                        </span>
                      </div>

                      <div className="mt-2 flex items-center justify-between gap-3">
                        <span className="font-display text-[24px] leading-snug text-parchment">
                          {item.shortTitle}
                        </span>
                        <ArrowRight
                          className={`h-4 w-4 shrink-0 text-champagne transition-transform duration-150 ${
                            selected
                              ? 'translate-x-0 opacity-100'
                              : '-translate-x-1 opacity-0 group-hover:translate-x-0 group-hover:opacity-80'
                          }`}
                          aria-hidden="true"
                        />
                      </div>

                      <div className="mt-2 flex items-center gap-2 text-[13px] text-parchment-muted">
                        <span>{item.courtShort}</span>
                        <span aria-hidden="true">·</span>
                        <span>Stage: {item.stage}</span>
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Right open folio: Directional entrance from right + product state crossfade on change */}
            <div className="vd-reveal-right flex flex-col justify-between lg:col-span-7">
              <div key={selectedId} className="vd-state-fade">
                <div className="flex flex-wrap items-start justify-between gap-4 border-b border-outline px-6 py-6 sm:px-8">
                  <div className="min-w-0">
                    <p className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                      {matter.court}
                    </p>
                    <h3 className="mt-1.5 font-display text-[30px] leading-[1.12] text-parchment">
                      {matter.title}
                    </h3>
                  </div>
                  <div className="shrink-0 text-left sm:text-right">
                    <div className="font-mono text-[11px] tracking-[0.12em] text-stone uppercase">
                      Stage
                    </div>
                    <div className="mt-0.5 font-mono text-sm font-semibold text-champagne">
                      {matter.stage}
                    </div>
                  </div>
                </div>

                <div
                  role="tablist"
                  aria-label="Matter dossier sections"
                  className="flex gap-8 border-b border-outline bg-obsidian-deep/45 px-6 sm:px-8"
                >
                  {DOSSIER_TABS.map((tab) => {
                    const active = activeTab === tab.key;
                    return (
                      <button
                        key={tab.key}
                        type="button"
                        role="tab"
                        aria-selected={active}
                        onClick={() => setActiveTab(tab.key)}
                        className={`relative min-h-[48px] whitespace-nowrap text-xs font-semibold tracking-[0.08em] uppercase transition-colors duration-150 ${
                          active ? 'text-champagne' : 'text-stone hover:text-parchment'
                        }`}
                      >
                        {tab.label}
                        {active && (
                          <span
                            aria-hidden="true"
                            className="absolute inset-x-0 bottom-0 h-[2px] bg-champagne"
                          />
                        )}
                      </button>
                    );
                  })}
                </div>

                <div key={`${selectedId}-${activeTab}`} role="tabpanel" className="vd-state-fade px-6 py-6 sm:px-8 sm:py-7">
                  {activeTab === 'overview' && (
                    <div className="space-y-7">
                      <dl className="grid grid-cols-1 gap-5 border-b border-outline pb-6 sm:grid-cols-3 sm:gap-0 sm:divide-x sm:divide-outline">
                        <div className="sm:pr-6">
                          <dt className="font-mono text-xs tracking-[0.08em] text-stone uppercase">
                            Case Number
                          </dt>
                          <dd className="mt-1.5 font-mono text-[14px] font-semibold tabular-nums text-parchment">
                            {matter.caseNumber}
                          </dd>
                        </div>
                        <div className="sm:px-6">
                          <dt className="font-mono text-xs tracking-[0.08em] text-champagne uppercase">
                            Next Hearing
                          </dt>
                          <dd className="mt-1.5 font-mono text-[14px] font-semibold tabular-nums text-champagne">
                            {matter.nextHearing}
                          </dd>
                        </div>
                        <div className="sm:pl-6">
                          <dt className="font-mono text-xs tracking-[0.08em] text-stone uppercase">
                            Client &amp; Filings
                          </dt>
                          <dd className="mt-1.5 text-[14px] font-medium tabular-nums text-parchment">
                            {matter.clientSummary}
                          </dd>
                        </div>
                      </dl>

                      <div className="divide-y divide-outline-subtle">
                        <div className="pb-2.5 font-mono text-xs font-medium tracking-[0.12em] text-stone uppercase">
                          Preparation Checklist
                        </div>

                        <label className="group flex min-h-[52px] cursor-pointer items-center justify-between gap-4 py-4">
                          <span className="flex items-start gap-3.5">
                            <span
                              className={`mt-0.5 inline-flex h-5 w-5 shrink-0 items-center justify-center rounded-[2px] border transition-colors ${
                                isTaskDone
                                  ? 'border-champagne bg-champagne text-on-champagne'
                                  : 'border-outline-strong bg-obsidian group-hover:border-champagne'
                              }`}
                            >
                              {isTaskDone && <Check className="h-3.5 w-3.5 stroke-[2.5]" aria-hidden="true" />}
                            </span>
                            <input
                              type="checkbox"
                              checked={isTaskDone}
                              onChange={() => toggleTask(selectedId)}
                              className="sr-only"
                            />
                            <span
                              className={`text-[15px] leading-snug ${
                                isTaskDone ? 'text-stone line-through' : 'font-medium text-parchment'
                              }`}
                            >
                              {matter.taskTitle}
                            </span>
                          </span>
                          <span className="shrink-0 font-mono text-xs font-medium tracking-[0.05em] text-champagne uppercase">
                            {isTaskDone ? 'Checked' : matter.taskDueLabel}
                          </span>
                        </label>

                        <div className="flex flex-wrap items-baseline justify-between gap-3 py-4">
                          <p className="text-[14px] leading-relaxed text-parchment-muted">
                            <span className="mr-2 font-mono text-xs tabular-nums text-stone">
                              {matter.latestLogDate}
                            </span>
                            {matter.latestLogText}
                          </p>
                          <span className="shrink-0 font-mono text-xs text-stone uppercase">
                            Logged
                          </span>
                        </div>
                      </div>
                    </div>
                  )}

                  {activeTab === 'hearings' && (
                    <div className="divide-y divide-outline">
                      <div className="flex flex-wrap items-baseline justify-between gap-4 pb-5">
                        <div>
                          <p className="font-mono text-xs font-medium tracking-[0.1em] text-champagne uppercase">
                            Upcoming Appearance
                          </p>
                          <p className="mt-1.5 font-display text-[24px] leading-snug text-parchment">
                            {matter.hearingNextTitle}
                          </p>
                          <p className="mt-1 text-[13px] text-stone">
                            Opposing counsel: {matter.opposingCounsel}
                          </p>
                        </div>
                        <span className="font-mono text-sm font-semibold tabular-nums text-champagne">
                          {matter.hearingNextDate}
                        </span>
                      </div>

                      <div className="flex flex-wrap items-baseline justify-between gap-4 pt-5">
                        <div>
                          <p className="font-mono text-xs tracking-[0.1em] text-stone uppercase">
                            Previous Listing
                          </p>
                          <p className="mt-1.5 text-[15px] leading-relaxed text-parchment-muted">
                            {matter.hearingPrevTitle}
                          </p>
                        </div>
                        <span className="font-mono text-xs tabular-nums text-stone">
                          {matter.hearingPrevDate}
                        </span>
                      </div>
                    </div>
                  )}

                  {activeTab === 'filings' && (
                    <div className="divide-y divide-outline-subtle">
                      <div className="grid grid-cols-12 pb-3 font-mono text-xs tracking-[0.08em] text-stone uppercase">
                        <span className="col-span-8">Indexed Record</span>
                        <span className="col-span-4 text-right">Status</span>
                      </div>
                      {matter.filings.map((filing) => (
                        <div key={filing.index} className="grid grid-cols-12 items-baseline gap-3 py-4">
                          <div className="col-span-9 flex items-baseline gap-3">
                            <span className="font-mono text-xs tabular-nums text-champagne">
                              {filing.index}
                            </span>
                            <div>
                              <div className="text-[15px] font-medium text-parchment">
                                {filing.title}
                              </div>
                              <div className="text-[12px] text-stone">{filing.category}</div>
                            </div>
                          </div>
                          <span className="col-span-3 text-right font-mono text-xs font-medium text-champagne uppercase">
                            {filing.status}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-3 border-t border-outline bg-obsidian-deep/70 px-6 py-4 text-[13px] text-stone sm:px-8">
                <span>Demonstration folio · Local preview state only</span>
                <button
                  type="button"
                  onClick={onOpenLogin}
                  className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase transition-colors hover:text-parchment"
                >
                  <span>Sign In to Live App</span>
                  <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </div>
            </div>
          </div>
        ) : (
          <div
            key="mode-paper"
            className="vd-state-fade border-y border-outline-strong bg-charcoal/92"
          >
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-outline bg-obsidian-deep/85 px-6 py-4">
              <span className="font-mono text-xs font-semibold tracking-[0.12em] text-parchment uppercase">
                Manual Chamber Audit · Fragmented Records
              </span>
              <button
                type="button"
                onClick={() => setViewMode('digital')}
                className="font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase hover:text-parchment"
              >
                Return to Organized Workspace →
              </button>
            </div>

            <div className="grid grid-cols-1 divide-y divide-outline md:grid-cols-3 md:divide-x md:divide-y-0">
              <div className="p-7 sm:p-8">
                <div className="flex items-baseline justify-between gap-2">
                  <span className="font-mono text-xs tracking-[0.08em] text-stone uppercase">
                    Physical Desk Diary
                  </span>
                  <span className="font-mono text-xs text-error">No Bench Listed</span>
                </div>
                <p className="mt-4 font-display text-[26px] leading-snug text-parchment">
                  “CS 412 — check adjourned date?”
                </p>
                <p className="mt-3 text-[15px] leading-relaxed text-parchment-muted">
                  Handwritten margin note; unclear listing bench and no assigned clerk follow-up.
                </p>
              </div>

              <div className="p-7 sm:p-8">
                <div className="flex items-baseline justify-between gap-2">
                  <span className="font-mono text-xs tracking-[0.08em] text-stone uppercase">
                    Unindexed Folder Stack
                  </span>
                  <span className="font-mono text-xs text-error">Unindexed</span>
                </div>
                <p className="mt-4 font-display text-[26px] leading-snug text-parchment">
                  Bundle Vol. II &amp; Loose Receipts
                </p>
                <p className="mt-3 text-[15px] leading-relaxed text-parchment-muted">
                  Reply affidavit stored separately from client briefings, notices, and court orders.
                </p>
              </div>

              <div className="flex flex-col justify-between bg-charcoal-elevated p-7 sm:p-8">
                <div>
                  <span className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                    Centralize Chambers
                  </span>
                  <p className="mt-4 font-display text-[26px] leading-snug text-parchment">
                    Move from paper clutter to a structured matter record.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setViewMode('digital')}
                  className="vd-btn mt-6 self-start rounded-[2px] bg-champagne px-5 py-2.5 text-xs font-semibold tracking-[0.06em] text-on-champagne uppercase hover:bg-parchment"
                >
                  View Organized Workspace
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
