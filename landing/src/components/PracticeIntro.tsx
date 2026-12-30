import { useRef, type CSSProperties } from 'react';
import { ArrowDown, ArrowRight } from 'lucide-react';
import { BRAND_INFO } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';
import { useParallaxTransform, usePrefersReducedMotion } from '../web/useScrollStorytelling';

interface PracticeIntroProps {
  onOpenLogin: () => void;
}

const PILLARS = [
  { num: '01', title: 'Case Records', desc: 'Case numbers, court names, stages, and complete matter history.' },
  { num: '02', title: 'Client Profiles', desc: 'Structured contact details, linked matters, and briefing logs.' },
  { num: '03', title: 'Hearing Dates', desc: 'Upcoming court appearances organized chronologically.' },
  { num: '04', title: 'Legal Documents', desc: 'Pleadings, orders, and case files linked directly to matters.' },
] as const;

export function PracticeIntro({ onOpenLogin }: PracticeIntroProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const sheetRef = useRef<HTMLElement>(null);
  const reducedMotion = usePrefersReducedMotion();

  useParallaxTransform(sectionRef, sheetRef, {
    distancePx: 18,
    disabled: reducedMotion,
  });

  return (
    <section
      id="introduction"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_3_library"
        containerRef={sectionRef}
        variant="left"
        imageOpacityClass="opacity-62"
        parallaxDistance={30}
      />

      <div className="relative z-10 mx-auto grid max-w-7xl grid-cols-1 items-center gap-12 px-5 sm:px-6 lg:grid-cols-12 lg:gap-14 lg:px-10">
        {/* Narrative column: directional split from left + staggered pillars */}
        <div className="vd-reveal-left space-y-8 lg:col-span-5">
          <div>
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 02 · Centralized Practice Management
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              Your legal practice. Connected.
            </h2>
            <p className="mt-5 max-w-[54ch] text-[16px] leading-[1.68] text-parchment/92">
              Replace disconnected diaries, folders, and spreadsheets with one structured workspace—linking
              every case record to its client profile, hearing dates, documents, and daily follow-up tasks.
            </p>
          </div>

          <div className="grid grid-cols-1 gap-x-8 gap-y-6 border-t border-outline-strong pt-6 sm:grid-cols-2">
            {PILLARS.map((pillar, idx) => (
              <div
                key={pillar.num}
                style={{ '--vd-delay': `${idx * 85}ms` } as CSSProperties}
                className="vd-reveal"
              >
                <div className="flex items-baseline gap-2.5">
                  <span className="font-mono text-xs font-semibold tabular-nums text-champagne">
                    {pillar.num}
                  </span>
                  <h3 className="text-[14px] font-semibold text-parchment">{pillar.title}</h3>
                </div>
                <p className="mt-1.5 text-[14px] leading-relaxed text-parchment-muted">
                  {pillar.desc}
                </p>
              </div>
            ))}
          </div>

          <a
            href="#features"
            className="vd-btn group inline-flex min-h-[44px] items-center gap-2 border-b border-champagne/75 pb-1 font-mono text-xs font-semibold tracking-[0.1em] text-champagne uppercase hover:border-parchment hover:text-parchment"
          >
            <span>Inspect Practice Modules</span>
            <ArrowDown
              className="h-3.5 w-3.5 transition-transform duration-150 group-hover:translate-y-0.5"
              aria-hidden="true"
            />
          </a>
        </div>

        {/* Crisp native-HTML Daily Practice Overview sheet: directional split from right + subtle scroll movement */}
        <div className="vd-reveal-right lg:col-span-7">
          <figure
            ref={sheetRef}
            className="overflow-hidden border border-outline-strong bg-charcoal/95 will-change-transform"
          >
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-outline bg-obsidian-deep/90 px-5 py-3.5 sm:px-6">
              <div className="flex items-center gap-2 text-xs">
                <span className="font-semibold tracking-[0.04em] text-parchment">
                  {BRAND_INFO.productName}
                </span>
                <span className="text-outline-strong" aria-hidden="true">/</span>
                <span className="font-mono text-champagne">Daily Practice Overview</span>
              </div>
              <span className="font-mono text-xs tabular-nums text-stone">
                Sample · 13 Jan 2027
              </span>
            </div>

            <div className="grid grid-cols-2 divide-x divide-y divide-outline border-b border-outline bg-charcoal-elevated/60 sm:grid-cols-4 sm:divide-y-0">
              <div className="px-5 py-5">
                <div className="font-mono text-[11px] tracking-[0.1em] text-stone uppercase">
                  Active Matters
                </div>
                <div className="mt-1.5 font-display text-[36px] leading-none tabular-nums text-parchment">
                  18
                </div>
              </div>
              <div className="bg-charcoal-elevated px-5 py-5">
                <div className="font-mono text-[11px] font-medium tracking-[0.1em] text-champagne uppercase">
                  Hearings (7d)
                </div>
                <div className="mt-1.5 font-display text-[36px] leading-none tabular-nums text-champagne">
                  04
                </div>
              </div>
              <div className="px-5 py-5">
                <div className="font-mono text-[11px] tracking-[0.1em] text-stone uppercase">
                  Pending Tasks
                </div>
                <div className="mt-1.5 font-display text-[36px] leading-none tabular-nums text-parchment">
                  06
                </div>
              </div>
              <div className="px-5 py-5">
                <div className="font-mono text-[11px] tracking-[0.1em] text-stone uppercase">
                  Indexed Filings
                </div>
                <div className="mt-1.5 font-display text-[36px] leading-none tabular-nums text-parchment">
                  142
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 divide-y divide-outline md:grid-cols-12 md:divide-x md:divide-y-0">
              <div className="md:col-span-7">
                <div className="flex items-center justify-between border-b border-outline-subtle bg-obsidian-deep/50 px-5 py-3 font-mono text-[11px] font-medium tracking-[0.1em] text-stone uppercase">
                  <span>Upcoming Court Appearances</span>
                  <span className="text-champagne">Stage</span>
                </div>
                <div className="divide-y divide-outline-subtle">
                  <div className="flex items-baseline justify-between gap-4 bg-charcoal-elevated/80 px-5 py-4">
                    <div className="min-w-0">
                      <div className="font-mono text-xs font-medium tabular-nums text-champagne">
                        14 Jan · Court 06
                      </div>
                      <div className="mt-0.5 truncate text-[14px] font-semibold text-parchment">
                        CS (Comm) 412/2026 — Mehta Textiles
                      </div>
                    </div>
                    <span className="shrink-0 font-mono text-xs font-medium text-champagne uppercase">
                      Arguments
                    </span>
                  </div>
                  <div className="flex items-baseline justify-between gap-4 px-5 py-4">
                    <div className="min-w-0">
                      <div className="font-mono text-xs tabular-nums text-stone">
                        21 Jan · Commercial Div.
                      </div>
                      <div className="mt-0.5 truncate text-[14px] font-medium text-parchment">
                        Arb. P. 118/2026 — Narmada Infra
                      </div>
                    </div>
                    <span className="shrink-0 font-mono text-xs text-stone uppercase">
                      Pleadings
                    </span>
                  </div>
                  <div className="flex items-baseline justify-between gap-4 px-5 py-4">
                    <div className="min-w-0">
                      <div className="font-mono text-xs tabular-nums text-stone">
                        03 Feb · Principal Bench
                      </div>
                      <div className="mt-0.5 truncate text-[14px] font-medium text-parchment">
                        WP (C) 894/2026 — K. Subramanian
                      </div>
                    </div>
                    <span className="shrink-0 font-mono text-xs text-stone uppercase">
                      Evidence
                    </span>
                  </div>
                </div>
              </div>

              <div className="bg-obsidian-deep/40 md:col-span-5">
                <div className="flex items-center justify-between border-b border-outline-subtle bg-obsidian-deep/50 px-5 py-3 font-mono text-[11px] font-medium tracking-[0.1em] text-stone uppercase">
                  <span>Chamber Queue</span>
                  <span className="text-champagne">3 Due</span>
                </div>
                <div className="divide-y divide-outline-subtle px-5">
                  <div className="py-4">
                    <div className="flex items-baseline justify-between gap-2">
                      <span className="text-[14px] font-medium text-parchment">Verify Reply Affidavit</span>
                      <span className="shrink-0 font-mono text-xs font-semibold text-champagne">Today</span>
                    </div>
                    <div className="mt-1 font-mono text-xs text-stone">Folio 48–72 · Adv. Nair</div>
                  </div>
                  <div className="py-4">
                    <div className="flex items-baseline justify-between gap-2">
                      <span className="text-[14px] font-medium text-parchment">Index Rejoinder Bundle</span>
                      <span className="shrink-0 font-mono text-xs text-stone">16 Jan</span>
                    </div>
                    <div className="mt-1 font-mono text-xs text-stone">Arb. P. 118 · Clerk</div>
                  </div>
                  <div className="py-4">
                    <div className="flex items-baseline justify-between gap-2">
                      <span className="text-[14px] font-medium text-parchment">Confirm Certified Copy</span>
                      <span className="shrink-0 font-mono text-xs text-stone">20 Jan</span>
                    </div>
                    <div className="mt-1 font-mono text-xs text-stone">WP (C) 894 · Registry</div>
                  </div>
                </div>
              </div>
            </div>

            <figcaption className="flex flex-wrap items-center justify-between gap-3 border-t border-outline bg-obsidian-deep/90 px-5 py-3.5 text-[13px] text-stone sm:px-6">
              <span>Illustrative demonstration layout with fictional sample counts.</span>
              <button
                type="button"
                onClick={onOpenLogin}
                className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase hover:text-parchment"
              >
                <span>Open App</span>
                <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            </figcaption>
          </figure>
        </div>
      </div>
    </section>
  );
}
