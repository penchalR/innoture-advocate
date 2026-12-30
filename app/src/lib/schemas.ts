import { z } from 'zod';

import { DATE_INPUT_HINT, normalizeDateInput } from '@/lib/date';

const optionalText = z
  .string()
  .trim()
  .transform((value) => (value === '' ? undefined : value))
  .optional();

const optionalDate = z
  .string()
  .trim()
  .transform((value, ctx) => {
    if (!value) return undefined;
    const date = normalizeDateInput(value);
    if (date === null) {
      ctx.addIssue({ code: 'custom', message: DATE_INPUT_HINT });
      return z.NEVER;
    }
    return date;
  })
  .optional();

export const caseFormSchema = z.object({
  caseNumber: z.string().trim().min(1, 'Case number is required.'),
  caseYear: z.preprocess(
    (value) => typeof value === 'string' && value.trim() === '' ? undefined : value,
    z.coerce.number().int().min(1900).max(2200).optional(),
  ),
  cnrNumber: optionalText,
  caseTypeId: z.string().trim().min(1, 'Case type is required.'),
  title: z.string().trim().min(1, 'Title is required.'),
  courtId: z.string().trim().min(1, 'Court is required.'),
  courtHall: optionalText,
  judgeName: optionalText,
  clientId: optionalText,
  representingParty: optionalText,
  oppositeParty: optionalText,
  oppositeAdvocate: optionalText,
  filingDate: optionalDate,
  registrationDate: optionalDate,
  stageId: optionalText,
  assignedAdvocateId: optionalText,
  priority: optionalText,
  remarks: optionalText,
  firstHearingDate: optionalDate,
  firstHearingPurposeId: optionalText,
});

export type CaseFormValues = z.input<typeof caseFormSchema>;

export const hearingUpdateSchema = z.object({
  attendedAdvocateId: optionalText,
  proceedings: z.string().trim().min(1, 'Proceedings are required.'),
  courtDirections: optionalText,
  outcome: z.string().trim().min(1, 'Select an outcome.'),
  stageId: optionalText,
  nextHearingDate: optionalDate,
  nextHearingPurposeId: optionalText,
  documentsRequired: optionalText,
  filingDeadline: optionalDate,
  followUpActions: optionalText,
  remarks: optionalText,
});

export type HearingUpdateValues = z.input<typeof hearingUpdateSchema>;

export const loginSchema = z.object({
  email: z.string().trim().min(1, 'Email is required.').email('Enter a valid email address.'),
  password: z.string().min(1, 'Password is required.'),
});

export type LoginValues = z.infer<typeof loginSchema>;

export function zodMessage(error: unknown): string | null {
  if (error && typeof error === 'object' && 'issues' in error) {
    const issues = (error as { issues?: { message: string }[] }).issues;
    if (issues && issues.length > 0) {
      return issues[0].message;
    }
  }
  return null;
}
