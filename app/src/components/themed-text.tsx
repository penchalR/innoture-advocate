import { StyleSheet, Text, type TextProps } from 'react-native';

import { Palette } from '@/constants/theme';

export type ThemedTextType =
  | 'default'
  | 'title'
  | 'section'
  | 'cardTitle'
  | 'small'
  | 'muted'
  | 'chip'
  | 'value';

export interface ThemedTextProps extends TextProps {
  type?: ThemedTextType;
}

export function ThemedText({ style, type = 'default', ...rest }: ThemedTextProps) {
  return <Text style={[styles.default, styles[type], style]} {...rest} />;
}

const styles = StyleSheet.create({
  default: {
    color: Palette.text,
    fontSize: 16,
    lineHeight: 24,
  },
  title: {
    fontSize: 28,
    lineHeight: 36,
    fontWeight: '700',
    color: Palette.navy,
  },
  section: {
    fontSize: 20,
    lineHeight: 28,
    fontWeight: '700',
    color: Palette.navy,
  },
  cardTitle: {
    fontSize: 15,
    lineHeight: 21,
    fontWeight: '600',
  },
  small: {
    fontSize: 13,
    lineHeight: 18,
  },
  muted: {
    fontSize: 13,
    lineHeight: 18,
    color: Palette.textSecondary,
  },
  chip: {
    fontSize: 13,
    lineHeight: 18,
    fontWeight: '600',
  },
  value: {
    fontSize: 22,
    lineHeight: 30,
    fontWeight: '700',
    color: Palette.navy,
  },
});
