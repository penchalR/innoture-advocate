import { useEffect, useRef, useState } from 'react';
import { ArrowDown, ArrowRight, Pause, Play } from 'lucide-react';
import { HERO_REEL_SLIDES, SCENE_ASSETS } from '../assets/registry';
import { BRAND_INFO } from '../core/fixtures';
import { useParallaxTransform, usePrefersReducedMotion } from '../web/useScrollStorytelling';

interface HeroSectionProps {
  onRequestDemo: () => void;
  onOpenLogin: () => void;
}

const SLIDE_DURATION_MS = 6500;

export function HeroSection({ onRequestDemo, onOpenLogin }: HeroSectionProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const bgParallaxRef = useRef<HTMLDivElement>(null);
  const reducedMotion = usePrefersReducedMotion();

  const [activeSlide, setActiveSlide] = useState(0);
  const [isPlaying, setIsPlaying] = useState(true);
  const [failedMap, setFailedMap] = useState<Record<string, boolean>>({});
  const [cycleSeed, setCycleSeed] = useState(0);

  const shouldAutoPlay = isPlaying && !reducedMotion;

  useParallaxTransform(sectionRef, bgParallaxRef, {
    distancePx: 32,
    disabled: reducedMotion,
  });

  useEffect(() => {
    if (!shouldAutoPlay) return;
    const timer = window.setInterval(() => {
      setActiveSlide((prev) => (prev + 1) % HERO_REEL_SLIDES.length);
      setCycleSeed((n) => n + 1);
    }, SLIDE_DURATION_MS);
    return () => window.clearInterval(timer);
  }, [shouldAutoPlay]);

  const handleSelectSlide = (idx: number) => {
    setActiveSlide(idx);
    setCycleSeed((n) => n + 1);
  };

  return (
    <section
      id="home"
      ref={sectionRef}
      className="relative flex min-h-[calc(100svh-72px)] items-center overflow-hidden border-b border-outline bg-obsidian"
    >
      {/* Multi-image SaaS hero motion reel — smooth optical crossfade + gentle directional drift */}
      <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
        <div
          ref={bgParallaxRef}
          className="absolute -top-[5%] -bottom-[5%] inset-x-0 will-change-transform"
        >
          {HERO_REEL_SLIDES.map((slide, idx) => {
            const asset = SCENE_ASSETS[slide.assetKey];
            const isActive = idx === activeSlide;
            const failed = Boolean(failedMap[slide.id]);

            return (
              <div
                key={slide.id}
                className={`absolute inset-0 transition-opacity duration-[1400ms] ease-[cubic-bezier(0.22,1,0.36,1)] ${
                  isActive ? 'opacity-68' : 'opacity-0'
                }`}
              >
                {!failed ? (
                  <img
                    key={`${slide.id}-${isActive ? cycleSeed : 'idle'}`}
                    src={asset.src}
                    alt=""
                    loading="eager"
                    decoding="async"
                    fetchPriority={idx === 0 ? 'high' : 'low'}
                    referrerPolicy="no-referrer"
                    onError={() => setFailedMap((prev) => ({ ...prev, [slide.id]: true }))}
                    className={`h-full w-full object-cover ${
                      slide.objectPositionClass ?? asset.objectPositionClass
                    } ${isActive && !reducedMotion ? slide.motionClass : 'scale-[1.03]'} ${
                      !shouldAutoPlay ? 'vd-motion-paused' : ''
                    }`}
                  />
                ) : (
                  <div className="h-full w-full bg-[radial-gradient(ellipse_70%_55%_at_50%_40%,rgba(24,36,31,0.9),#0C1110_75%)]" />
                )}
              </div>
            );
          })}
        </div>

        {/* Calm, consistent editorial readability veil — keeps every slide cohesive & understated */}
        <div className="absolute inset-0 bg-[radial-gradient(ellipse_72%_62%_at_50%_46%,rgba(12,17,16,0.58)_0%,rgba(12,17,16,0.42)_62%,rgba(12,17,16,0.62)_100%)]" />
        <div className="absolute inset-0 bg-[linear-gradient(180deg,rgba(12,17,16,0.68)_0%,rgba(12,17,16,0.22)_26%,rgba(12,17,16,0.26)_68%,rgba(12,17,16,0.94)_100%)]" />
      </div>

      {/* Main focal hero content */}
      <div className="relative z-10 mx-auto w-full max-w-7xl px-5 pt-20 pb-24 sm:px-6 lg:px-10 lg:pt-28 lg:pb-28">
        <div className="mx-auto max-w-3xl text-center">
          <div className="vd-hero-seq-1 flex items-center justify-center gap-3.5">
            <span className="h-px w-8 bg-champagne/75" aria-hidden="true" />
            <span className="font-mono text-xs font-medium tracking-[0.16em] text-champagne uppercase">
              {BRAND_INFO.productName} · Built for Legal Professionals
            </span>
            <span className="h-px w-8 bg-champagne/75" aria-hidden="true" />
          </div>

          <h1
            className="mt-8 font-display text-[clamp(2.75rem,6vw,4.75rem)] leading-[1.05] tracking-[-0.02em] text-parchment drop-shadow-[0_2px_18px_rgba(0,0,0,0.45)]"
            style={{ textWrap: 'balance' }}
          >
            <span className="vd-mask-wrap">
              <span className="vd-hero-mask-line">
                Focus on law. <span className="italic text-champagne">Not paperwork.</span>
              </span>
            </span>
          </h1>

          <p className="vd-hero-seq-2 mx-auto mt-6 max-w-[58ch] font-body text-[17px] leading-[1.68] text-parchment/92 sm:text-[18px] drop-shadow-[0_1px_12px_rgba(0,0,0,0.4)]">
            Bring your cases, clients, hearing schedules, and legal documents together in one
            organized workspace designed for the everyday needs of advocates.
          </p>

          <div className="vd-hero-seq-3 mt-10 flex flex-wrap items-center justify-center gap-4">
            <button
              type="button"
              onClick={onRequestDemo}
              className="vd-btn group inline-flex min-h-[48px] items-center justify-center gap-2.5 rounded-[2px] bg-champagne px-7 py-3 text-[14px] font-semibold text-on-champagne hover:bg-parchment"
            >
              <span>Request Demo</span>
              <ArrowRight
                className="h-4 w-4 transition-transform duration-150 group-hover:translate-x-1"
                aria-hidden="true"
              />
            </button>
            <button
              type="button"
              onClick={onOpenLogin}
              className="vd-btn inline-flex min-h-[48px] items-center justify-center rounded-[2px] border border-parchment/32 bg-obsidian/70 px-7 py-3 text-[14px] font-medium text-parchment hover:border-champagne hover:bg-obsidian/90 hover:text-champagne"
            >
              Login to Workspace
            </button>
          </div>

          <div className="vd-hero-seq-3 mt-14 flex flex-col items-center">
            <a
              href="#workflow-reveal"
              className="group inline-flex min-h-[40px] items-center gap-2 font-mono text-xs font-medium tracking-[0.12em] text-parchment/88 uppercase transition-colors hover:text-champagne"
            >
              <span>Explore Features &amp; Chambers Flow</span>
              <ArrowDown
                className="vd-cue-float h-3.5 w-3.5 transition-transform group-hover:translate-y-0.5"
                aria-hidden="true"
              />
            </a>
          </div>
        </div>
      </div>

      {/* Subtle bottom hairline reel controls — calm SaaS scene selector + pause toggle */}
      <div className="absolute inset-x-0 bottom-0 z-10 border-t border-outline/45 bg-obsidian/35 backdrop-blur-[2px]">
        <div className="mx-auto flex h-12 max-w-7xl items-center justify-between gap-4 px-5 sm:px-6 lg:px-10">
          <div
            role="tablist"
            aria-label="Hero background scenes"
            className="flex flex-1 items-center gap-2 sm:max-w-md sm:gap-3"
          >
            {HERO_REEL_SLIDES.map((slide, idx) => {
              const active = idx === activeSlide;
              return (
                <button
                  key={slide.id}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  aria-label={`View ${slide.label} scene`}
                  onClick={() => handleSelectSlide(idx)}
                  className="group flex flex-1 flex-col gap-1.5 py-2 text-left focus-visible:outline-2 focus-visible:outline-champagne"
                >
                  <span
                    className={`hidden font-mono text-[10px] tracking-[0.1em] uppercase transition-colors sm:block ${
                      active ? 'text-champagne' : 'text-stone/70 group-hover:text-parchment'
                    }`}
                  >
                    {slide.label}
                  </span>
                  <span className="relative h-[2px] w-full overflow-hidden bg-parchment/20">
                    {active && (
                      <span
                        key={`bar-${idx}-${cycleSeed}`}
                        style={{ '--vd-slide-duration': `${SLIDE_DURATION_MS}ms` } as React.CSSProperties}
                        className={`block h-full w-full bg-champagne ${
                          shouldAutoPlay ? 'vd-reel-progress' : 'scale-x-100'
                        }`}
                      />
                    )}
                    {idx < activeSlide && !active && (
                      <span className="block h-full w-full bg-champagne/45" />
                    )}
                  </span>
                </button>
              );
            })}
          </div>

          <button
            type="button"
            aria-pressed={!isPlaying}
            aria-label={isPlaying ? 'Pause background reel' : 'Play background reel'}
            onClick={() => setIsPlaying((playing) => !playing)}
            className="vd-btn inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-[2px] text-stone hover:text-champagne"
          >
            {isPlaying && !reducedMotion ? (
              <Pause className="h-3.5 w-3.5" aria-hidden="true" />
            ) : (
              <Play className="h-3.5 w-3.5" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>
    </section>
  );
}
