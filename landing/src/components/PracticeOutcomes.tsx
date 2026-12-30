import { useRef } from 'react';
import { PRACTICE_OUTCOMES } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

export function PracticeOutcomes() {
  const sectionRef = useRef<HTMLElement>(null);

  return (
    <section
      id="benefits"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-24"
    >
      <SceneBackdrop
        scene="image_5_desk"
        containerRef={sectionRef}
        variant="left"
        imageOpacityClass="opacity-44"
        parallaxDistance={24}
      />

      <div className="relative z-10 mx-auto grid max-w-7xl grid-cols-1 gap-10 px-5 sm:px-6 lg:grid-cols-12 lg:gap-14 lg:px-10">
        <div className="vd-reveal-left lg:col-span-5">
          <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
            § 08 · Practice Outcomes
          </p>
          <h2
            className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
            style={{ textWrap: 'balance' }}
          >
            <span className="vd-text-mask">
              <span className="vd-text-mask-inner">More clarity. Less administrative work.</span>
            </span>
          </h2>
          <p className="mt-4 max-w-[46ch] text-[15px] leading-[1.68] text-parchment-muted">
            Every module is designed to bring order to routine chamber administration so advocates
            can devote greater attention to legal preparation and advocacy.
          </p>
        </div>

        <div className="lg:col-span-7">
          <div className="vd-hairline-draw h-px w-full bg-outline-strong" aria-hidden="true" />
          <ol>
            {PRACTICE_OUTCOMES.map((outcome, idx) => (
              <li
                key={outcome}
                className="vd-reveal"
                style={{ '--vd-delay': `${idx * 75}ms` } as React.CSSProperties}
              >
                <div className="flex items-baseline gap-5 py-4.5 transition-colors duration-150 hover:text-champagne">
                  <span className="font-mono text-xs font-semibold tabular-nums text-champagne">
                    0{idx + 1}
                  </span>
                  <span className="font-display text-[26px] leading-snug text-parchment">
                    {outcome}
                  </span>
                </div>
                <div
                  className="vd-hairline-draw h-px w-full bg-outline"
                  style={{ '--vd-delay': `${idx * 75 + 90}ms` } as React.CSSProperties}
                  aria-hidden="true"
                />
              </li>
            ))}
          </ol>
        </div>
      </div>
    </section>
  );
}
