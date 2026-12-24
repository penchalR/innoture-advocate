import { Pressable, Text, type PressableStateCallbackType } from 'react-native';

import { Fonts, Noir, Radius, Spacing, Workspace } from '@/constants/theme';

type Variant = 'primary' | 'secondary' | 'gold' | 'danger' | 'ghost' | 'noirGold' | 'noirGhost';

const variantStyles: Record<Variant, { idle: object; pressed: object; text: object }> = {
  primary: {
    idle: { backgroundColor: Workspace.primary, borderWidth: 1, borderColor: Workspace.primary },
    pressed: { backgroundColor: Workspace.primaryHover, borderColor: Workspace.primaryHover },
    text: { color: Workspace.onPrimary },
  },
  gold: {
    idle: { backgroundColor: Workspace.brass, borderWidth: 1, borderColor: Workspace.brass },
    pressed: { backgroundColor: Workspace.brassHover, borderColor: Workspace.brassHover },
    text: { color: Workspace.onBrass },
  },
  secondary: {
    idle: { backgroundColor: Workspace.surface, borderWidth: 1, borderColor: Workspace.borderStrong },
    pressed: { backgroundColor: Workspace.surfaceHover, borderColor: Workspace.brass },
    text: { color: Workspace.ink },
  },
  danger: {
    idle: { backgroundColor: Workspace.dangerBg, borderWidth: 1, borderColor: Workspace.dangerBorder },
    pressed: { backgroundColor: Workspace.danger, borderColor: Workspace.danger },
    text: { color: Workspace.danger },
  },
  ghost: {
    idle: { backgroundColor: 'transparent', borderWidth: 1, borderColor: Workspace.borderStrong },
    pressed: { backgroundColor: Workspace.surfaceMuted, borderColor: Workspace.inkMuted },
    text: { color: Workspace.inkBody },
  },
  noirGold: {
    idle: { backgroundColor: Noir.champagne, borderWidth: 1, borderColor: Noir.champagne },
    pressed: { backgroundColor: Noir.parchment, borderColor: Noir.parchment },
    text: { color: Noir.onChampagne },
  },
  noirGhost: {
    idle: { backgroundColor: 'transparent', borderWidth: 1, borderColor: Noir.outlineStrong },
    pressed: { backgroundColor: Noir.charcoal, borderColor: Noir.champagne },
    text: { color: Noir.parchmentMuted },
  },
};

export interface ThemedButtonProps {
  title: string;
  onPress: () => void;
  variant?: Variant;
  disabled?: boolean;
  small?: boolean;
}

export function ThemedButton({ title, onPress, variant = 'primary', disabled, small }: ThemedButtonProps) {
  const styles = variantStyles[variant];
  const sizing = small ? stylesSmall : stylesRegular;
  return (
    <Pressable
      onPress={onPress}
      disabled={disabled}
      accessibilityRole="button"
      accessibilityLabel={title}
      style={({ pressed }: PressableStateCallbackType) => [
        stylesBase,
        sizing.base,
        styles.idle,
        pressed ? styles.pressed : null,
        disabled ? stylesDisabled : null,
      ]}
    >
      <Text style={[stylesBaseText, sizing.text, styles.text]}>
        {title}
      </Text>
    </Pressable>
  );
}

const stylesBase = {
  borderRadius: Radius.sharp,
  alignItems: 'center' as const,
  justifyContent: 'center' as const,
  minHeight: 34,
};

const stylesBaseText = {
  fontFamily: Fonts.body,
  fontWeight: '600' as const,
  letterSpacing: 0.15,
};

const stylesRegular = {
  base: { paddingHorizontal: Spacing.xl, paddingVertical: 11, minHeight: 42 },
  text: { fontSize: 13.5 },
};

const stylesSmall = {
  base: { paddingHorizontal: 13, paddingVertical: 6, minHeight: 32 },
  text: { fontSize: 12 },
};

const stylesDisabled = { opacity: 0.48 };
