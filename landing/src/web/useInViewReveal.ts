import { useEffect } from 'react';
import { usePrefersReducedMotion } from './useScrollStorytelling';

const REVEAL_SELECTOR =
  '.vd-reveal, .vd-reveal-left, .vd-reveal-right, .vd-text-mask, .vd-hairline-draw';

/**
 * Isolated web-only one-shot IntersectionObserver editorial reveal controller.
 * Covers directional splits, text-mask reveals, staggered rows, and divider draws.
 * Guarantees rapid-scroll visibility and safe cleanup on unmount.
 */
export function useInViewReveals() {
  const reducedMotion = usePrefersReducedMotion();

  useEffect(() => {
    if (typeof window === 'undefined') return;

    const nodes = Array.from(document.querySelectorAll<HTMLElement>(REVEAL_SELECTOR));
    if (nodes.length === 0) return;

    if (reducedMotion || !('IntersectionObserver' in window)) {
      nodes.forEach((node) => node.setAttribute('data-visible', 'true'));
      return;
    }

    const revealVisibleOrPassed = () => {
      const vh = window.innerHeight || 800;
      nodes.forEach((node) => {
        if (node.getAttribute('data-visible') === 'true') return;
        const rect = node.getBoundingClientRect();
        if (rect.top < vh * 0.94) {
          node.setAttribute('data-visible', 'true');
        }
      });
    };

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting || entry.boundingClientRect.top < window.innerHeight * 0.95) {
            entry.target.setAttribute('data-visible', 'true');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.04, rootMargin: '0px 0px -32px 0px' }
    );

    nodes.forEach((node) => observer.observe(node));
    revealVisibleOrPassed();

    let rafId = 0;
    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        revealVisibleOrPassed();
        rafId = 0;
      });
    };

    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll, { passive: true });

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onScroll);
      observer.disconnect();
    };
  }, [reducedMotion]);
}
