import { useCallback, useRef, useState, type CSSProperties } from 'react';
import { ArrowRight } from 'lucide-react';
import { BRAND_INFO, COMPARISON_ROWS } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';
import { usePrefersReducedMotion, useStickyRunwayProgress } from '../web/useScrollStorytelling';

export function ComparisonLedger() {
  const sectionRef = useRef<HTMLElement>(null);
  const ledgerRef = useRef<HTMLDivElement>(null);
  const reducedMotion = usePrefersReducedMotion();
  const [bridgeProgress, setBridgeProgress] = useState(0);

  // Scroll-scrubbed manual-to-digital transition line & row focus (both columns always stay readable)
  const onProgress = useCallback((p: number) => setBridgeProgress(p), []);
  useStickyRunwayProgress(ledgerRef, onProgress, !reducedMotion);

  const activeRowIndex = reducedMotion
    ? -1
    : Math.min(COMPARISON_ROWS.length - 1, Math.floor(bridgeProgress * COMPARISON_ROWS.length));

  return (
    <section
      id="problem-solution"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_4_comparison"
        containerRef={sectionRef}
        variant="balanced"
        imageOpacityClass="opacity-48"
        parallaxDistance={24}
      />

      <div className="relative z-10 mx-auto max-w-7xl px-5 sm:px-6 lg:px-10">
        <div className="grid grid-cols-1 items-end gap-6 pb-8 lg:grid-cols-12">
          <div className="vd-reveal-left lg:col-span-7">
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 03 · Manual Practice vs. Digital Clarity
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              Respecting chamber discipline, without the paper chase.
            </h2>
          </div>

          <div className="vd-reveal-right lg:col-span-5 lg:text-right">
            <p className="max-w-[46ch] text-[15px] leading-relaxed text-parchment-muted lg:ml-auto">
              Traditional legal practice relies on careful habits built over decades.{' '}
              {BRAND_INFO.productName} preserves that rigor while replacing scattered manual lookups
              with one structured workspace.
            </p>
          </div>
        </div>

        <div className="vd-hairline-draw h-px w-full bg-champagne/55" aria-hidden="true" />

        {/* Broadsheet open editorial ledger with subtle scroll-scrubbed manual-to-digital bridge */}
        <div ref={ledgerRef} className="mt-2">
          <div className="hidden grid-cols-12 items-center border-b border-outline-strong py-4 lg:grid">
            <div className="col-span-1 font-mono text-xs font-medium tracking-[0.12em] text-stone uppercase">
              No.
            </div>
            <div className="col-span-5 pr-8 font-mono text-xs font-medium tracking-[0.12em] text-parchment-muted uppercase">
              Traditional Chambers Practice
            </div>
            <div className="col-span-6 flex items-center justify-between pl-8 font-mono text-xs font-semibold tracking-[0.12em] text-champagne uppercase">
              <span>With {BRAND_INFO.productName}</span>
              <span className="text-[11px] font-normal text-stone">
                Aligned workflow comparison
              </span>
            </div>
          </div>

          <div className="divide-y divide-outline">
            {COMPARISON_ROWS.map((row, idx) => {
              const isHighlighted = idx === activeRowIndex;
              return (
                <div
                  key={row.number}
                  style={{ '--vd-delay': `${idx * 85}ms` } as CSSProperties}
                  className={`vd-reveal grid grid-cols-1 px-2 py-7 transition-colors duration-200 lg:grid-cols-12 lg:px-3 lg:py-8 ${
                    isHighlighted ? 'bg-charcoal/70' : 'hover:bg-charcoal/45'
                  }`}
                >
                  <div className="mb-3 flex items-center gap-2 lg:col-span-1 lg:mb-0 lg:items-start lg:pt-1">
                    <span
                      className={`font-mono text-sm font-semibold tabular-nums transition-colors duration-200 ${
                        isHighlighted ? 'text-champagne' : 'text-stone'
                      }`}
                    >
                      {row.number}
                    </span>
                  </div>

                  {/* Both sides remain clearly visible and readable at all times */}
                  <div className="pb-5 lg:col-span-5 lg:border-r lg:border-outline-strong lg:pr-8 lg:pb-0">
                    <div className="mb-1.5 font-mono text-[11px] font-medium tracking-[0.12em] text-stone uppercase lg:hidden">
                      Traditional Chambers Practice
                    </div>
                    <h3 className="font-display text-[26px] leading-snug text-parchment/90">
                      {row.manualTitle}
                    </h3>
                    <p className="mt-2 max-w-[48ch] text-[15px] leading-relaxed text-parchment-muted/90">
                      {row.manualDesc}
                    </p>
                  </div>

                  <div className="relative border-t border-outline-subtle pt-5 lg:col-span-6 lg:border-t-0 lg:pt-0 lg:pl-8">
                    <ArrowRight
                      aria-hidden="true"
                      className={`hidden h-4 w-4 text-champagne transition-transform duration-300 lg:absolute lg:-left-[9px] lg:top-2 lg:block lg:bg-obsidian ${
                        isHighlighted ? 'translate-x-0.5 opacity-100' : 'opacity-45'
                      }`}
                    />
                    <div className="mb-1.5 font-mono text-[11px] font-semibold tracking-[0.12em] text-champagne uppercase lg:hidden">
                      With {BRAND_INFO.productName}
                    </div>
                    <h3 className="font-display text-[26px] leading-snug text-parchment">
                      {row.digitalTitle}
                    </h3>
                    <p className="mt-2 max-w-[52ch] text-[15px] leading-relaxed text-parchment/95">
                      {row.digitalDesc}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
