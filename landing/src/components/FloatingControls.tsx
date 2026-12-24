import { ArrowRight, ArrowUp } from 'lucide-react';
import { usePrefersReducedMotion } from '../web/useScrollStorytelling';

interface FloatingControlsProps {
  showDemoCta: boolean;
  showScrollTop: boolean;
  onRequestDemo: () => void;
}

export function FloatingControls({
  showDemoCta,
  showScrollTop,
  onRequestDemo,
}: FloatingControlsProps) {
  const reducedMotion = usePrefersReducedMotion();

  return (
    <div className="fixed right-5 bottom-5 z-30 flex items-center gap-2.5 sm:right-6 sm:bottom-6">
      <button
        type="button"
        onClick={onRequestDemo}
        aria-hidden={!showDemoCta}
        tabIndex={showDemoCta ? 0 : -1}
        className={`inline-flex min-h-[42px] items-center gap-2 rounded-[2px] border border-champagne bg-obsidian/95 px-4 py-2 text-xs font-semibold tracking-[0.04em] text-champagne backdrop-blur-md transition-all duration-200 hover:bg-champagne hover:text-on-champagne ${
          showDemoCta
            ? 'translate-y-0 opacity-100'
            : 'pointer-events-none translate-y-3 opacity-0'
        }`}
      >
        <span>Request Demo</span>
        <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
      </button>

      <button
        type="button"
        aria-label="Scroll back to top"
        aria-hidden={!showScrollTop}
        tabIndex={showScrollTop ? 0 : -1}
        onClick={() =>
          window.scrollTo({ top: 0, behavior: reducedMotion ? 'auto' : 'smooth' })
        }
        className={`inline-flex h-[42px] w-[42px] items-center justify-center rounded-[2px] border border-outline-strong bg-charcoal/95 text-parchment-muted backdrop-blur-md transition-all duration-200 hover:border-champagne hover:text-champagne ${
          showScrollTop
            ? 'translate-y-0 opacity-100'
            : 'pointer-events-none translate-y-3 opacity-0'
        }`}
      >
        <ArrowUp className="h-4 w-4" aria-hidden="true" />
      </button>
    </div>
  );
}
