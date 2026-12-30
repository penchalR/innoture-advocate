import { useRef, useState, type CSSProperties } from 'react';
import { ArrowDown } from 'lucide-react';
import { FEATURE_MODULES } from '../core/fixtures';
import { SceneBackdrop } from '../web/SceneBackdrop';

export function FeatureIndex() {
  const sectionRef = useRef<HTMLElement>(null);
  const [activeIndex, setActiveIndex] = useState(0);
  const tabRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const activeModule = FEATURE_MODULES[activeIndex];

  const handleKeyDown = (e: React.KeyboardEvent, idx: number) => {
    if (e.key === 'ArrowDown' || e.key === 'ArrowRight') {
      e.preventDefault();
      const next = (idx + 1) % FEATURE_MODULES.length;
      setActiveIndex(next);
      tabRefs.current[next]?.focus();
    } else if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') {
      e.preventDefault();
      const prev = (idx - 1 + FEATURE_MODULES.length) % FEATURE_MODULES.length;
      setActiveIndex(prev);
      tabRefs.current[prev]?.focus();
    } else if (e.key === 'Home') {
      e.preventDefault();
      setActiveIndex(0);
      tabRefs.current[0]?.focus();
    } else if (e.key === 'End') {
      e.preventDefault();
      const last = FEATURE_MODULES.length - 1;
      setActiveIndex(last);
      tabRefs.current[last]?.focus();
    }
  };

  return (
    <section
      id="features"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_5_desk"
        containerRef={sectionRef}
        variant="left"
        imageOpacityClass="opacity-58"
        parallaxDistance={32}
      />

      <div className="relative z-10 mx-auto max-w-7xl px-5 sm:px-6 lg:px-10">
        <div className="grid grid-cols-1 items-end gap-6 pb-8 lg:grid-cols-12">
          <div className="vd-reveal-left lg:col-span-8">
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 04 · Core Practice Modules
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              Everything your practice needs. In one place.
            </h2>
          </div>
          <div className="vd-reveal-right lg:col-span-4 lg:text-right">
            <p className="text-[14px] leading-relaxed text-parchment-muted">
              Select any module (<span className="font-mono text-champagne">01–08</span>) or use
              arrow keys to inspect capabilities.
            </p>
          </div>
        </div>

        <div className="vd-hairline-draw h-px w-full bg-champagne/45" aria-hidden="true" />

        <div className="grid grid-cols-1 border-b border-outline-strong lg:grid-cols-12">
          {/* Left 5 cols: Staggered numbered editorial rail */}
          <div
            role="tablist"
            aria-label="Practice modules index"
            aria-orientation="vertical"
            className="divide-y divide-outline-subtle border-b border-outline bg-obsidian/70 lg:col-span-5 lg:border-r lg:border-b-0"
          >
            {FEATURE_MODULES.map((mod, idx) => {
              const selected = idx === activeIndex;
              return (
                <button
                  key={mod.id}
                  ref={(el) => {
                    tabRefs.current[idx] = el;
                  }}
                  type="button"
                  role="tab"
                  aria-selected={selected}
                  tabIndex={selected ? 0 : -1}
                  aria-controls="vd-feature-spec-panel"
                  onClick={() => setActiveIndex(idx)}
                  onKeyDown={(e) => handleKeyDown(e, idx)}
                  style={{ '--vd-delay': `${idx * 55}ms` } as CSSProperties}
                  className={`vd-reveal relative flex min-h-[56px] w-full items-center justify-between gap-4 px-4 py-4 text-left transition-colors duration-150 sm:px-5 ${
                    selected
                      ? 'bg-charcoal-elevated/95 text-parchment'
                      : 'bg-transparent text-parchment-muted hover:bg-charcoal/65 hover:text-parchment'
                  }`}
                >
                  {selected && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-y-0 left-0 w-[2px] bg-champagne"
                    />
                  )}
                  <span className="flex min-w-0 items-baseline gap-4">
                    <span
                      className={`font-mono text-xs font-semibold tabular-nums ${
                        selected ? 'text-champagne' : 'text-stone'
                      }`}
                    >
                      {mod.id}
                    </span>
                    <span className="truncate text-[15px] font-medium">{mod.shortLabel}</span>
                  </span>
                  <span
                    className={`hidden shrink-0 font-mono text-[11px] tracking-[0.08em] uppercase sm:inline ${
                      selected ? 'text-champagne' : 'text-stone'
                    }`}
                  >
                    {mod.category}
                  </span>
                </button>
              );
            })}
          </div>

          {/* Right 7 cols: Directional reveal + state crossfade specification canvas */}
          <div
            id="vd-feature-spec-panel"
            role="tabpanel"
            tabIndex={0}
            className="vd-reveal-right flex flex-col justify-between bg-charcoal/90 px-6 py-8 sm:px-10 sm:py-10 lg:col-span-7"
          >
            <div key={activeModule.id} className="vd-state-fade">
              <div className="flex flex-wrap items-baseline justify-between gap-3 border-b border-outline pb-4">
                <span className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                  {activeModule.num}
                </span>
                <span className="font-mono text-xs text-stone uppercase">
                  {activeModule.status}
                </span>
              </div>

              <h3 className="mt-6 font-display text-[clamp(1.85rem,3vw,2.5rem)] leading-[1.08] text-parchment">
                {activeModule.title}
              </h3>

              <p className="mt-4 max-w-[56ch] text-[17px] leading-[1.65] text-parchment-muted">
                {activeModule.desc}
              </p>

              <div className="mt-8 border-t border-outline pt-6">
                <div className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
                  Included Capabilities
                </div>
                <ul className="mt-4 divide-y divide-outline-subtle">
                  {activeModule.capabilities.map((cap, capIdx) => (
                    <li
                      key={cap}
                      className="flex items-baseline gap-4 py-3.5 text-[15px] leading-relaxed text-parchment"
                    >
                      <span className="font-mono text-xs tabular-nums text-champagne/90">
                        0{capIdx + 1}
                      </span>
                      <span>{cap}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>

            <div className="mt-8 flex flex-wrap items-center justify-between gap-4 border-t border-outline pt-5">
              <span className="font-mono text-xs text-stone">
                Key fields: <span className="text-parchment-muted">{activeModule.metaFields}</span>
              </span>
              <a
                href="#showcase"
                className="inline-flex items-center gap-1.5 font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase transition-colors hover:text-parchment"
              >
                <span>Inspect Live Preview</span>
                <ArrowDown className="h-3.5 w-3.5" aria-hidden="true" />
              </a>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
