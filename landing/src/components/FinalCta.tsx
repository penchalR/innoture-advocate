import { useRef } from 'react';
import { ArrowRight } from 'lucide-react';
import { BRAND_INFO } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

interface FinalCtaProps {
  onRequestDemo: () => void;
  onOpenLogin: () => void;
}

export function FinalCta({ onRequestDemo, onOpenLogin }: FinalCtaProps) {
  const sectionRef = useRef<HTMLElement>(null);

  return (
    <section
      id="final-cta"
      ref={sectionRef}
      className="relative overflow-hidden bg-obsidian py-24 lg:py-28"
    >
      <SceneBackdrop
        scene="image_1_hero"
        containerRef={sectionRef}
        variant="balanced"
        imageOpacityClass="opacity-82"
        parallaxDistance={32}
      />

      {/* Subtle localized radial vignette strictly behind centered copy so edges stay clear */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 z-[1]"
        style={{
          background:
            'radial-gradient(ellipse 68% 62% at 50% 50%, rgba(12,17,16,0.72) 0%, rgba(12,17,16,0.38) 58%, rgba(12,17,16,0.18) 100%)',
        }}
      />

      <div className="relative z-10 mx-auto max-w-4xl px-5 py-8 text-center sm:px-6 lg:px-10">
        <p className="vd-reveal font-mono text-xs font-medium tracking-[0.16em] text-champagne uppercase">
          {BRAND_INFO.productName} · By {BRAND_INFO.companyName}
        </p>
        <h2
          className="mt-4 font-display text-[clamp(2.1rem,4vw,3.25rem)] leading-[1.04] text-parchment"
          style={{ textWrap: 'balance' }}
        >
          <span className="vd-text-mask">
            <span className="vd-text-mask-inner">Bring order to every case.</span>
          </span>
        </h2>
        <div
          className="vd-hairline-draw mx-auto mt-5 h-px w-20 bg-champagne/75"
          aria-hidden="true"
        />
        <p className="vd-reveal mx-auto mt-5 max-w-[52ch] text-[17px] leading-[1.65] text-parchment/90">
          Discover a workspace designed around your legal practice.
        </p>

        <div className="vd-reveal mt-9 flex flex-wrap items-center justify-center gap-4">
          <button
            type="button"
            onClick={onRequestDemo}
            className="vd-btn group inline-flex min-h-[48px] items-center justify-center gap-2 rounded-[2px] bg-champagne px-7 py-3 text-[14px] font-semibold text-on-champagne hover:bg-parchment"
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
            className="vd-btn inline-flex min-h-[48px] items-center justify-center rounded-[2px] border border-outline-strong bg-obsidian/72 px-7 py-3 text-[14px] font-medium text-parchment backdrop-blur-[2px] hover:border-champagne hover:text-champagne"
          >
            Login to Workspace
          </button>
        </div>
      </div>
    </section>
  );
}
