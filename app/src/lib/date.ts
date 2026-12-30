const MS_PER_DAY = 86_400_000;

export function toISO(date: Date): string {
  const y = date.getFullYear();
  const m = `${date.getMonth() + 1}`.padStart(2, '0');
  const d = `${date.getDate()}`.padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function parseISO(iso: string): Date {
  const [y, m, d] = iso.split('-').map((part) => Number.parseInt(part, 10));
  return new Date(y, (m ?? 1) - 1, d ?? 1);
}

export function todayISO(): string {
  return toISO(new Date());
}

export function addDays(iso: string, days: number): string {
  const date = parseISO(iso);
  return toISO(new Date(date.getTime() + days * MS_PER_DAY));
}

export function isValidISO(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    return false;
  }
  const parsed = parseISO(value);
  return !Number.isNaN(parsed.getTime()) && toISO(parsed) === value;
}

export const DATE_INPUT_HINT = 'Enter a valid date as DD/MM/YYYY or YYYY-MM-DD.';

/** Converts a typed day-first or ISO calendar date to the API's ISO format. */
export function normalizeDateInput(value: string): string | null {
  const input = value.trim();
  const dayFirst = /^(\d{1,2})([/-])(\d{1,2})\2(\d{4})$/.exec(input);
  const iso = dayFirst
    ? `${dayFirst[4]}-${dayFirst[3].padStart(2, '0')}-${dayFirst[1].padStart(2, '0')}`
    : input;
  return isValidISO(iso) ? iso : null;
}

/** Monday-based week containing the given date. */
export function weekStart(iso: string): string {
  const date = parseISO(iso);
  const offset = (date.getDay() + 6) % 7;
  return addDays(iso, -offset);
}

export function weekDates(iso: string): string[] {
  const start = weekStart(iso);
  return Array.from({ length: 7 }, (_, i) => addDays(start, i));
}

export interface MonthCell {
  iso: string | null;
  day: number;
  inMonth: boolean;
}

export interface YearMonth {
  year: number;
  month: number; // 0-based
}

export function monthGrid({ year, month }: YearMonth): MonthCell[] {
  const first = new Date(year, month, 1);
  const lead = (first.getDay() + 6) % 7;
  const cells: MonthCell[] = [];
  for (let i = 0; i < lead; i += 1) {
    cells.push({ iso: null, day: 0, inMonth: false });
  }
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  for (let day = 1; day <= daysInMonth; day += 1) {
    cells.push({ iso: toISO(new Date(year, month, day)), day, inMonth: true });
  }
  while (cells.length % 7 !== 0) {
    cells.push({ iso: null, day: 0, inMonth: false });
  }
  return cells;
}

export function monthDates({ year, month }: YearMonth): string[] {
  const daysInMonth = new Date(year, month + 1, 0).getDate();
  return Array.from({ length: daysInMonth }, (_, i) => toISO(new Date(year, month, i + 1)));
}

export const WEEKDAY_LABELS = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];

export function monthLabel({ year, month }: YearMonth): string {
  return new Date(year, month, 1).toLocaleDateString(undefined, { month: 'long', year: 'numeric' });
}

export function formatFriendly(iso?: string | null): string {
  if (!iso) {
    return '—';
  }
  const date = parseISO(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return date.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });
}

export function formatShort(iso?: string | null): string {
  if (!iso) {
    return '—';
  }
  return iso;
}
