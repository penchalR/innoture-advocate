import { Platform } from 'react-native';

/**
 * VakeelDesk Design System — Chambers Noir framing + Warm Parchment workspace.
 *
 * Landing & Auth screens use the deep Chambers Noir obsidian palette extracted
 * from the Google AI Studio export. Authenticated operational screens pair an
 * obsidian Chambers sidebar with a glare-free warm parchment canvas tuned for
 * multi-hour legal reading, case ledgers, and pleading review.
 */
export const Noir = {
  obsidian: '#0C1110',
  obsidianDeep: '#090D0C',
  charcoal: '#141B19',
  charcoalElevated: '#1A2320',
  forestTint: '#13221D',
  parchment: '#F4F1EA',
  parchmentMuted: '#D5D0C6',
  stone: '#A6B0AA',
  champagne: '#C8A97E',
  champagneLight: '#DFC7A4',
  champagneMuted: '#9A815D',
  onChampagne: '#0C1110',
  outline: '#2B3632',
  outlineStrong: '#405049',
  outlineSubtle: '#202926',
  danger: '#F87171',
  dangerFaint: '#2C1515',
  dangerBorder: '#5C2626',
} as const;

export const Workspace = {
  canvas: '#F5F2EB',
  surface: '#FFFFFF',
  surfaceSubtle: '#FAF8F4',
  surfaceMuted: '#EDE8DD',
  surfaceHover: '#F3EEE4',
  border: '#DDD6C7',
  borderStrong: '#C5BBA6',
  borderSubtle: '#E9E3D7',
  ink: '#141917',
  inkBody: '#343C38',
  inkMuted: '#5D6661',
  inkLight: '#7A837E',
  brass: '#8A652E',
  brassHover: '#6E4E20',
  brassSoft: '#F3EBD9',
  brassBorder: '#D8C39C',
  onBrass: '#FFFFFF',
  primary: '#0F1614',
  primaryHover: '#1D2925',
  onPrimary: '#F4F1EA',
  success: '#166534',
  successBg: '#E8F5EC',
  successBorder: '#B7DFC2',
  warning: '#92400E',
  warningBg: '#FDF3DD',
  warningBorder: '#EED39A',
  danger: '#991B1B',
  dangerBg: '#FCEAEA',
  dangerBorder: '#E8B8B8',
  info: '#1E40AF',
  infoBg: '#EBF2FE',
  infoBorder: '#BCD1F8',
  neutralBg: '#EFEBE1',
  neutralBorder: '#D6CFC0',
} as const;

/**
 * Tokens preserves backward compatibility with existing Noir references
 * (used by AuthShell, login, register, forgot-password, accept-invite, select-office).
 */
export const Tokens = {
  obsidian: Noir.obsidian,
  obsidianDeep: Noir.obsidianDeep,
  charcoal: Noir.charcoal,
  charcoalElevated: Noir.charcoalElevated,
  forestTint: Noir.forestTint,
  parchment: Noir.parchment,
  parchmentMuted: Noir.parchmentMuted,
  stone: Noir.stone,
  champagne: Noir.champagne,
  champagneLight: Noir.champagneLight,
  champagneMuted: Noir.champagneMuted,
  onChampagne: Noir.onChampagne,
  outline: Noir.outline,
  outlineStrong: Noir.outlineStrong,
  outlineSubtle: Noir.outlineSubtle,
  success: Workspace.success,
  successFaint: Workspace.successBg,
  successBorder: Workspace.successBorder,
  warning: Workspace.warning,
  warningFaint: Workspace.warningBg,
  warningBorder: Workspace.warningBorder,
  danger: Noir.danger,
  dangerFaint: Noir.dangerFaint,
  dangerBorder: Noir.dangerBorder,
  info: Workspace.info,
  infoFaint: Workspace.infoBg,
  infoBorder: Workspace.infoBorder,
} as const;

/**
 * Workspace-oriented Palette alias for operational screens.
 */
export const Palette = {
  navy: Workspace.ink,
  navySoft: Workspace.brass,
  navyFaint: Workspace.brassSoft,
  gold: Workspace.brass,
  goldFaint: Workspace.brassSoft,
  background: Workspace.canvas,
  surface: Workspace.surface,
  surfaceElevated: Workspace.surfaceSubtle,
  border: Workspace.border,
  borderStrong: Workspace.borderStrong,
  borderSubtle: Workspace.borderSubtle,
  text: Workspace.ink,
  textMuted: Workspace.inkBody,
  textSecondary: Workspace.inkMuted,
  danger: Workspace.danger,
  dangerFaint: Workspace.dangerBg,
  success: Workspace.success,
  successFaint: Workspace.successBg,
  warning: Workspace.warning,
  warningFaint: Workspace.warningBg,
  info: Workspace.info,
  infoFaint: Workspace.infoBg,
} as const;

export const Fonts = {
  display: Platform.select({
    web: '"Instrument Serif", Georgia, "Times New Roman", serif',
    ios: 'Georgia',
    android: 'serif',
    default: 'Georgia',
  }),
  body: Platform.select({
    web: '"Inter", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif',
    default: undefined,
  }),
  mono: Platform.select({
    web: '"JetBrains Mono", ui-monospace, SFMono-Regular, Menlo, monospace',
    ios: 'Menlo',
    android: 'monospace',
    default: 'monospace',
  }),
} as const;

export const Spacing = {
  xs: 4,
  s: 8,
  m: 12,
  l: 16,
  xl: 24,
  xxl: 32,
} as const;

/** Crisp architectural corners across both landing and workspace. */
export const Radius = {
  sharp: 2,
  s: 2,
  m: 2,
  l: 2,
} as const;
