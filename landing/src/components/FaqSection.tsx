import { useRef, useState } from 'react';
import { Plus } from 'lucide-react';
import { FAQ_ENTRIES } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

export function FaqSection() {
  const sectionRef = useRef<HTMLElement>(null);
  const [openId, setOpenId] = useState<string | null>(FAQ_ENTRIES[0]?.id ?? null);

  return (
    <section
      id="faq"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_8_alcove"
        containerRef={sectionRef}
        variant="balanced"
        imageOpacityClass="opacity-32"
        parallaxDistance={20}
      />

      <div className="relative z-10 mx-auto max-w-4xl px-5 sm:px-6 lg:px-10">
        <div className="vd-reveal mb-12">
          <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
            § 11 · Common Questions
          </p>
          <h2 className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment">
            <span className="vd-text-mask">
              <span className="vd-text-mask-inner">Common Questions</span>
            </span>
          </h2>
          <p className="mt-3 max-w-[58ch] text-[16px] leading-[1.65] text-parchment-muted">
            Practical answers on chamber suitability, document organization, hearing schedules,
            onboarding, and security.
          </p>
        </div>

        <div className="vd-hairline-draw h-px w-full bg-outline-strong" aria-hidden="true" />

        {/* Accessible hairline-ruled accordion with smooth CSS grid-row expansion */}
        <div className="divide-y divide-outline border-b border-outline-strong">
          {FAQ_ENTRIES.map((entry, idx) => {
            const isOpen = openId === entry.id;
            const panelId = `vd-faq-panel-${entry.id}`;
            const triggerId = `vd-faq-trigger-${entry.id}`;

            return (
              <div
                key={entry.id}
                className="vd-reveal py-1"
                style={{ '--vd-delay': `${idx * 55}ms` } as React.CSSProperties}
              >
                <h3>
                  <button
                    id={triggerId}
                    type="button"
                    aria-expanded={isOpen}
                    aria-controls={panelId}
                    onClick={() => setOpenId((prev) => (prev === entry.id ? null : entry.id))}
                    className="group flex min-h-[64px] w-full items-center justify-between gap-6 py-4 text-left transition-colors duration-150 focus-visible:outline-2 focus-visible:outline-champagne"
                  >
                    <span className="flex items-baseline gap-4">
                      <span className="shrink-0 font-mono text-xs tabular-nums text-champagne">
                        {String(idx + 1).padStart(2, '0')}
                      </span>
                      <span
                        className={`font-display text-[23px] leading-snug transition-colors duration-150 sm:text-[26px] ${
                          isOpen
                            ? 'text-champagne'
                            : 'text-parchment group-hover:text-champagne'
                        }`}
                      >
                        {entry.question}
                      </span>
                    </span>
                    <Plus
                      className={`h-5 w-5 shrink-0 text-champagne transition-transform duration-[280ms] ease-out ${
                        isOpen ? 'rotate-45' : 'rotate-0'
                      }`}
                      aria-hidden="true"
                    />
                  </button>
                </h3>

                <div
                  id={panelId}
                  role="region"
                  aria-labelledby={triggerId}
                  data-open={isOpen}
                  className="vd-accordion-panel"
                >
                  <div className="vd-accordion-inner">
                    <div className="pb-6 pl-8 pr-6 sm:pl-10">
                      <p className="max-w-[65ch] text-[15px] leading-[1.72] text-parchment-muted">
                        {entry.answer}
                      </p>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
