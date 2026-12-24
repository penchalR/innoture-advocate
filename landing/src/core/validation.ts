import type { DemoRequestErrors, DemoRequestPayload, OfficeSizeOption } from './types';

export interface DemoFormInputValues {
  fullName: string;
  email: string;
  firmName: string;
  officeSize: OfficeSizeOption;
  phone: string;
  additionalRequirements: string;
}

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_PATTERN = /^[+\d\s()-]{7,20}$/;

/**
 * Pure platform-independent validation usable in React Web, React Native, or TanStack Query mutations.
 */
export function validateDemoRequest(values: DemoFormInputValues): DemoRequestErrors {
  const errors: DemoRequestErrors = {};
  const fullName = values.fullName.trim();
  const email = values.email.trim();
  const phone = values.phone.trim();

  if (!fullName) {
    errors.fullName = 'Please enter your full name.';
  } else if (fullName.length < 2) {
    errors.fullName = 'Please enter at least 2 characters for your name.';
  }

  if (!email || !EMAIL_PATTERN.test(email)) {
    errors.email = 'Please enter a valid professional email address.';
  }

  if (phone && !PHONE_PATTERN.test(phone)) {
    errors.phone = 'Please enter a valid phone number (7–20 digits).';
  }

  return errors;
}

export function buildDemoRequestPayload(values: DemoFormInputValues): DemoRequestPayload {
  const firmName = values.firmName.trim();
  const phone = values.phone.trim();
  const additionalRequirements = values.additionalRequirements.trim();

  return {
    fullName: values.fullName.trim(),
    email: values.email.trim(),
    firmName: firmName || undefined,
    officeSize: values.officeSize || undefined,
    phone: phone || undefined,
    additionalRequirements: additionalRequirements || undefined,
    submittedAt: new Date().toISOString(),
  };
}
