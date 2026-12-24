import { useCallback, useRef, useState } from 'react';
import { VAKEELDESK_CONFIG } from './core/config';
import type { ModalTopicKey } from './core/types';
import { useActiveSection } from './web/useActiveSection';
import { useInViewReveals } from './web/useInViewReveal';
import { useGlobalScrollChrome, usePrefersReducedMotion } from './web/useScrollStorytelling';
import { InfoDialog } from './web/InfoDialog';
import { SiteHeader } from './components/SiteHeader';
import { HeroSection } from './components/HeroSection';
import { ChambersWalkthrough } from './components/ChambersWalkthrough';
import { PracticeIntro } from './components/PracticeIntro';
import { ComparisonLedger } from './components/ComparisonLedger';
import { FeatureIndex } from './components/FeatureIndex';
import { WorkspaceShowcase } from './components/WorkspaceShowcase';
import { OnboardingWalkthrough } from './components/OnboardingWalkthrough';
import { PracticeScales } from './components/PracticeScales';
import { PracticeOutcomes } from './components/PracticeOutcomes';
import { SecuritySection } from './components/SecuritySection';
import { AboutSection } from './components/AboutSection';
import { FaqSection } from './components/FaqSection';
import { DemoRequestSection } from './components/DemoRequestSection';
import { FinalCta } from './components/FinalCta';
import { SiteFooter } from './components/SiteFooter';
import { FloatingControls } from './components/FloatingControls';

export default function App() {
  const progressBarRef = useRef<HTMLDivElement>(null);
  const [modalTopic, setModalTopic] = useState<ModalTopicKey | null>(null);
  const reducedMotion = usePrefersReducedMotion();

  const { isScrolledHeader, showFloatingCta, showScrollTop } =
    useGlobalScrollChrome(progressBarRef);
  const activeSection = useActiveSection();
  useInViewReveals();

  const scrollToDemo = useCallback(() => {
    const target = document.getElementById('request-demo');
    if (target) {
      target.scrollIntoView({ behavior: reducedMotion ? 'auto' : 'smooth' });
      window.setTimeout(() => {
        const input = document.getElementById('vd-full-name');
        input?.focus({ preventScroll: true });
      }, 420);
    }
  }, [reducedMotion]);

  const handleOpenTopic = useCallback((topic: ModalTopicKey) => {
    // Route directly when verified external/Expo URLs are configured via env
    if (topic === 'privacy' && VAKEELDESK_CONFIG.privacyRoute) {
      window.location.assign(VAKEELDESK_CONFIG.privacyRoute);
      return;
    }
    if (topic === 'terms' && VAKEELDESK_CONFIG.termsRoute) {
      window.location.assign(VAKEELDESK_CONFIG.termsRoute);
      return;
    }
    if (topic === 'support' && VAKEELDESK_CONFIG.supportRoute) {
      window.location.assign(VAKEELDESK_CONFIG.supportRoute);
      return;
    }
    setModalTopic(topic);
  }, []);

  const handleOpenLogin = useCallback(() => {
    window.location.assign(VAKEELDESK_CONFIG.loginRoute || '/login');
  }, []);

  return (
    <div className="flex min-h-screen flex-col bg-obsidian text-parchment">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-4 focus:left-4 focus:z-50 focus:rounded-[2px] focus:bg-champagne focus:px-4 focus:py-2 focus:text-xs focus:font-semibold focus:text-on-champagne"
      >
        Skip to main content
      </a>

      {/* Scroll-linked top reading progress rule */}
      <div
        ref={progressBarRef}
        aria-hidden="true"
        className="pointer-events-none fixed inset-x-0 top-0 z-50 h-[2px] origin-left bg-champagne"
        style={{ transform: 'scaleX(0)' }}
      />

      <SiteHeader
        activeSection={activeSection}
        isScrolled={isScrolledHeader}
        onRequestDemo={scrollToDemo}
        onOpenLogin={handleOpenLogin}
      />

      <main id="main-content" className="flex-1">
        <HeroSection onRequestDemo={scrollToDemo} onOpenLogin={handleOpenLogin} />
        <ChambersWalkthrough onOpenLogin={handleOpenLogin} />
        <PracticeIntro onOpenLogin={handleOpenLogin} />
        <ComparisonLedger />
        <FeatureIndex />
        <WorkspaceShowcase onRequestDemo={scrollToDemo} onOpenLogin={handleOpenLogin} />
        <OnboardingWalkthrough />
        <PracticeScales />
        <PracticeOutcomes />
        <SecuritySection />
        <AboutSection onRequestDemo={scrollToDemo} />
        <FaqSection />
        <DemoRequestSection
          onOpenLogin={handleOpenLogin}
          onOpenPrivacy={() => handleOpenTopic('privacy')}
        />
        <FinalCta onRequestDemo={scrollToDemo} onOpenLogin={handleOpenLogin} />
      </main>

      <SiteFooter onRequestDemo={scrollToDemo} onOpenTopic={handleOpenTopic} />

      <FloatingControls
        showDemoCta={showFloatingCta}
        showScrollTop={showScrollTop}
        onRequestDemo={scrollToDemo}
      />

      <InfoDialog topic={modalTopic} onClose={() => setModalTopic(null)} />
    </div>
  );
}
