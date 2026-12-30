import { useCallback, useRef, useState } from 'react';
import { ArrowRight, Check } from 'lucide-react';
import {
  INITIAL_HEARING_WORKFLOW,
  SHOWCASE_DATA,
  SHOWCASE_TABS,
} from '../core/fixtures';
import type { HearingFilterKey, HearingWorkflowItem, ShowcaseTabKey } from '../core/types';
import { SceneBackdrop } from '../web/SceneBackdrop';
import { useMediaQuery, usePrefersReducedMotion, useStickyRunwayProgress } from '../web/useScrollStorytelling';

interface WorkspaceShowcaseProps {
  onRequestDemo: () => void;
  onOpenLogin: () => void;
}

const HEARING_FILTERS: { key: HearingFilterKey; label: string }[] = [
  { key: 'all', label: 'All Listings' },
  { key: 'upcoming', label: 'Upcoming' },
  { key: 'morning-note', label: 'Same-Morning Note' },
];

export function WorkspaceShowcase({ onRequestDemo, onOpenLogin }: WorkspaceShowcaseProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const hearingBandRef = useRef<HTMLDivElement>(null);
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const reducedMotion = usePrefersReducedMotion();
  const isDesktop = useMediaQuery('(min-width: 1024px)');

  const [activeTab, setActiveTab] = useState<ShowcaseTabKey>('dashboard');
  const [hearings, setHearings] = useState<HearingWorkflowItem[]>(INITIAL_HEARING_WORKFLOW);
  const [hearingFilter, setHearingFilter] = useState<HearingFilterKey>('all');
  const [preparedMap, setPreparedMap] = useState<Record<string, boolean>>(() =>
    Object.fromEntries(INITIAL_HEARING_WORKFLOW.map((h) => [h.id, h.defaultPrepared]))
  );
  const [activeHearingIdx, setActiveHearingIdx] = useState(0);
  const [hearingProgress, setHearingProgress] = useState(0);
  const [manualHearingLock, setManualHearingLock] = useState(false);

  // Sample inline adjournment / outcome preview form
  const [outcomeDraft, setOutcomeDraft] = useState('');
  const [nextDateDraft, setNextDateDraft] = useState('2027-02-11');
  const [logMessage, setLogMessage] = useState<string | null>(null);

  const tabContent = SHOWCASE_DATA[activeTab];

  const filteredHearings = hearings.filter((item) => {
    if (hearingFilter === 'upcoming') return item.isUpcoming;
    if (hearingFilter === 'morning-note') return item.hasMorningNote;
    return true;
  });

  const safeActiveIdx = Math.min(activeHearingIdx, Math.max(0, filteredHearings.length - 1));
  const selectedHearing = filteredHearings[safeActiveIdx] ?? null;

  // Scroll-linked progressive highlight across the Hearing Management timeline
  const handleHearingProgress = useCallback(
    (progress: number) => {
      setHearingProgress(progress);
      if (manualHearingLock || filteredHearings.length === 0) return;
      const idx = Math.min(
        filteredHearings.length - 1,
        Math.floor(progress * filteredHearings.length * 0.999)
      );
      setActiveHearingIdx(idx);
    },
    [manualHearingLock, filteredHearings.length]
  );

  useStickyRunwayProgress(
    hearingBandRef,
    handleHearingProgress,
    isDesktop && !reducedMotion && !manualHearingLock
  );

  const handleTabKeyDown = (e: React.KeyboardEvent, idx: number) => {
    if (e.key === 'ArrowRight' || e.key === 'ArrowDown') {
      e.preventDefault();
      const next = (idx + 1) % SHOWCASE_TABS.length;
      setActiveTab(SHOWCASE_TABS[next]);
      tabRefs.current[next]?.focus();
    } else if (e.key === 'ArrowLeft' || e.key === 'ArrowUp') {
      e.preventDefault();
      const prev = (idx - 1 + SHOWCASE_TABS.length) % SHOWCASE_TABS.length;
      setActiveTab(SHOWCASE_TABS[prev]);
      tabRefs.current[prev]?.focus();
    } else if (e.key === 'Home') {
      e.preventDefault();
      setActiveTab(SHOWCASE_TABS[0]);
      tabRefs.current[0]?.focus();
    } else if (e.key === 'End') {
      e.preventDefault();
      setActiveTab(SHOWCASE_TABS[SHOWCASE_TABS.length - 1]);
      tabRefs.current[SHOWCASE_TABS.length - 1]?.focus();
    }
  };

  const handleLogPreviewOutcome = (e: React.FormEvent) => {
    e.preventDefault();
    const note = outcomeDraft.trim();
    if (!note) {
      setLogMessage('Enter a brief sample outcome note before previewing.');
      return;
    }
    const formattedDate = nextDateDraft
      ? new Date(`${nextDateDraft}T00:00:00`).toLocaleDateString('en-GB', {
          day: '2-digit',
          month: 'short',
          year: 'numeric',
        })
      : 'Date TBD';

    setHearings((prev) =>
      prev.map((item) =>
        item.id === 'hrg-1'
          ? {
              ...item,
              clerkNote: `Sample outcome logged: ${note} · Next date preview: ${formattedDate}`,
              statusLabel: 'Logged',
            }
          : item
      )
    );
    setManualHearingLock(true);
    setActiveHearingIdx(0);
    setOutcomeDraft('');
    setLogMessage(`Updated sample preview row (next date: ${formattedDate}). Resets on page reload.`);
  };

  const railScaleY =
    !manualHearingLock && isDesktop && !reducedMotion
      ? Math.max(0.18, Math.min(1, 0.18 + hearingProgress * 0.82))
      : filteredHearings.length > 0
        ? (safeActiveIdx + 1) / filteredHearings.length
        : 0.25;

  return (
    <section
      id="showcase"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_6_corridor"
        containerRef={sectionRef}
        variant="balanced"
        imageOpacityClass="opacity-52"
        parallaxDistance={30}
      />

      <div className="relative z-10 mx-auto max-w-7xl space-y-24 px-5 sm:px-6 lg:px-10">
        {/* Part 1: 5-Tab Workspace Preview */}
        <div>
          <div className="flex flex-col justify-between gap-5 pb-7 lg:flex-row lg:items-end">
            <div className="vd-reveal-left">
              <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
                § 05 · Workspace Preview
              </p>
              <h2
                className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
                style={{ textWrap: 'balance' }}
              >
                <span className="vd-text-mask">
                  <span className="vd-text-mask-inner">See your practice in a whole new way.</span>
                </span>
              </h2>
            </div>
            <p className="vd-reveal-right font-mono text-xs text-stone">
              Interactive preview · Fictional sample data
            </p>
          </div>

          <div className="vd-hairline-draw mb-0 h-px w-full bg-outline-strong" aria-hidden="true" />

          {/* Flush underline tab bar */}
          <div
            role="tablist"
            aria-label="Application module previews"
            className="flex overflow-x-auto border-b border-outline-strong bg-obsidian-deep/78 backdrop-blur-[2px]"
          >
            {SHOWCASE_TABS.map((key, idx) => {
              const item = SHOWCASE_DATA[key];
              const active = activeTab === key;
              return (
                <button
                  key={key}
                  ref={(el) => {
                    tabRefs.current[idx] = el;
                  }}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  tabIndex={active ? 0 : -1}
                  aria-controls="vd-showcase-panel"
                  onClick={() => setActiveTab(key)}
                  onKeyDown={(e) => handleTabKeyDown(e, idx)}
                  className={`vd-btn relative min-h-[54px] min-w-[138px] flex-1 whitespace-nowrap px-4 text-xs font-semibold tracking-[0.06em] uppercase ${
                    active
                      ? 'bg-charcoal-elevated/95 text-champagne'
                      : 'text-stone hover:bg-charcoal/55 hover:text-parchment'
                  }`}
                >
                  {item.tabLabel}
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

          <div
            id="vd-showcase-panel"
            role="tabpanel"
            tabIndex={0}
            className="grid grid-cols-1 items-start border-b border-outline bg-charcoal/88 backdrop-blur-[2px] lg:grid-cols-12"
          >
            <div
              key={`narrative-${activeTab}`}
              className="vd-state-fade flex flex-col justify-between border-b border-outline px-6 py-8 sm:px-8 lg:col-span-5 lg:border-r lg:border-b-0 lg:py-10"
            >
              <div>
                <p className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                  {tabContent.eyebrow}
                </p>
                <h3 className="mt-2.5 font-display text-[32px] leading-[1.1] text-parchment">
                  {tabContent.title}
                </h3>
                <p className="mt-3.5 text-[15px] leading-[1.68] text-parchment-muted">
                  {tabContent.desc}
                </p>
                <ul className="mt-6 divide-y divide-outline-subtle border-t border-outline-subtle">
                  {tabContent.bullets.map((bullet) => (
                    <li
                      key={bullet}
                      className="flex items-baseline gap-3 py-3.5 text-[14px] text-parchment"
                    >
                      <span className="text-champagne" aria-hidden="true">—</span>
                      <span>{bullet}</span>
                    </li>
                  ))}
                </ul>
              </div>

              <div className="mt-8 pt-2">
                <button
                  type="button"
                  onClick={onRequestDemo}
                  className="vd-btn group inline-flex min-h-[42px] items-center gap-2 font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase hover:text-parchment"
                >
                  <span>Request Guided Walkthrough</span>
                  <ArrowRight
                    className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-x-1"
                    aria-hidden="true"
                  />
                </button>
              </div>
            </div>

            <div className="bg-obsidian-deep/68 px-6 py-8 sm:px-8 lg:sticky lg:top-[88px] lg:col-span-7 lg:py-10">
              <div key={`records-${activeTab}`} className="vd-state-fade">
                <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-outline pb-3.5">
                  <span className="font-mono text-xs font-semibold tracking-[0.08em] text-parchment uppercase">
                    {tabContent.title}
                  </span>
                  <span className="font-mono text-xs text-stone uppercase">Sample Records</span>
                </div>

                <div className="mt-2 divide-y divide-outline">
                  {tabContent.rows.map((row) => (
                    <div
                      key={row.primary}
                      className={`relative px-3 py-5 transition-colors sm:px-4 ${
                        row.highlight ? 'bg-charcoal-elevated/72' : ''
                      }`}
                    >
                      {row.highlight && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-y-2 left-0 w-[2px] bg-champagne"
                        />
                      )}
                      <div className="flex flex-wrap items-baseline justify-between gap-3">
                        <span
                          className={`font-mono text-[13px] font-semibold tabular-nums ${
                            row.highlight ? 'text-champagne' : 'text-parchment'
                          }`}
                        >
                          {row.primary}
                        </span>
                        <span
                          className={`font-mono text-xs font-medium uppercase ${
                            row.highlight ? 'text-champagne' : 'text-stone'
                          }`}
                        >
                          {row.status}
                        </span>
                      </div>
                      <p className="mt-2 text-[14px] leading-relaxed text-parchment-muted">
                        {row.detail}
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Part 2: Alternating Demonstration Band A — Open Case Management Folio */}
        <div className="border-t border-outline/80 pt-16">
          <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12">
            <div className="vd-reveal-left border-t-2 border-champagne bg-charcoal/88 backdrop-blur-[2px] lg:col-span-7">
              <div className="flex flex-wrap items-start justify-between gap-4 border-b border-outline px-6 py-6 sm:px-8">
                <div>
                  <div className="font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase">
                    CS (Comm) 412/2026
                  </div>
                  <div className="mt-1.5 font-display text-[30px] leading-tight text-parchment">
                    Mehta Textiles Pvt. Ltd. v. Apex Logistics
                  </div>
                </div>
                <span className="font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase">
                  Stage: Arguments
                </span>
              </div>

              <dl className="grid grid-cols-2 gap-y-5 border-b border-outline bg-obsidian-deep/52 px-6 py-5 sm:grid-cols-4 sm:gap-y-0 sm:divide-x sm:divide-outline sm:px-8">
                {[
                  { label: 'Court', value: 'High Court · 06', highlight: false },
                  { label: 'Next Hearing', value: '14 Jan 2027', highlight: true },
                  { label: 'Client', value: 'R. Mehta', highlight: false },
                  { label: 'Documents', value: '14 Indexed', highlight: false },
                ].map((meta, idx) => (
                  <div
                    key={meta.label}
                    className={`vd-reveal ${idx === 0 ? 'sm:pr-5' : idx === 3 ? 'sm:pl-5' : 'sm:px-5'}`}
                    style={{ '--vd-delay': `${idx * 65}ms` } as React.CSSProperties}
                  >
                    <dt
                      className={`font-mono text-[11px] tracking-[0.08em] uppercase ${
                        meta.highlight ? 'text-champagne' : 'text-stone'
                      }`}
                    >
                      {meta.label}
                    </dt>
                    <dd
                      className={`mt-1 text-[14px] font-semibold tabular-nums ${
                        meta.highlight ? 'font-mono text-champagne' : 'text-parchment'
                      }`}
                    >
                      {meta.value}
                    </dd>
                  </div>
                ))}
              </dl>

              <div className="border-b border-outline px-6 py-5 text-[14px] leading-relaxed text-parchment-muted sm:px-8">
                <span className="mr-2 font-mono text-xs font-semibold tracking-[0.06em] text-champagne uppercase">
                  Counsel Note · 18 Dec 2026
                </span>
                Rejoinder taken on record; matter posted for arguments on interim relief.
              </div>
            </div>

            <div className="vd-reveal-right lg:col-span-5">
              <p className="font-mono text-xs font-medium tracking-[0.14em] text-champagne uppercase">
                Demonstration 01 · Case Management
              </p>
              <h3 className="mt-3 font-display text-[clamp(1.85rem,3.2vw,2.55rem)] leading-[1.1] text-parchment">
                Complete matter profiles without digging through folders.
              </h3>
              <p className="mt-3.5 text-[15px] leading-[1.68] text-parchment-muted">
                Every matter unites the case number, court name, opposing counsel, parties, stage
                status, and chronological notes in one structured record.
              </p>
              <div className="vd-hairline-draw mt-6 h-px w-24 bg-champagne/65" aria-hidden="true" />
              <p className="mt-4 font-mono text-xs text-stone">
                Sample dossier preview · Fictional parties and listing
              </p>
            </div>
          </div>
        </div>

        {/* Part 3: Priority Alternating Demonstration Band B — Interactive Hearing Management Workflow */}
        <div
          ref={hearingBandRef}
          className="grid grid-cols-1 items-start gap-12 border-t border-outline/80 pt-16 lg:grid-cols-12"
        >
          <div className="vd-reveal-left order-2 space-y-6 lg:order-1 lg:col-span-5">
            <div>
              <p className="font-mono text-xs font-medium tracking-[0.14em] text-champagne uppercase">
                Demonstration 02 · Hearing Management
              </p>
              <h3 className="mt-3 font-display text-[clamp(1.85rem,3.2vw,2.55rem)] leading-[1.1] text-parchment">
                Every court date connected to its case, counsel, and next action.
              </h3>
              <p className="mt-3.5 text-[15px] leading-[1.68] text-parchment-muted">
                Review upcoming appearances across benches, coordinate attending advocates and clerks,
                and log adjournment outcomes and next dates immediately after court.
              </p>
            </div>

            <ol className="divide-y divide-outline border-y border-outline">
              {[
                {
                  num: '01',
                  title: 'Review upcoming hearings & case context',
                  body: 'View daily court appearances alongside case number, bench, and matter stage.',
                },
                {
                  num: '02',
                  title: 'Note same-morning listings & log outcomes',
                  body: 'Coordinate multiple benches manually or via reminders where supported, and record adjournment outcomes after court.',
                },
                {
                  num: '03',
                  title: 'Coordinate office responsibilities',
                  body: 'Keep attending advocates and clerks aligned on brief readiness and filing follow-ups.',
                },
              ].map((step, idx) => (
                <li
                  key={step.num}
                  className="vd-reveal flex items-baseline gap-4 py-4"
                  style={{ '--vd-delay': `${idx * 75}ms` } as React.CSSProperties}
                >
                  <span className="font-mono text-xs font-semibold tabular-nums text-champagne">
                    {step.num}
                  </span>
                  <div>
                    <div className="text-[15px] font-semibold text-parchment">{step.title}</div>
                    <p className="mt-1 text-[13px] leading-relaxed text-stone">{step.body}</p>
                  </div>
                </li>
              ))}
            </ol>

            {/* Demonstration-only sample outcome logger */}
            <form
              onSubmit={handleLogPreviewOutcome}
              className="space-y-3 border-t border-outline pt-5"
              aria-label="Preview logging a sample hearing outcome"
            >
              <div className="font-mono text-xs font-medium tracking-[0.1em] text-champagne uppercase">
                Try Preview: Log Sample Outcome
              </div>
              <p className="text-[13px] text-stone">
                Demonstration-only control updating row 1 in browser memory (no backend write).
              </p>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-12">
                <input
                  type="text"
                  value={outcomeDraft}
                  onChange={(e) => setOutcomeDraft(e.target.value)}
                  placeholder="e.g., Adjourned for final reply"
                  aria-label="Sample hearing outcome note"
                  className="min-h-[42px] rounded-[2px] border border-outline-strong bg-obsidian/92 px-3 text-[14px] text-parchment placeholder:text-stone/75 focus:border-champagne sm:col-span-7"
                />
                <input
                  type="date"
                  value={nextDateDraft}
                  onChange={(e) => setNextDateDraft(e.target.value)}
                  aria-label="Sample next hearing date"
                  className="min-h-[42px] rounded-[2px] border border-outline-strong bg-obsidian/92 px-3 font-mono text-[13px] text-parchment focus:border-champagne sm:col-span-5"
                />
              </div>
              <button
                type="submit"
                className="vd-btn min-h-[40px] rounded-[2px] border border-champagne px-4 text-xs font-semibold tracking-[0.06em] text-champagne uppercase hover:bg-champagne hover:text-on-champagne"
              >
                Update Sample Row
              </button>
              {logMessage && (
                <p role="status" aria-live="polite" className="text-[13px] text-parchment-muted">
                  {logMessage}
                </p>
              )}
            </form>
          </div>

          <div className="vd-reveal-right order-1 border-t-2 border-champagne border-b border-b-outline bg-charcoal/90 backdrop-blur-[2px] lg:order-2 lg:col-span-7">
            {/* Header + interactive filter tabs */}
            <div className="flex flex-wrap items-end justify-between gap-4 border-b border-outline bg-obsidian-deep/80 px-6 py-4">
              <div>
                <span className="font-mono text-xs font-semibold tracking-[0.12em] text-champagne uppercase">
                  Hearing Schedule &amp; Case Log
                </span>
                <p className="mt-0.5 text-[13px] text-stone">
                  Fictional sample cause list · Toggle brief readiness below
                </p>
              </div>
              <div role="tablist" aria-label="Filter sample hearings" className="flex gap-5">
                {HEARING_FILTERS.map((f) => {
                  const active = hearingFilter === f.key;
                  return (
                    <button
                      key={f.key}
                      type="button"
                      role="tab"
                      aria-selected={active}
                      onClick={() => {
                        setHearingFilter(f.key);
                        setManualHearingLock(true);
                        setActiveHearingIdx(0);
                      }}
                      className={`vd-btn relative min-h-[36px] whitespace-nowrap font-mono text-xs font-medium ${
                        active ? 'text-champagne' : 'text-stone hover:text-parchment'
                      }`}
                    >
                      {f.label}
                      {active && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-x-0 bottom-0 h-[1.5px] bg-champagne"
                        />
                      )}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Chronological interactive rows with vertical scroll-linked progress rail */}
            <div className="relative">
              <div
                aria-hidden="true"
                className="pointer-events-none absolute top-0 bottom-0 left-0 w-[2px] bg-outline-subtle"
              >
                <div
                  className="h-full w-full origin-top bg-champagne"
                  style={{ transform: `scaleY(${railScaleY.toFixed(4)})` }}
                />
              </div>

              <div className="divide-y divide-outline">
                {filteredHearings.map((item, idx) => {
                  const isActiveRow = idx === safeActiveIdx;
                  const isPrepared = Boolean(preparedMap[item.id]);
                  return (
                    <div
                      key={item.id}
                      onClick={() => {
                        setManualHearingLock(true);
                        setActiveHearingIdx(idx);
                      }}
                      className={`vd-reveal relative grid cursor-pointer grid-cols-1 gap-4 px-6 py-5 transition-colors duration-200 sm:grid-cols-12 sm:items-start ${
                        isActiveRow ? 'bg-charcoal-elevated/95' : 'hover:bg-charcoal-elevated/45'
                      }`}
                      style={{ '--vd-delay': `${idx * 65}ms` } as React.CSSProperties}
                    >
                      {isActiveRow && (
                        <span
                          aria-hidden="true"
                          className="absolute inset-y-0 left-0 w-[2px] bg-champagne"
                        />
                      )}

                      <div className="sm:col-span-3">
                        <div
                          className={`font-mono text-[13px] font-semibold tabular-nums ${
                            isActiveRow ? 'text-champagne' : 'text-parchment'
                          }`}
                        >
                          {item.date}
                        </div>
                        <div className="mt-0.5 font-mono text-xs tabular-nums text-stone">
                          {item.time} · {item.courtroom}
                        </div>
                      </div>

                      <div className="sm:col-span-6">
                        <div className="font-mono text-xs text-stone">{item.caseNumber}</div>
                        <div className="mt-0.5 text-[15px] font-semibold text-parchment">
                          {item.purpose}
                        </div>
                        <p className="mt-1 text-[13px] leading-relaxed text-parchment-muted">
                          {item.counsel} · {item.clerkNote}
                        </p>
                      </div>

                      <div className="flex flex-wrap items-center justify-between gap-2 sm:col-span-3 sm:flex-col sm:items-end">
                        <span
                          className={`font-mono text-xs font-medium uppercase ${
                            item.statusLabel === 'Upcoming' || item.statusLabel === 'Same-Morning Note'
                              ? 'text-champagne'
                              : 'text-stone'
                          }`}
                        >
                          {item.statusLabel}
                        </span>

                        <button
                          type="button"
                          aria-pressed={isPrepared}
                          onClick={(e) => {
                            e.stopPropagation();
                            setPreparedMap((prev) => ({ ...prev, [item.id]: !prev[item.id] }));
                          }}
                          className={`vd-btn inline-flex min-h-[32px] items-center gap-1.5 font-mono text-[11px] ${
                            isPrepared ? 'text-success' : 'text-stone hover:text-parchment'
                          }`}
                        >
                          <Check
                            className={`h-3.5 w-3.5 ${isPrepared ? 'opacity-100' : 'opacity-35'}`}
                            aria-hidden="true"
                          />
                          <span>{isPrepared ? 'Brief Ready' : 'Mark Ready'}</span>
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* Selected Hearing Optical Crossfade Detail Bar */}
            {selectedHearing && (
              <div
                key={`detail-${selectedHearing.id}`}
                className="vd-state-fade border-t border-outline bg-obsidian/70 px-6 py-4"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-mono text-[11px] font-semibold tracking-[0.08em] text-champagne uppercase">
                    Selected Listing · {selectedHearing.caseNumber}
                  </span>
                  <span className="font-mono text-[11px] text-stone">
                    {selectedHearing.counsel}
                  </span>
                </div>
                <p className="mt-1 text-[13px] leading-relaxed text-parchment-muted">
                  {selectedHearing.clerkNote}
                </p>
              </div>
            )}

            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-outline bg-obsidian-deep/82 px-6 py-3.5 text-[13px] text-stone">
              <div className="flex flex-wrap items-center gap-3">
                <span>
                  {!manualHearingLock && isDesktop && !reducedMotion
                    ? 'Active row follows scroll position · Click any row to lock'
                    : 'Sample demonstration schedule'}
                </span>
                {manualHearingLock && isDesktop && !reducedMotion && (
                  <button
                    type="button"
                    onClick={() => setManualHearingLock(false)}
                    className="font-mono text-[11px] text-champagne underline underline-offset-4 hover:text-parchment"
                  >
                    Resume scroll sync
                  </button>
                )}
              </div>
              <button
                type="button"
                onClick={onOpenLogin}
                className="vd-btn font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase hover:text-parchment"
              >
                Open Live App →
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
