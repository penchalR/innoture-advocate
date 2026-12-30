import { useRef } from 'react';
import { SceneBackdrop } from '../web/SceneBackdrop';

const SECURITY_ITEMS = [
  {
    code: '01 · Access Control',
    title: 'Authenticated Workspace Entry',
    desc: 'Protected login flow ensuring only authorized chamber members and administrators enter the workspace.',
  },
  {
    code: '02 · Permissions',
    title: 'Role-Based Access & Document Restrictions',
    desc: 'Where configured, structured permissions allow administrators to scope case visibility and document access according to office roles.',
  },
  {
    code: '03 · Continuity',
    title: 'Protected Transport, Storage & Backups',
    desc: 'Designed for encrypted HTTPS transport, structured relational storage, and operational backups in production environments.',
  },
] as const;

export function SecuritySection() {
  const sectionRef = useRef<HTMLElement>(null);

  return (
    <section
      id="security"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_7_vault"
        containerRef={sectionRef}
        variant="vault"
        imageOpacityClass="opacity-58"
        parallaxDistance={30}
      />

      <div className="relative z-10 mx-auto grid max-w-7xl grid-cols-1 gap-12 px-5 sm:px-6 lg:grid-cols-12 lg:gap-14 lg:px-10">
        <div className="vd-reveal-left space-y-6 lg:col-span-5">
          <div>
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 09 · Confidentiality &amp; Security
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              <span className="vd-text-mask">
                <span className="vd-text-mask-inner">
                  Your legal information deserves careful protection.
                </span>
              </span>
            </h2>
            <p className="mt-4 max-w-[48ch] text-[15px] leading-[1.68] text-parchment-muted">
              The platform is structured around disciplined access controls and careful handling of
              case records, client details, and uploaded documents.
            </p>
          </div>

          <div className="border-t border-champagne/60 pt-4 text-[14px] leading-relaxed text-parchment-muted">
            <p className="font-mono text-xs font-semibold tracking-[0.1em] text-champagne uppercase">
              Deployment Transparency Note
            </p>
            <p className="mt-2">
              Exact encryption specifications, backup retention schedules, and any formal compliance
              attestations depend on your organization’s hosting environment and deployment agreement.
            </p>
          </div>
        </div>

        <div className="vd-reveal-right divide-y divide-outline border-y border-outline bg-charcoal/84 backdrop-blur-[2px] lg:col-span-7">
          {SECURITY_ITEMS.map((item, idx) => (
            <div
              key={item.code}
              className="vd-reveal grid grid-cols-1 gap-4 px-6 py-7 sm:grid-cols-12 sm:gap-6 sm:px-8"
              style={{ '--vd-delay': `${idx * 85}ms` } as React.CSSProperties}
            >
              <div className="sm:col-span-5">
                <span className="font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase">
                  {item.code}
                </span>
                <h3 className="mt-2 font-display text-[25px] leading-snug text-parchment">
                  {item.title}
                </h3>
              </div>
              <p className="text-[15px] leading-[1.68] text-parchment-muted sm:col-span-7">
                {item.desc}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
