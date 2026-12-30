import { useCallback, useRef, useState } from 'react';
import { WALKTHROUGH_STEPS } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';
import { useMediaQuery, usePrefersReducedMotion, useStickyRunwayProgress } from '../web/useScrollStorytelling';

/**
 * § 06 Onboarding & Daily Rhythm.
 * Desktop uses a genuine sticky scroll-linked runway: scrolling downward advances
 * Step 01 → 04 continuously and scrolling upward reverses Step 04 → 01 seamlessly.
 * Zero scroll hijacking. Clicking any step jumps smoothly and remains accessible on mobile.
 */
export function OnboardingWalkthrough() {
  const sectionRef = useRef<HTMLElement>(null);
  const runwayRef = useRef<HTMLDivElement>(null);
  const reducedMotion = usePrefersReducedMotion();
  const isDesktop = useMediaQuery('(min-width: 1024px)');
  const enableStickyScroll = isDesktop && !reducedMotion;

  const [activeIndex, setActiveIndex] = useState(0);
  const [scrollProgress, setScrollProgress] = useState(0);

  const handleProgress = useCallback((progress: number) => {
    setScrollProgress(progress);
    const stepIdx = Math.min(
      WALKTHROUGH_STEPS.length - 1,
      Math.max(0, Math.floor(progress * WALKTHROUGH_STEPS.length * 0.999))
    );
    setActiveIndex(stepIdx);
  }, []);

  useStickyRunwayProgress(runwayRef, handleProgress, enableStickyScroll);

  const currentStep = WALKTHROUGH_STEPS[activeIndex];
  const barScale = enableStickyScroll
    ? Math.max(0.25, Math.min(1, 0.25 + scrollProgress * 0.75))
    : (activeIndex + 1) / WALKTHROUGH_STEPS.length;

  const handleSelectStep = (idx: number) => {
    setActiveIndex(idx);
    if (enableStickyScroll && runwayRef.current) {
      const rect = runwayRef.current.getBoundingClientRect();
      const vh = window.innerHeight || 800;
      const scrollable = Math.max(1, rect.height - vh * 0.72);
      const targetProgress = (idx + 0.35) / WALKTHROUGH_STEPS.length;
      const targetTop = window.scrollY + rect.top - vh * 0.14 + scrollable * targetProgress;
      window.scrollTo({ top: targetTop, behavior: 'smooth' });
    }
  };

  return (
    <section
      id="how-it-works"
      ref={sectionRef}
      className="relative border-b border-outline bg-obsidian"
    >
      <SceneBackdrop
        scene="image_6_corridor"
        containerRef={sectionRef}
        variant="right"
        imageOpacityClass="opacity-48"
        parallaxDistance={28}
      />

      {/* Sticky runway on desktop (tightened to 155vh for zero dead space), compact block on mobile/reduced motion */}
      <div
        ref={runwayRef}
        className={`relative z-10 ${enableStickyScroll ? 'lg:min-h-[155vh]' : ''}`}
      >
        <div
          className={`mx-auto max-w-7xl px-5 py-20 sm:px-6 lg:px-10 ${
            enableStickyScroll ? 'lg:sticky lg:top-[84px] lg:py-16' : 'lg:py-24'
          }`}
        >
          <div className="mb-8 flex flex-wrap items-end justify-between gap-4 pb-4">
            <div className="vd-reveal-left">
              <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
                § 06 · Onboarding &amp; Daily Rhythm
              </p>
              <h2
                className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
                style={{ textWrap: 'balance' }}
              >
                <span className="vd-text-mask">
                  <span className="vd-text-mask-inner">
                    From your first case to your everyday workflow.
                  </span>
                </span>
              </h2>
            </div>

            <div className="vd-reveal-right flex items-center gap-4">
              <span className="hidden font-mono text-xs text-stone sm:inline">
                {enableStickyScroll ? 'Scroll or select step' : 'Select step'}
              </span>
              <span className="font-mono text-sm font-semibold tabular-nums text-champagne">
                Step 0{activeIndex + 1} / 04
              </span>
            </div>
          </div>

          {/* Continuous scroll-scrubbed horizontal hairline progress bar (zero lag during scroll) */}
          <div className="mb-8 h-[2px] w-full bg-outline" aria-hidden="true">
            <div
              className={`h-full w-full origin-left bg-champagne ${
                enableStickyScroll ? '' : 'transition-transform duration-200 ease-out'
              }`}
              style={{ transform: `scaleX(${barScale.toFixed(4)})` }}
            />
          </div>

          {/* Open connected 4-step selector + stage folio */}
          <div className="border-y border-outline bg-charcoal/88 backdrop-blur-[2px]">
            <div
              role="tablist"
              aria-label="VakeelDesk onboarding steps"
              className="grid grid-cols-1 divide-y divide-outline border-b border-outline sm:grid-cols-2 lg:grid-cols-4 lg:divide-x lg:divide-y-0"
            >
              {WALKTHROUGH_STEPS.map((step, idx) => {
                const active = idx === activeIndex;
                return (
                  <button
                    key={step.code}
                    type="button"
                    role="tab"
                    aria-selected={active}
                    onClick={() => handleSelectStep(idx)}
                    className={`vd-btn relative px-6 py-5 text-left ${
                      active
                        ? 'bg-charcoal-elevated/95 text-parchment'
                        : 'text-stone hover:bg-charcoal-elevated/45 hover:text-parchment'
                    }`}
                  >
                    <div
                      className={`font-mono text-xs font-medium tabular-nums tracking-[0.06em] uppercase ${
                        active ? 'text-champagne' : 'text-stone'
                      }`}
                    >
                      {step.code}
                    </div>
                    <div className="mt-1.5 text-[15px] font-semibold leading-snug text-parchment">
                      {step.title}
                    </div>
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
              key={currentStep.code}
              role="tabpanel"
              className="vd-state-fade grid grid-cols-1 lg:grid-cols-12"
            >
              <div className="px-6 py-8 sm:px-9 sm:py-10 lg:col-span-7">
                <div className="flex flex-wrap items-baseline gap-3">
                  <span className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                    {currentStep.eyebrow}
                  </span>
                  <span aria-hidden="true" className="text-outline-strong">·</span>
                  <span className="font-mono text-xs text-stone uppercase">{currentStep.badge}</span>
                </div>
                <h3 className="mt-4 font-display text-[clamp(1.9rem,3.2vw,2.6rem)] leading-[1.1] text-parchment">
                  {currentStep.title}
                </h3>
                <p className="mt-3.5 max-w-[56ch] text-[16px] leading-[1.68] text-parchment-muted">
                  {currentStep.desc}
                </p>
              </div>

              <dl className="divide-y divide-outline border-t border-outline bg-obsidian-deep/64 lg:col-span-5 lg:border-t-0 lg:border-l">
                <div className="flex flex-col justify-center px-6 py-6 sm:px-8">
                  <dt className="font-mono text-xs tracking-[0.1em] text-stone uppercase">
                    {currentStep.fieldOneLabel}
                  </dt>
                  <dd className="mt-1.5 font-mono text-[15px] font-semibold text-parchment">
                    {currentStep.fieldOneValue}
                  </dd>
                </div>
                <div className="flex flex-col justify-center px-6 py-6 sm:px-8">
                  <dt className="font-mono text-xs tracking-[0.1em] text-stone uppercase">
                    {currentStep.fieldTwoLabel}
                  </dt>
                  <dd className="mt-1.5 font-mono text-[15px] font-semibold text-champagne">
                    {currentStep.fieldTwoValue}
                  </dd>
                </div>
              </dl>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
