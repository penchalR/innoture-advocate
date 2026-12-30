import { useRef } from 'react';
import { ArrowRight } from 'lucide-react';
import { BRAND_INFO } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

interface AboutSectionProps {
  onRequestDemo: () => void;
}

export function AboutSection({ onRequestDemo }: AboutSectionProps) {
  const sectionRef = useRef<HTMLElement>(null);

  return (
    <section
      id="about"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_3_library"
        containerRef={sectionRef}
        variant="left"
        imageOpacityClass="opacity-48"
        parallaxDistance={26}
      />

      <div className="relative z-10 mx-auto grid max-w-7xl grid-cols-1 items-start gap-12 px-5 sm:px-6 lg:grid-cols-12 lg:gap-14 lg:px-10">
        <div className="vd-reveal-left space-y-5 lg:col-span-7">
          <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
            § 10 · About {BRAND_INFO.productName}
          </p>
          <h2
            className="font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
            style={{ textWrap: 'balance' }}
          >
            <span className="vd-text-mask">
              <span className="vd-text-mask-inner">
                Built to bring quiet structure to everyday legal practice.
              </span>
            </span>
          </h2>
          <div className="vd-hairline-draw h-px w-24 bg-champagne/65" aria-hidden="true" />
          <p className="max-w-[60ch] text-[16px] leading-[1.7] text-parchment/92">
            {BRAND_INFO.productName} by {BRAND_INFO.companyName} was created to solve a practical
            daily problem faced by legal practitioners: critical information—case numbers, court
            dates, client notes, and pleadings—frequently lives across disconnected physical
            registers, folders, and messaging threads.
          </p>
          <p className="max-w-[60ch] text-[15px] leading-[1.7] text-parchment-muted">
            Rather than adding unnecessary complexity, our approach focuses on dependable practice
            fundamentals: structured case records, clear hearing schedules, linked client
            directories, and accessible document organization tailored for advocates, legal
            assistants, and law firms.
          </p>
        </div>

        <aside className="vd-reveal-right border-t-2 border-champagne bg-charcoal/88 px-7 py-8 backdrop-blur-[2px] lg:col-span-5">
          <p className="font-mono text-xs font-semibold tracking-[0.12em] text-champagne uppercase">
            Evaluation &amp; Pricing
          </p>
          <h3 className="mt-2 font-display text-[30px] leading-tight text-parchment">
            Tailored to Your Practice Setup
          </h3>
          <p className="mt-3 text-[15px] leading-relaxed text-parchment-muted">
            We offer guided walkthroughs so you can evaluate how {BRAND_INFO.productName} fits your
            chamber or firm workflow before committing.
          </p>

          <dl className="mt-6 divide-y divide-outline border-y border-outline text-[14px]">
            <div className="flex items-baseline justify-between py-3">
              <dt className="text-parchment">01 · Guided Workflow Fit</dt>
              <dd className="font-mono text-xs text-champagne uppercase">Included</dd>
            </div>
            <div className="flex items-baseline justify-between py-3">
              <dt className="text-parchment">02 · Role &amp; Seat Scoping</dt>
              <dd className="font-mono text-xs text-champagne uppercase">Per Chamber</dd>
            </div>
            <div className="flex items-baseline justify-between py-3">
              <dt className="text-parchment">03 · Deployment Brief</dt>
              <dd className="font-mono text-xs text-champagne uppercase">Custom Quote</dd>
            </div>
          </dl>

          <button
            type="button"
            onClick={onRequestDemo}
            className="vd-btn group mt-7 inline-flex min-h-[46px] w-full items-center justify-center gap-2 rounded-[2px] bg-champagne px-5 py-3 text-[13px] font-semibold tracking-[0.04em] text-on-champagne hover:bg-parchment"
          >
            <span>Request Demo &amp; Pricing Info</span>
            <ArrowRight
              className="h-4 w-4 transition-transform duration-150 group-hover:translate-x-1"
              aria-hidden="true"
            />
          </button>
        </aside>
      </div>
    </section>
  );
}
