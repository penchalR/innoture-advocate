import { StyleSheet, View, type ViewProps } from 'react-native';

import { Palette, Radius, Spacing } from '@/constants/theme';

export interface ThemedViewProps extends ViewProps {
  surface?: 'page' | 'card' | 'soft';
}

export function ThemedView({ surface = 'page', style, ...rest }: ThemedViewProps) {
  return <View style={[surface === 'page' ? styles.page : null, styles[surface], style]} {...rest} />;
}

const styles = StyleSheet.create({
  page: {
    flex: 1,
    backgroundColor: Palette.background,
  },
  card: {
    backgroundColor: Palette.background,
    borderColor: Palette.border,
    borderWidth: StyleSheet.hairlineWidth,
    borderRadius: Radius.l,
    padding: Spacing.m,
  },
  soft: {
    backgroundColor: Palette.surface,
    borderRadius: Radius.m,
    padding: Spacing.m,
  },
});
