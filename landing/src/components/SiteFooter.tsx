import { BrandMark } from './BrandMark';
import { BRAND_INFO } from '../core/fixtures';
import type { ModalTopicKey } from '../core/types';

interface SiteFooterProps {
  onRequestDemo: () => void;
  onOpenTopic: (topic: ModalTopicKey) => void;
}

export function SiteFooter({ onRequestDemo, onOpenTopic }: SiteFooterProps) {
  return (
    <footer
      id="site-footer"
      className="border-t border-outline bg-charcoal text-stone"
    >
      <div className="mx-auto max-w-7xl px-5 py-16 sm:px-6 lg:px-10">
        <div className="grid grid-cols-1 gap-10 border-b border-outline pb-12 md:grid-cols-12">
          <div className="space-y-4 md:col-span-5">
            <div className="flex items-center gap-3">
              <BrandMark size={28} />
              <span className="font-display text-[24px] leading-none text-parchment">
                {BRAND_INFO.productName}
              </span>
            </div>
            <p className="max-w-sm text-[14px] leading-relaxed text-stone">
              {BRAND_INFO.category} by {BRAND_INFO.companyName} — helping advocates, legal assistants,
              and law firms organize cases, clients, hearing schedules, and legal documents.
            </p>
          </div>

          <div className="space-y-3 md:col-span-3">
            <h3 className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
              Product
            </h3>
            <ul className="space-y-2.5 text-[14px]">
              <li>
                <a href="#features" className="transition-colors hover:text-parchment">
                  Features
                </a>
              </li>
              <li>
                <a href="#how-it-works" className="transition-colors hover:text-parchment">
                  How It Works
                </a>
              </li>
              <li>
                <button
                  type="button"
                  onClick={onRequestDemo}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Request Demo
                </button>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() => onOpenTopic('login')}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Login
                </button>
              </li>
            </ul>
          </div>

          <div className="space-y-3 md:col-span-2">
            <h3 className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
              Company
            </h3>
            <ul className="space-y-2.5 text-[14px]">
              <li>
                <a href="#about" className="transition-colors hover:text-parchment">
                  About
                </a>
              </li>
              <li>
                <button
                  type="button"
                  onClick={onRequestDemo}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Contact
                </button>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() => onOpenTopic('support')}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Support
                </button>
              </li>
            </ul>
          </div>

          <div className="space-y-3 md:col-span-2">
            <h3 className="font-mono text-xs font-medium tracking-[0.12em] text-champagne uppercase">
              Legal
            </h3>
            <ul className="space-y-2.5 text-[14px]">
              <li>
                <button
                  type="button"
                  onClick={() => onOpenTopic('privacy')}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Privacy Policy
                </button>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() => onOpenTopic('terms')}
                  className="text-left transition-colors hover:text-parchment"
                >
                  Terms and Conditions
                </button>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-8 flex flex-wrap items-center justify-between gap-4 text-[13px] text-stone">
          <span>
            © 2026 {BRAND_INFO.companyName} · {BRAND_INFO.productName}. All rights reserved.
          </span>
          <span className="font-mono text-xs text-stone">
            Public Product Preview · Fictional Demonstration Data
          </span>
        </div>
      </div>
    </footer>
  );
}
