import { useEffect, useState } from 'react';
import { Menu, X } from 'lucide-react';
import { BrandMark } from './BrandMark';
import { BRAND_INFO } from '../core/fixtures';

interface SiteHeaderProps {
  activeSection: string;
  isScrolled: boolean;
  onRequestDemo: () => void;
  onOpenLogin: () => void;
}

const NAV_ITEMS = [
  { id: 'home', label: 'Home', href: '#home' },
  { id: 'features', label: 'Features', href: '#features' },
  { id: 'how-it-works', label: 'How It Works', href: '#how-it-works' },
  { id: 'about', label: 'About', href: '#about' },
  { id: 'faq', label: 'FAQ', href: '#faq' },
] as const;

export function SiteHeader({ activeSection, isScrolled, onRequestDemo, onOpenLogin }: SiteHeaderProps) {
  const [drawerOpen, setDrawerOpen] = useState(false);

  useEffect(() => {
    if (!drawerOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setDrawerOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [drawerOpen]);

  return (
    <header
      className={`sticky top-0 z-40 border-b transition-colors duration-200 ${
        isScrolled
          ? 'border-outline-strong bg-obsidian/95 backdrop-blur-md'
          : 'border-outline bg-obsidian/80 backdrop-blur-sm'
      }`}
    >
      <div className="mx-auto flex h-[72px] max-w-7xl items-center justify-between gap-6 px-5 sm:px-6 lg:gap-8 lg:px-10">
        {/* Zone 1: Clean single-line brand mark */}
        <a
          href="#home"
          onClick={() => setDrawerOpen(false)}
          className="inline-flex shrink-0 items-center gap-3 whitespace-nowrap rounded-[2px] focus-visible:outline-2 focus-visible:outline-champagne"
        >
          <BrandMark size={30} />
          <span className="font-display text-[24px] leading-none tracking-[-0.01em] text-parchment whitespace-nowrap">
            {BRAND_INFO.productName}
          </span>
        </a>

        {/* Zone 2: Primary single-line navigation links */}
        <nav aria-label="Primary Navigation" className="hidden items-center gap-7 lg:flex">
          {NAV_ITEMS.map((item) => {
            const active = activeSection === item.id;
            return (
              <a
                key={item.id}
                href={item.href}
                data-active={active}
                className={`vd-nav-link shrink-0 whitespace-nowrap text-[14px] font-medium transition-colors duration-150 ${
                  active ? 'text-parchment' : 'text-stone hover:text-parchment'
                }`}
              >
                {item.label}
              </a>
            );
          })}
        </nav>

        {/* Zone 3: Primary actions */}
        <div className="hidden shrink-0 items-center gap-3 sm:flex">
          <button
            type="button"
            onClick={onOpenLogin}
            className="vd-btn shrink-0 whitespace-nowrap rounded-[2px] border border-outline-strong bg-transparent px-4 py-2 text-[13px] font-medium text-parchment hover:border-champagne hover:text-champagne"
          >
            Login
          </button>
          <button
            type="button"
            onClick={onRequestDemo}
            className="vd-btn shrink-0 whitespace-nowrap rounded-[2px] bg-champagne px-5 py-2 text-[13px] font-semibold text-on-champagne hover:bg-parchment"
          >
            Request Demo
          </button>
        </div>

        {/* Mobile menu trigger */}
        <button
          type="button"
          aria-expanded={drawerOpen}
          aria-controls="mobile-nav-drawer"
          aria-label={drawerOpen ? 'Close navigation menu' : 'Open navigation menu'}
          onClick={() => setDrawerOpen((open) => !open)}
          className="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-[2px] border border-outline bg-charcoal text-parchment transition-colors hover:border-champagne sm:hidden"
        >
          {drawerOpen ? <X className="h-5 w-5" aria-hidden="true" /> : <Menu className="h-5 w-5" aria-hidden="true" />}
        </button>
      </div>

      {/* Responsive mobile drawer */}
      {drawerOpen && (
        <div
          id="mobile-nav-drawer"
          className="border-t border-outline bg-charcoal px-5 py-5 sm:hidden"
        >
          <nav aria-label="Mobile Navigation" className="flex flex-col divide-y divide-outline-subtle">
            {NAV_ITEMS.map((item) => (
              <a
                key={item.id}
                href={item.href}
                onClick={() => setDrawerOpen(false)}
                className={`flex min-h-[44px] items-center text-[15px] font-medium ${
                  activeSection === item.id ? 'text-champagne' : 'text-parchment-muted hover:text-parchment'
                }`}
              >
                {item.label}
              </a>
            ))}
          </nav>
          <div className="mt-5 grid grid-cols-2 gap-3 border-t border-outline pt-4">
            <button
              type="button"
              onClick={() => {
                setDrawerOpen(false);
                onOpenLogin();
              }}
              className="vd-btn min-h-[44px] rounded-[2px] border border-outline-strong bg-obsidian px-4 text-sm font-medium text-parchment hover:border-champagne"
            >
              Login
            </button>
            <button
              type="button"
              onClick={() => {
                setDrawerOpen(false);
                onRequestDemo();
              }}
              className="vd-btn min-h-[44px] rounded-[2px] bg-champagne px-4 text-sm font-semibold text-on-champagne hover:bg-parchment"
            >
              Request Demo
            </button>
          </div>
        </div>
      )}
    </header>
  );
}
