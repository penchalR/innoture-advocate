import { useMemo, useState } from 'react';
import {
  FlatList,
  Modal,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
} from 'react-native';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Palette, Radius, Spacing } from '@/constants/theme';

export function Screen({ children, refresh }: { children: React.ReactNode; refresh?: () => void }) {
  const [refreshing, setRefreshing] = useState(false);
  const onRefresh = refresh
    ? async () => {
        setRefreshing(true);
        try {
          await Promise.resolve(refresh());
        } finally {
          setRefreshing(false);
        }
      }
    : undefined;
  return (
    <ThemedView style={styles.screen}>
      <ScrollView
        contentContainerStyle={styles.content}
        refreshControl={
          onRefresh ? (
            <RefreshControl refreshing={refreshing} onRefresh={() => void onRefresh()} tintColor={Palette.navy} />
          ) : undefined
        }
      >
        {children}
      </ScrollView>
    </ThemedView>
  );
}

export function SectionTitle({ children }: { children: React.ReactNode }) {
  return <ThemedText type="section" style={styles.sectionTitle}>{children}</ThemedText>;
}

export function Card({ children, style }: { children: React.ReactNode; style?: object }) {
  return (
    <ThemedView surface="card" style={[styles.card, style]}>
      {children}
    </ThemedView>
  );
}

export function KeyValue({ label, value }: { label: string; value?: React.ReactNode }) {
  return (
    <View style={styles.kv}>
      <ThemedText type="muted">{label}</ThemedText>
      <ThemedText type="small">{value ?? '—'}</ThemedText>
    </View>
  );
}

export interface SelectOption {
  value: string;
  label: string;
}

export interface FieldProps {
  label: string;
  error?: string | null;
  hint?: string;
}

export function TextField({
  label,
  error,
  hint,
  value,
  onChangeText,
  multiline,
  keyboardType,
  autoCapitalize,
  secureTextEntry,
}: FieldProps & {
  value: string;
  onChangeText: (text: string) => void;
  multiline?: boolean;
  keyboardType?: 'default' | 'numeric' | 'email-address' | 'phone-pad';
  secureTextEntry?: boolean;
  autoCapitalize?: 'none' | 'sentences' | 'words' | 'characters';
}) {
  return (
    <View style={styles.field}>
      <ThemedText type="muted" style={styles.fieldLabel}>{label}</ThemedText>
      <TextInput
        value={value}
        onChangeText={onChangeText}
        multiline={multiline}
        numberOfLines={multiline ? 3 : 1}
        keyboardType={keyboardType}
        secureTextEntry={secureTextEntry}
        autoCapitalize={autoCapitalize}
        style={[styles.input, multiline ? styles.inputMultiline : null, error ? styles.inputError : null]}
        placeholderTextColor={Palette.textSecondary}
      />
      {hint ? <ThemedText type="muted" style={styles.hint}>{hint}</ThemedText> : null}
      {error ? <ThemedText style={styles.error}>{error}</ThemedText> : null}
    </View>
  );
}

export function SelectField({
  label,
  error,
  options,
  value,
  onChange,
  allowClear = true,
}: FieldProps & {
  options: SelectOption[];
  value: string;
  onChange: (value: string) => void;
  allowClear?: boolean;
}) {
  const [open, setOpen] = useState(false);
  const selected = useMemo(
    () => options.find((option) => option.value === value)?.label ?? 'Select…',
    [options, value],
  );
  return (
    <View style={styles.field}>
      <ThemedText type="muted" style={styles.fieldLabel}>{label}</ThemedText>
      <Pressable style={[styles.input, styles.select]} onPress={() => setOpen(true)}>
        <ThemedText type="small">{selected}</ThemedText>
      </Pressable>
      {error ? <ThemedText style={styles.error}>{error}</ThemedText> : null}
      <Modal visible={open} transparent animationType="fade" onRequestClose={() => setOpen(false)}>
        <Pressable style={styles.modalBackdrop} onPress={() => setOpen(false)}>
          <ThemedView surface="card" style={styles.modalCard}>
            <ThemedText type="section">{label}</ThemedText>
            <FlatList
              data={allowClear ? [{ value: '', label: '(none)' }, ...options] : options}
              keyExtractor={(item) => item.value || 'none'}
              renderItem={({ item }) => (
                <Pressable
                  style={styles.optionRow}
                  onPress={() => {
                    onChange(item.value);
                    setOpen(false);
                  }}
                >
                  <ThemedText>{item.label}</ThemedText>
                </Pressable>
              )}
            />
          </ThemedView>
        </Pressable>
      </Modal>
    </View>
  );
}

