import { Pressable, Text, type PressableStateCallbackType } from 'react-native';

import { Palette, Radius, Spacing } from '@/constants/theme';

type Variant = 'primary' | 'secondary' | 'gold' | 'danger' | 'ghost';

const variantStyles: Record<Variant, { idle: object; pressed: object; text: object }> = {
  primary: {
    idle: { backgroundColor: Palette.navy },
    pressed: { backgroundColor: Palette.navySoft },
    text: { color: '#ffffff' },
  },
  secondary: {
    idle: { backgroundColor: Palette.navyFaint },
    pressed: { backgroundColor: Palette.navy },
    text: { color: Palette.navy },
  },
  gold: {
    idle: { backgroundColor: Palette.gold },
    pressed: { backgroundColor: '#a8871c' },
    text: { color: '#ffffff' },
  },
  danger: {
    idle: { backgroundColor: Palette.dangerFaint },
    pressed: { backgroundColor: Palette.danger },
    text: { color: Palette.danger },
  },
  ghost: {
    idle: { backgroundColor: 'transparent', borderWidth: 1, borderColor: Palette.border },
    pressed: { backgroundColor: Palette.surface },
    text: { color: Palette.text },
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
      <Text style={[stylesBaseText, sizing.text, styles.text, disabled ? textDisabled : null]}>
        {title}
      </Text>
    </Pressable>
  );
}

const stylesBase = {
  borderRadius: Radius.m,
  alignItems: 'center' as const,
  justifyContent: 'center' as const,
};
const stylesBaseText = {
  fontSize: 16,
  fontWeight: '600' as const,
};

const stylesRegular = {
  base: { paddingHorizontal: Spacing.xl, paddingVertical: Spacing.l },
  text: { fontSize: 16, fontWeight: '600' as const },
};

const stylesSmall = {
  base: { paddingHorizontal: Spacing.l, paddingVertical: Spacing.s },
  text: { fontSize: 13, fontWeight: '600' as const },
};

const stylesDisabled = { opacity: 0.5 };
const textDisabled = { color: Palette.textSecondary };
