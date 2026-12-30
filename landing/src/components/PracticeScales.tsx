import { useRef } from 'react';
import { PRACTICE_SCALES } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

const ROMAN_NUMERALS = ['I.', 'II.', 'III.'] as const;

export function PracticeScales() {
  const sectionRef = useRef<HTMLElement>(null);

  return (
    <section
      id="who-it-is-for"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_2_study"
        containerRef={sectionRef}
        variant="right"
        imageOpacityClass="opacity-50"
        parallaxDistance={28}
      />

      <div className="relative z-10 mx-auto max-w-7xl px-5 sm:px-6 lg:px-10">
        <div className="grid grid-cols-1 items-end gap-6 pb-8 lg:grid-cols-12">
          <div className="vd-reveal-left lg:col-span-7">
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 07 · Practice Scales
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              <span className="vd-text-mask">
                <span className="vd-text-mask-inner">
                  Designed around the way legal professionals work.
                </span>
              </span>
            </h2>
          </div>
          <div className="vd-reveal-right lg:col-span-5 lg:text-right">
            <p className="max-w-[42ch] text-[15px] leading-relaxed text-parchment-muted lg:ml-auto">
              Structured for solo chambers, collaborative counsel teams, and multi-matter law firms.
            </p>
          </div>
        </div>

        <div className="vd-hairline-draw h-px w-full bg-outline-strong" aria-hidden="true" />

        {/* Open typographic 3-column editorial split with Roman numerals */}
        <div className="grid grid-cols-1 divide-y divide-outline border-b border-outline lg:grid-cols-3 lg:divide-x lg:divide-y-0">
          {PRACTICE_SCALES.map((scale, idx) => (
            <article
              key={scale.title}
              className={`vd-reveal flex flex-col justify-between px-1 py-9 lg:px-8 lg:py-11 ${
                scale.featured ? 'bg-charcoal/76 backdrop-blur-[2px]' : 'bg-obsidian/28'
              }`}
              style={{ '--vd-delay': `${idx * 90}ms` } as React.CSSProperties}
            >
              <div>
                <div className="flex items-baseline justify-between gap-3 border-b border-outline-subtle pb-4">
                  <div className="flex items-baseline gap-3">
                    <span className="font-display text-[24px] leading-none text-champagne">
                      {ROMAN_NUMERALS[idx] ?? `${idx + 1}.`}
                    </span>
                    <span className="font-mono text-xs font-semibold tracking-[0.1em] text-champagne uppercase">
                      {scale.category}
                    </span>
                  </div>
                  <span className="font-mono text-xs tabular-nums text-stone">
                    {scale.sizeLabel}
                  </span>
                </div>

                <h3 className="mt-6 font-display text-[32px] leading-tight text-parchment">
                  {scale.title}
                </h3>

                <p className="mt-3 text-[15px] leading-[1.68] text-parchment-muted">
                  {scale.desc}
                </p>
              </div>

              <ul className="mt-8 space-y-2.5 border-t border-outline-subtle pt-5 text-[14px] text-parchment">
                {scale.points.map((point) => (
                  <li key={point} className="flex items-baseline gap-2.5">
                    <span className="text-champagne" aria-hidden="true">—</span>
                    <span>{point}</span>
                  </li>
                ))}
              </ul>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