export function Chip({
  label,
  active,
  onPress,
}: {
  label: string;
  active?: boolean;
  onPress: () => void;
}) {
  return (
    <Pressable
      onPress={onPress}
      style={[styles.chip, active ? styles.chipActive : null]}
      accessibilityRole="button"
    >
      <ThemedText type="chip" style={active ? styles.chipTextActive : styles.chipText}>
        {label}
      </ThemedText>
    </Pressable>
  );
}

export function ChipRow({ children }: { children: React.ReactNode }) {
  return (
    <ScrollView horizontal contentContainerStyle={styles.chipRow} showsHorizontalScrollIndicator={false}>
      {children}
    </ScrollView>
  );
}

export function Badge({ label, tone = 'neutral' }: { label: string; tone?: 'neutral' | 'success' | 'danger' | 'gold' | 'navy' }) {
  const toneStyle = {
    neutral: styles.badgeNeutral,
    success: styles.badgeSuccess,
    danger: styles.badgeDanger,
    gold: styles.badgeGold,
    navy: styles.badgeNavy,
  }[tone];
  return <ThemedText type="chip" style={[styles.badge, toneStyle]}>{label}</ThemedText>;
}

export function LoadingView({ label = 'Loading…' }: { label?: string }) {
  return (
    <ThemedView style={styles.center}>
      <ThemedText type="muted">{label}</ThemedText>
    </ThemedView>
  );
}

export function EmptyView({ message }: { message: string }) {
  return (
    <ThemedView style={styles.center}>
      <ThemedText type="muted">{message}</ThemedText>
    </ThemedView>
  );
}

export function ErrorView({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <ThemedView style={styles.center}>
      <ThemedText style={styles.error}>{message}</ThemedText>
      {onRetry ? <ThemedButton title="Retry" variant="secondary" small onPress={onRetry} /> : null}
    </ThemedView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1 },
  content: { padding: Spacing.l, gap: Spacing.l, paddingBottom: Spacing.xl * 2 },
  sectionTitle: { marginTop: Spacing.s },
  card: { gap: Spacing.s },
  kv: { gap: 2 },
  field: { gap: Spacing.xs },
  fieldLabel: { textTransform: 'uppercase', letterSpacing: 0.4 },
  input: {
    borderWidth: 1,
    borderColor: Palette.border,
    borderRadius: Radius.s,
    paddingHorizontal: Spacing.m,
    paddingVertical: Spacing.s + 2,
    fontSize: 16,
    color: Palette.text,
    backgroundColor: Palette.background,
  },
  inputMultiline: { minHeight: 84, textAlignVertical: 'top' },
  inputError: { borderColor: Palette.danger },
  hint: { fontSize: 12 },
  error: { color: Palette.danger, fontSize: 13, lineHeight: 18 },
  select: { justifyContent: 'center' },
  modalBackdrop: { flex: 1, backgroundColor: 'rgba(15,42,92,0.35)', padding: Spacing.xl, justifyContent: 'center' },
  modalCard: { maxHeight: 420, gap: Spacing.m },
  optionRow: { paddingVertical: Spacing.m },
  chipRow: { gap: Spacing.s, paddingBottom: Spacing.xs },
  chip: {
    paddingHorizontal: Spacing.l,
    paddingVertical: Spacing.s,
    borderRadius: 999,
    backgroundColor: Palette.surface,
    borderWidth: 1,
    borderColor: Palette.border,
  },
  chipActive: { backgroundColor: Palette.navy, borderColor: Palette.navy },
  chipText: { color: Palette.navy },
  chipTextActive: { color: '#ffffff' },
  badge: {
    alignSelf: 'flex-start',
    paddingHorizontal: Spacing.s + 2,
    paddingVertical: 2,
    borderRadius: 999,
    overflow: 'hidden',
  },
  badgeNeutral: { backgroundColor: Palette.surface, color: Palette.textSecondary },
  badgeSuccess: { backgroundColor: Palette.successFaint, color: Palette.success },
  badgeDanger: { backgroundColor: Palette.dangerFaint, color: Palette.danger },
  badgeGold: { backgroundColor: Palette.goldFaint, color: '#8a6d12' },
  badgeNavy: { backgroundColor: Palette.navyFaint, color: Palette.navy },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: Spacing.xl, gap: Spacing.m },
});
