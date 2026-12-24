import { useRef, useState, type RefObject } from 'react';
import { SCENE_ASSETS, type SceneAssetKey } from '../assets/registry';
import { useParallaxTransform, usePrefersReducedMotion } from './useScrollStorytelling';

interface SceneBackdropProps {
  scene: SceneAssetKey;
  containerRef: RefObject<HTMLElement | null>;
  variant?: 'left' | 'right' | 'balanced' | 'vault';
  /** High photographic clarity — avoids muddy dark dimming across the full frame. */
  imageOpacityClass?: string;
  parallaxDistance?: number;
  priority?: boolean;
}

/**
 * Isolated web-only photographic backdrop with crystal-clear natural rendering.
 * Uses localized charcoal/deep forest-green scrims strictly where foreground text
 * sits, leaving architectural details, lighting, and textures recognizable.
 */
export function SceneBackdrop({
  scene,
  containerRef,
  variant = 'balanced',
  imageOpacityClass = 'opacity-62',
  parallaxDistance = 28,
  priority = false,
}: SceneBackdropProps) {
  const imgWrapRef = useRef<HTMLDivElement>(null);
  const [failed, setFailed] = useState(false);
  const reducedMotion = usePrefersReducedMotion();
  const asset = SCENE_ASSETS[scene];

  useParallaxTransform(containerRef, imgWrapRef, {
    distancePx: parallaxDistance,
    disabled: reducedMotion,
  });

  // Localized charcoal / deep forest-green scrims (preserving crisp detail across open photo regions)
  const scrimGradient =
    variant === 'left'
      ? 'bg-[linear-gradient(90deg,rgba(12,17,16,0.82)_0%,rgba(12,17,16,0.52)_46%,rgba(12,17,16,0.18)_100%)]'
      : variant === 'right'
        ? 'bg-[linear-gradient(270deg,rgba(12,17,16,0.82)_0%,rgba(12,17,16,0.52)_48%,rgba(12,17,16,0.18)_100%)]'
        : variant === 'vault'
          ? 'bg-[linear-gradient(100deg,rgba(12,17,16,0.80)_0%,rgba(16,28,23,0.48)_52%,rgba(12,17,16,0.22)_100%)]'
          : 'bg-[radial-gradient(ellipse_92%_78%_at_50%_46%,rgba(12,17,16,0.28)_0%,rgba(12,17,16,0.56)_68%,rgba(12,17,16,0.78)_100%)]';

  return (
    <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
      <div
        ref={imgWrapRef}
        className="absolute -top-[6%] -bottom-[6%] inset-x-0 will-change-transform"
      >
        {!failed ? (
          <img
            src={asset.src}
            alt=""
            loading={priority ? 'eager' : 'lazy'}
            decoding="async"
            referrerPolicy="no-referrer"
            onError={() => setFailed(true)}
            className={`h-full w-full object-cover ${asset.objectPositionClass} ${imageOpacityClass}`}
          />
        ) : (
          <div className="h-full w-full bg-[radial-gradient(ellipse_75%_55%_at_65%_30%,rgba(26,40,34,0.85),#0C1110_72%)]" />
        )}
      </div>

      {/* Localized directional forest-charcoal readability scrim */}
      <div className={`absolute inset-0 ${scrimGradient}`} />

      {/* Subtle top/bottom seam transitions */}
      <div className="absolute inset-0 bg-[linear-gradient(180deg,rgba(12,17,16,0.92)_0%,rgba(12,17,16,0)_14%,rgba(12,17,16,0)_86%,rgba(12,17,16,0.92)_100%)]" />
    </div>
  );
}
