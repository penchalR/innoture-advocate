import { StyleSheet, View, type ViewProps } from 'react-native';

import { Radius, Spacing, Workspace } from '@/constants/theme';

export interface ThemedViewProps extends ViewProps {
  surface?: 'page' | 'card' | 'soft';
}

export function ThemedView({ surface = 'page', style, ...rest }: ThemedViewProps) {
  return <View style={[surface === 'page' ? styles.page : null, styles[surface], style]} {...rest} />;
}

const styles = StyleSheet.create({
  page: {
    flex: 1,
    backgroundColor: Workspace.canvas,
  },
  card: {
    backgroundColor: Workspace.surface,
    borderColor: Workspace.border,
    borderWidth: 1,
    borderRadius: Radius.sharp,
    padding: Spacing.l,
  },
  soft: {
    backgroundColor: Workspace.surfaceSubtle,
    borderColor: Workspace.borderSubtle,
    borderWidth: 1,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
});
