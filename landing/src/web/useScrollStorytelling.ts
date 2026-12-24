import { useEffect, useState, type RefObject } from 'react';

/**
 * Isolated web-only scroll storytelling utilities.
 * Never import inside platform-independent Expo / React Native bundles.
 */

export function usePrefersReducedMotion(): boolean {
  const [reduced, setReduced] = useState<boolean>(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return false;
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    const onChange = (event: MediaQueryListEvent) => setReduced(event.matches);
    setReduced(mq.matches);
    if (typeof mq.addEventListener === 'function') {
      mq.addEventListener('change', onChange);
      return () => mq.removeEventListener('change', onChange);
    }
    mq.addListener(onChange);
    return () => mq.removeListener(onChange);
  }, []);

  return reduced;
}

export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = useState<boolean>(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return false;
    return window.matchMedia(query).matches;
  });

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mq = window.matchMedia(query);
    const onChange = (event: MediaQueryListEvent) => setMatches(event.matches);
    setMatches(mq.matches);
    if (typeof mq.addEventListener === 'function') {
      mq.addEventListener('change', onChange);
      return () => mq.removeEventListener('change', onChange);
    }
    mq.addListener(onChange);
    return () => mq.removeListener(onChange);
  }, [query]);

  return matches;
}

/**
 * Directly mutates reading progress bar scaleX via rAF (zero React re-renders per frame).
 */
export function useGlobalScrollChrome(progressBarRef: RefObject<HTMLDivElement | null>) {
  const [isScrolledHeader, setIsScrolledHeader] = useState(false);
  const [showFloatingCta, setShowFloatingCta] = useState(false);
  const [showScrollTop, setShowScrollTop] = useState(false);

  useEffect(() => {
    if (typeof window === 'undefined') return;

    let suppressFloating = false;
    const suppressTargets = ['request-demo', 'final-cta', 'site-footer']
      .map((id) => document.getElementById(id))
      .filter((el): el is HTMLElement => Boolean(el));
    const visibleSuppressors = new Set<Element>();

    const update = () => {
      const y = window.scrollY || window.pageYOffset || 0;
      const max = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
      const ratio = Math.min(1, Math.max(0, y / max));

      if (progressBarRef.current) {
        progressBarRef.current.style.transform = `scaleX(${ratio.toFixed(4)})`;
      }

      setIsScrolledHeader((prev) => (prev === (y > 40) ? prev : y > 40));
      setShowFloatingCta((prev) => {
        const next = y > 440 && !suppressFloating;
        return prev === next ? prev : next;
      });
      setShowScrollTop((prev) => (prev === (y > 700) ? prev : y > 700));
    };

    let obs: IntersectionObserver | null = null;
    if ('IntersectionObserver' in window && suppressTargets.length > 0) {
      obs = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) visibleSuppressors.add(entry.target);
            else visibleSuppressors.delete(entry.target);
          });
          suppressFloating = visibleSuppressors.size > 0;
          update();
        },
        { threshold: 0.05 }
      );
      suppressTargets.forEach((target) => obs?.observe(target));
    }

    let rafId = 0;
    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        update();
        rafId = 0;
      });
    };

    update();
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll, { passive: true });

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onScroll);
      obs?.disconnect();
    };
  }, [progressBarRef]);

  return { isScrolledHeader, showFloatingCta, showScrollTop };
}

/**
 * Restrained bidirectional scroll-linked parallax (20–45px desktop, reduced on mobile).
 * Recalculates cleanly on resize and reverses smoothly when scrolling upward.
 */
export function useParallaxTransform(
  containerRef: RefObject<HTMLElement | null>,
  targetRef: RefObject<HTMLElement | null>,
  options: { distancePx?: number; disabled?: boolean } = {}
) {
  const { distancePx = 30, disabled = false } = options;

  useEffect(() => {
    if (typeof window === 'undefined' || disabled) {
      if (targetRef.current) {
        targetRef.current.style.transform = 'translate3d(0, 0, 0)';
      }
      return;
    }

    const container = containerRef.current;
    const target = targetRef.current;
    if (!container || !target) return;

    let inView = true;
    let rafId = 0;

    const compute = () => {
      const rect = container.getBoundingClientRect();
      const vh = window.innerHeight || 800;
      const isCompact = window.innerWidth < 768;
      const effectiveDist = isCompact ? Math.round(distancePx * 0.45) : distancePx;
      const total = vh + rect.height;
      const progress = total > 0 ? Math.min(1, Math.max(0, (vh - rect.top) / total)) : 0.5;
      const centered = (progress - 0.5) * 2;
      const y = (centered * effectiveDist).toFixed(2);
      target.style.transform = `translate3d(0, ${y}px, 0)`;
    };

    const schedule = () => {
      if (!inView || rafId) return;
      rafId = window.requestAnimationFrame(() => {
        compute();
        rafId = 0;
      });
    };

    let obs: IntersectionObserver | null = null;
    if ('IntersectionObserver' in window) {
      obs = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            inView = entry.isIntersecting;
            if (inView) compute();
          });
        },
        { rootMargin: '140px 0px 140px 0px', threshold: 0 }
      );
      obs.observe(container);
    }

    compute();
    window.addEventListener('scroll', schedule, { passive: true });
    window.addEventListener('resize', schedule, { passive: true });

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', schedule);
      window.removeEventListener('resize', schedule);
      obs?.disconnect();
    };
  }, [containerRef, targetRef, distancePx, disabled]);
}

/**
 * Continuous scroll-scrubbed progress (0 -> 1) tied strictly to viewport geometry.
 * Stops immediately when scrolling stops; reverses cleanly on upward scroll;
 * recalculates on resize and font load.
 */
export function useStickyRunwayProgress(
  runwayRef: RefObject<HTMLElement | null>,
  onProgress: (progress: number) => void,
  enabled: boolean
) {
  useEffect(() => {
    if (typeof window === 'undefined' || !enabled) return;
    const el = runwayRef.current;
    if (!el) return;

    let rafId = 0;

    const update = () => {
      const rect = el.getBoundingClientRect();
      const vh = window.innerHeight || 800;
      const scrollable = Math.max(1, rect.height - vh * 0.78);
      const raw = (vh * 0.14 - rect.top) / scrollable;
      const clamped = Math.min(1, Math.max(0, raw));
      onProgress(clamped);
    };

    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        update();
        rafId = 0;
      });
    };

    update();
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('resize', onScroll, { passive: true });
    if (document.fonts && typeof document.fonts.ready?.then === 'function') {
      document.fonts.ready.then(update).catch(() => {});
    }

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('resize', onScroll);
    };
  }, [runwayRef, onProgress, enabled]);
}
