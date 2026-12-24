import { StyleSheet, Text, type TextProps } from 'react-native';

import { Fonts, Noir, Workspace } from '@/constants/theme';

export type ThemedTextType =
  | 'default'
  | 'title'
  | 'section'
  | 'cardTitle'
  | 'small'
  | 'muted'
  | 'chip'
  | 'value'
  | 'mono'
  | 'eyebrow';

export interface ThemedTextProps extends TextProps {
  type?: ThemedTextType;
  tone?: 'workspace' | 'noir';
}

export function ThemedText({ style, type = 'default', tone = 'workspace', ...rest }: ThemedTextProps) {
  return (
    <Text
      style={[
        styles.default,
        styles[type],
        tone === 'noir' ? noirOverrides[type] : null,
        style,
      ]}
      {...rest}
    />
  );
}

const styles = StyleSheet.create({
  default: {
    color: Workspace.ink,
    fontFamily: Fonts.body,
    fontSize: 15,
    lineHeight: 22,
  },
  title: {
    fontFamily: Fonts.display,
    fontSize: 34,
    lineHeight: 38,
    fontWeight: '400',
    letterSpacing: -0.35,
    color: Workspace.ink,
  },
  section: {
    fontFamily: Fonts.display,
    fontSize: 22,
    lineHeight: 28,
    fontWeight: '400',
    letterSpacing: -0.15,
    color: Workspace.ink,
  },
  cardTitle: {
    fontFamily: Fonts.body,
    fontSize: 15,
    lineHeight: 21,
    fontWeight: '600',
    color: Workspace.ink,
  },
  small: {
    fontFamily: Fonts.body,
    fontSize: 13.5,
    lineHeight: 20,
    color: Workspace.inkBody,
  },
  muted: {
    fontFamily: Fonts.body,
    fontSize: 13,
    lineHeight: 18,
    color: Workspace.inkMuted,
  },
  chip: {
    fontFamily: Fonts.body,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: '500',
    letterSpacing: 0.15,
  },
  value: {
    fontFamily: Fonts.mono,
    fontSize: 26,
    lineHeight: 32,
    fontWeight: '500',
    color: Workspace.ink,
    fontVariant: ['tabular-nums'],
  },
  mono: {
    fontFamily: Fonts.mono,
    fontSize: 12,
    lineHeight: 18,
    color: Workspace.brass,
    fontVariant: ['tabular-nums'],
  },
  eyebrow: {
    fontFamily: Fonts.mono,
    fontSize: 11,
    lineHeight: 15,
    fontWeight: '500',
    letterSpacing: 1.4,
    textTransform: 'uppercase',
    color: Workspace.brass,
  },
});

const noirOverrides = StyleSheet.create({
  default: { color: Noir.parchment },
  title: { color: Noir.parchment },
  section: { color: Noir.parchment },
  cardTitle: { color: Noir.parchment },
  small: { color: Noir.parchmentMuted },
  muted: { color: Noir.stone },
  chip: { color: Noir.parchmentMuted },
  value: { color: Noir.parchment },
  mono: { color: Noir.champagneLight },
  eyebrow: { color: Noir.champagne },
});
