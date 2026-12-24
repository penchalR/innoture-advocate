/**
 * Platform-independent Chambers Noir design tokens for VakeelDesk.
 * Reusable across React Web, Expo Router, React Native Web, and NativeWind/StyleSheet.
 */

export const VAKEELDESK_COLORS = {
  obsidian: '#0C1110',
  obsidianDeep: '#090D0C',
  charcoal: '#141B19',
  charcoalElevated: '#1A2320',
  forestTint: '#13221D',
  parchment: '#F4F1EA',
  parchmentMuted: '#CFCAC0',
  stone: '#A2ABA6',
  champagne: '#C8A97E',
  champagneLight: '#DFC7A4',
  champagneMuted: '#9A815D',
  onChampagne: '#0C1110',
  outline: '#2B3632',
  outlineStrong: '#3E4D47',
  outlineSubtle: '#1F2825',
  error: '#F87171',
  success: '#6EE7B7',
} as const;

export const VAKEELDESK_TYPOGRAPHY = {
  displayFamily: 'Instrument Serif',
  bodyFamily: 'Inter',
  monoFamily: 'JetBrains Mono',
  weights: {
    regular: '400',
    medium: '500',
    semibold: '600',
    bold: '700',
  },
} as const;

export const VAKEELDESK_SPACING = {
  xs: 4,
  sm: 8,
  md: 16,
  lg: 24,
  xl: 32,
  sectionDesktop: 96,
  sectionMobile: 64,
} as const;

export const VAKEELDESK_RADII = {
  sharp: 2,
} as const;
