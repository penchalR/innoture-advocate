import { useRef, useState } from 'react';
import { ArrowRight } from 'lucide-react';
import { submitDemoRequest } from '../core/api';
import { VAKEELDESK_CONFIG } from '../core/config';
import { BRAND_INFO } from '../core/fixtures';
import type { DemoRequestErrors, DemoRequestResult, OfficeSizeOption } from '../core/types';
import { buildDemoRequestPayload, validateDemoRequest, type DemoFormInputValues } from '../core/validation';
import { SceneBackdrop } from '../web/SceneBackdrop';

interface DemoRequestSectionProps {
  onOpenLogin: () => void;
  onOpenPrivacy: () => void;
}

const INITIAL_VALUES: DemoFormInputValues = {
  fullName: '',
  email: '',
  firmName: '',
  officeSize: '',
  phone: '',
  additionalRequirements: '',
};

export function DemoRequestSection({ onOpenLogin, onOpenPrivacy }: DemoRequestSectionProps) {
  const sectionRef = useRef<HTMLElement>(null);
  const fullNameRef = useRef<HTMLInputElement>(null);
  const emailRef = useRef<HTMLInputElement>(null);
  const phoneRef = useRef<HTMLInputElement>(null);

  const [values, setValues] = useState<DemoFormInputValues>(INITIAL_VALUES);
  const [errors, setErrors] = useState<DemoRequestErrors>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [result, setResult] = useState<DemoRequestResult | null>(null);
  const [simulatePreviewOk, setSimulatePreviewOk] = useState(false);
  const showSimulationControl = VAKEELDESK_CONFIG.isPreviewSimulationAllowed;

  const updateField = <K extends keyof DemoFormInputValues>(
    field: K,
    value: DemoFormInputValues[K]
  ) => {
    setValues((prev) => ({ ...prev, [field]: value }));
    if (field === 'fullName' || field === 'email' || field === 'phone') {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateDemoRequest(values);
    setErrors(validationErrors);
    setResult(null);

    if (validationErrors.fullName) {
      fullNameRef.current?.focus();
      return;
    }
    if (validationErrors.email) {
      emailRef.current?.focus();
      return;
    }
    if (validationErrors.phone) {
      phoneRef.current?.focus();
      return;
    }

    const payload = buildDemoRequestPayload(values);
    setIsSubmitting(true);

    try {
      const response = await submitDemoRequest(payload, {
        simulatePreviewOk: showSimulationControl && simulatePreviewOk,
      });
      setResult(response);
      if (response.ok) {
        setValues(INITIAL_VALUES);
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <section
      id="request-demo"
      ref={sectionRef}
      className="relative overflow-hidden border-b border-outline bg-obsidian py-20 lg:py-28"
    >
      <SceneBackdrop
        scene="image_2_study"
        containerRef={sectionRef}
        variant="right"
        imageOpacityClass="opacity-44"
        parallaxDistance={26}
      />

      <div className="relative z-10 mx-auto grid max-w-6xl grid-cols-1 items-start gap-14 px-5 sm:px-6 lg:grid-cols-12 lg:px-10">
        {/* Left guidance column — open typographic structure, zero stacked boxes */}
        <div className="vd-reveal-left space-y-8 lg:col-span-5">
          <div>
            <p className="font-mono text-xs font-medium tracking-[0.15em] text-champagne uppercase">
              § 12 · Schedule a Walkthrough
            </p>
            <h2
              className="mt-3 font-display text-[clamp(1.9rem,3.5vw,2.75rem)] leading-[1.08] tracking-[-0.015em] text-parchment"
              style={{ textWrap: 'balance' }}
            >
              <span className="vd-text-mask">
                <span className="vd-text-mask-inner">
                  See how {BRAND_INFO.productName} fits your chambers.
                </span>
              </span>
            </h2>
            <p className="mt-4 max-w-[46ch] text-[15px] leading-[1.68] text-parchment-muted">
              Request a guided walkthrough tailored to your practice size and court schedule.
            </p>
          </div>

          <div className="border-t border-outline pt-6">
            <h3 className="font-mono text-xs font-semibold tracking-[0.12em] text-champagne uppercase">
              During the Walkthrough
            </h3>
            <ul className="mt-4 space-y-3 text-[14px] leading-relaxed text-parchment-muted">
              <li>
                <strong className="font-semibold text-parchment">Case management:</strong> Structuring
                matter records, parties, and stage notes.
              </li>
              <li>
                <strong className="font-semibold text-parchment">Hearing scheduling:</strong> Reviewing
                upcoming court dates and logging outcomes.
              </li>
              <li>
                <strong className="font-semibold text-parchment">Document organization:</strong> Linking
                pleadings, orders, and notices to each case.
              </li>
              <li>
                <strong className="font-semibold text-parchment">Office collaboration:</strong>{' '}
                Coordinating counsel, clerks, and role permissions where configured.
              </li>
            </ul>
          </div>

          <div className="border-t border-outline pt-6">
            <h3 className="font-mono text-xs font-semibold tracking-[0.12em] text-parchment uppercase">
              Already have a workspace account?
            </h3>
            <p className="mt-2 text-[14px] leading-relaxed text-stone">
              Existing users can sign in directly through the configured {BRAND_INFO.productName}{' '}
              workspace route.
            </p>
            <button
              type="button"
              onClick={onOpenLogin}
              className="vd-btn mt-3 inline-flex min-h-[36px] items-center gap-1.5 font-mono text-xs font-semibold tracking-[0.08em] text-champagne uppercase hover:text-parchment"
            >
              <span>Login to Workspace</span>
              <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
            </button>
          </div>

          <div
            role="note"
            className="border-t border-champagne/60 pt-4 text-[13px] leading-relaxed text-parchment-muted"
          >
            <strong className="font-semibold text-champagne">Confidentiality Notice:</strong> Please
            do not include client names, active case numbers, or privileged matter details in this
            enquiry.
          </div>
        </div>

        {/* Right authoritative walkthrough enquiry form */}
        <div className="vd-reveal-right border-t-2 border-champagne bg-charcoal/90 px-6 py-8 backdrop-blur-[2px] sm:px-9 sm:py-10 lg:col-span-7">
          <div className="mb-7 flex flex-wrap items-baseline justify-between gap-2 border-b border-outline pb-4">
            <span className="font-display text-[26px] leading-none text-parchment">
              Walkthrough Request
            </span>
            <span className="font-mono text-xs text-stone">Fields marked * are required</span>
          </div>

          <form onSubmit={handleSubmit} noValidate className="space-y-6">
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2">
              <div className="flex flex-col gap-2">
                <label htmlFor="vd-full-name" className="text-[13px] font-semibold text-parchment">
                  Full name <span className="text-champagne" aria-hidden="true">*</span>
                </label>
                <input
                  id="vd-full-name"
                  ref={fullNameRef}
                  type="text"
                  required
                  autoComplete="name"
                  value={values.fullName}
                  aria-invalid={Boolean(errors.fullName)}
                  aria-describedby={errors.fullName ? 'vd-err-name' : undefined}
                  onChange={(e) => updateField('fullName', e.target.value)}
                  placeholder="Adv. Priya Nair"
                  className="min-h-[46px] w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 text-[15px] text-parchment placeholder:text-stone/70 transition-colors focus:border-champagne"
                />
                {errors.fullName && (
                  <span id="vd-err-name" role="alert" className="text-[13px] text-error">
                    {errors.fullName}
                  </span>
                )}
              </div>

              <div className="flex flex-col gap-2">
                <label htmlFor="vd-email" className="text-[13px] font-semibold text-parchment">
                  Professional email <span className="text-champagne" aria-hidden="true">*</span>
                </label>
                <input
                  id="vd-email"
                  ref={emailRef}
                  type="email"
                  required
                  autoComplete="email"
                  inputMode="email"
                  value={values.email}
                  aria-invalid={Boolean(errors.email)}
                  aria-describedby={errors.email ? 'vd-err-email' : undefined}
                  onChange={(e) => updateField('email', e.target.value)}
                  placeholder="priya@chambers.in"
                  className="min-h-[46px] w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 text-[15px] text-parchment placeholder:text-stone/70 transition-colors focus:border-champagne"
                />
                {errors.email && (
                  <span id="vd-err-email" role="alert" className="text-[13px] text-error">
                    {errors.email}
                  </span>
                )}
              </div>
            </div>

            <div className="grid grid-cols-1 gap-6 sm:grid-cols-2">
              <div className="flex flex-col gap-2">
                <label htmlFor="vd-firm" className="text-[13px] font-semibold text-parchment">
                  Office or firm name{' '}
                  <span className="font-normal text-stone">(optional)</span>
                </label>
                <input
                  id="vd-firm"
                  type="text"
                  autoComplete="organization"
                  value={values.firmName}
                  onChange={(e) => updateField('firmName', e.target.value)}
                  placeholder="Nair & Associates"
                  className="min-h-[46px] w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 text-[15px] text-parchment placeholder:text-stone/70 transition-colors focus:border-champagne"
                />
              </div>

              <div className="flex flex-col gap-2">
                <label htmlFor="vd-office-size" className="text-[13px] font-semibold text-parchment">
                  Office size <span className="font-normal text-stone">(optional)</span>
                </label>
                <select
                  id="vd-office-size"
                  value={values.officeSize}
                  onChange={(e) => updateField('officeSize', e.target.value as OfficeSizeOption)}
                  className="min-h-[46px] w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 text-[15px] text-parchment transition-colors focus:border-champagne"
                >
                  <option value="">Select office size</option>
                  <option value="solo">Solo practitioner (1)</option>
                  <option value="2-5">2 – 5 members</option>
                  <option value="6-20">6 – 20 members</option>
                  <option value="21+">21+ members</option>
                </select>
              </div>
            </div>

            <div className="flex flex-col gap-2">
              <label htmlFor="vd-phone" className="text-[13px] font-semibold text-parchment">
                Phone number <span className="font-normal text-stone">(optional)</span>
              </label>
              <input
                id="vd-phone"
                ref={phoneRef}
                type="tel"
                autoComplete="tel"
                inputMode="tel"
                value={values.phone}
                aria-invalid={Boolean(errors.phone)}
                aria-describedby={errors.phone ? 'vd-err-phone' : undefined}
                onChange={(e) => updateField('phone', e.target.value)}
                placeholder="+91 98765 43210"
                className="min-h-[46px] w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 text-[15px] text-parchment placeholder:text-stone/70 transition-colors focus:border-champagne"
              />
              {errors.phone && (
                <span id="vd-err-phone" role="alert" className="text-[13px] text-error">
                  {errors.phone}
                </span>
              )}
            </div>

            <div className="flex flex-col gap-2">
              <label htmlFor="vd-message" className="text-[13px] font-semibold text-parchment">
                Additional requirements <span className="font-normal text-stone">(optional)</span>
              </label>
              <textarea
                id="vd-message"
                rows={3}
                value={values.additionalRequirements}
                onChange={(e) => updateField('additionalRequirements', e.target.value)}
                placeholder="Share general workflow goals (e.g., managing hearing dates across courts or organizing chamber documents)."
                className="w-full rounded-[2px] border border-outline-strong bg-obsidian px-3.5 py-3 text-[15px] text-parchment placeholder:text-stone/70 transition-colors focus:border-champagne"
              />
            </div>

            <p className="text-[13px] leading-relaxed text-stone">
              Contact details are used solely to review your request and coordinate onboarding in
              accordance with the{' '}
              <button
                type="button"
                onClick={onOpenPrivacy}
                className="font-medium text-champagne underline underline-offset-4 hover:text-parchment"
              >
                Privacy Policy
              </button>
              .
            </p>

            <div className="flex flex-wrap items-center gap-4">
              <button
                type="submit"
                disabled={isSubmitting}
                aria-busy={isSubmitting}
                className="vd-btn inline-flex min-h-[48px] w-full items-center justify-center rounded-[2px] bg-champagne px-8 py-3 text-[14px] font-semibold text-on-champagne hover:bg-parchment disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
              >
                {isSubmitting ? 'Submitting Request...' : 'Request Walkthrough'}
              </button>
              {showSimulationControl && (
                <span className="font-mono text-[11px] text-stone">
                  Frontend preview only · No live backend submission
                </span>
              )}
            </div>

            {result && (
              <div
                role="status"
                aria-live="polite"
                className={`border-t px-4 py-4 text-[14px] leading-relaxed ${
                  result.ok
                    ? result.simulated
                      ? 'border-champagne bg-obsidian/80 text-champagne-light'
                      : 'border-success bg-obsidian/80 text-success'
                    : 'border-error bg-obsidian/80 text-error'
                }`}
              >
                {result.message}
              </div>
            )}

            {/* Strictly development/preview-only simulation control — never rendered in standard production builds */}
            {showSimulationControl && (
              <div className="flex flex-wrap items-center justify-between gap-3 border-t border-outline pt-4 font-mono text-xs text-stone">
                <span>
                  Dev preview · Target:{' '}
                  <code className="text-champagne">{VAKEELDESK_CONFIG.demoRequestEndpoint}</code>
                </span>
                <label className="inline-flex cursor-pointer items-center gap-2 text-parchment-muted">
                  <input
                    type="checkbox"
                    checked={simulatePreviewOk}
                    onChange={(e) => setSimulatePreviewOk(e.target.checked)}
                    className="h-4 w-4 rounded-[2px] border-outline-strong bg-obsidian accent-champagne"
                  />
                  <span>Preview Mode: Simulate 200 OK</span>
                </label>
              </div>
            )}
          </form>
        </div>
      </div>
    </section>
  );
}
