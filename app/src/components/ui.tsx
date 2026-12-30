import { useState } from 'react';
import {
  Platform,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  TextInput,
  View,
  useWindowDimensions,
} from 'react-native';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { ThemedView } from '@/components/themed-view';
import { Fonts, Noir, Radius, Spacing, Workspace } from '@/constants/theme';

export function Screen({
  children,
  refresh,
  wide = false,
  full = false,
}: {
  children: React.ReactNode;
  refresh?: () => void;
  wide?: boolean;
  full?: boolean;
}) {
  const { width } = useWindowDimensions();
  const isDesktop = width >= 1024;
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
        contentContainerStyle={[
          styles.content,
          isDesktop ? styles.contentDesktop : null,
          wide && isDesktop ? styles.contentWide : null,
          full && isDesktop ? styles.contentFull : null,
        ]}
        refreshControl={
          onRefresh ? (
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => void onRefresh()}
              tintColor={Workspace.brass}
            />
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
      <ThemedText style={styles.kvLabel}>{label}</ThemedText>
      <ThemedText type="small" style={styles.kvValue}>{value ?? '—'}</ThemedText>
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
  tone?: 'workspace' | 'noir';
}

export function TextField({
  label,
  error,
  hint,
  tone = 'workspace',
  value,
  onChangeText,
  multiline,
  keyboardType,
  autoCapitalize,
  secureTextEntry,
  placeholder,
}: FieldProps & {
  value: string;
  onChangeText: (text: string) => void;
  multiline?: boolean;
  keyboardType?: 'default' | 'numeric' | 'email-address' | 'phone-pad';
  secureTextEntry?: boolean;
  autoCapitalize?: 'none' | 'sentences' | 'words' | 'characters';
  placeholder?: string;
}) {
  const isNoir = tone === 'noir';
  return (
    <View style={styles.field}>
      <ThemedText style={[styles.fieldLabel, isNoir ? styles.fieldLabelNoir : null]}>
        {label}
      </ThemedText>
      <TextInput
        accessibilityLabel={label}
        value={value}
        onChangeText={onChangeText}
        multiline={multiline}
        numberOfLines={multiline ? 3 : 1}
        keyboardType={keyboardType}
        secureTextEntry={secureTextEntry}
        autoCapitalize={autoCapitalize}
        placeholder={placeholder}
        style={[
          styles.input,
          isNoir ? styles.inputNoir : null,
          multiline ? styles.inputMultiline : null,
          error ? styles.inputError : null,
        ]}
        placeholderTextColor={isNoir ? Noir.stone : Workspace.inkLight}
      />
      {hint ? (
        <ThemedText style={[styles.hint, isNoir ? styles.hintNoir : null]}>{hint}</ThemedText>
      ) : null}
      {error ? (
        <ThemedText style={[styles.error, isNoir ? styles.errorNoir : null]}>{error}</ThemedText>
      ) : null}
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
  placeholder = 'Select…',
}: FieldProps & {
  options: SelectOption[];
  value: string;
  onChange: (value: string) => void;
  allowClear?: boolean;
  placeholder?: string;
}) {
  const [open, setOpen] = useState(false);
  const selected = options.find((option) => option.value === value)?.label ?? placeholder;
  const choices = allowClear ? [{ value: '', label: 'None' }, ...options] : options;

  if (Platform.OS === 'web') {
    return (
      <View style={styles.field}>
        <ThemedText style={styles.fieldLabel}>{label}</ThemedText>
        <select
          aria-label={label}
          aria-invalid={Boolean(error)}
          value={value}
          onChange={(event) => onChange(event.currentTarget.value)}
          style={{
            width: '100%', minHeight: 42, boxSizing: 'border-box', padding: '10px 14px',
            fontFamily: 'inherit', fontSize: 14, color: value ? Workspace.ink : Workspace.inkLight,
            backgroundColor: Workspace.surface, border: `1px solid ${error ? Workspace.danger : Workspace.borderStrong}`,
            borderRadius: Radius.sharp,
          }}
        >
          <option value="" disabled={!allowClear}>{placeholder}</option>
          {value && !options.some((option) => option.value === value) ? (
            <option value={value} disabled>Selected value unavailable</option>
          ) : null}
          {options.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
        </select>
        {error ? <ThemedText style={styles.error}>{error}</ThemedText> : null}
      </View>
    );
  }
  return (
    <View style={styles.field}>
      <ThemedText style={styles.fieldLabel}>{label}</ThemedText>
      <Pressable
        style={[styles.input, styles.select, error ? styles.inputError : null]}
        onPress={() => setOpen((previous) => !previous)}
        accessibilityRole="button"
        accessibilityLabel={label}
        accessibilityState={{ expanded: open }}
      >
        <ThemedText type="small" style={value ? styles.selectValue : styles.selectPlaceholder}>
          {selected}
        </ThemedText>
        <ThemedText style={styles.selectCaret}>▾</ThemedText>
      </Pressable>
      {error ? <ThemedText style={styles.error}>{error}</ThemedText> : null}
      {open ? (
        <ScrollView style={styles.selectOptions} nestedScrollEnabled keyboardShouldPersistTaps="handled">
          {choices.length === 0 ? <ThemedText style={styles.optionRow}>No options available.</ThemedText> : null}
          {choices.map((item) => (
            <Pressable
              key={item.value || 'none'}
              accessibilityRole="button"
              accessibilityState={{ selected: item.value === value }}
              style={[styles.optionRow, item.value === value ? styles.optionRowActive : null]}
              onPress={() => { onChange(item.value); setOpen(false); }}
            >
              <ThemedText style={item.value === value ? styles.optionTextActive : styles.optionText}>{item.label}</ThemedText>
            </Pressable>
          ))}
        </ScrollView>
      ) : null}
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

export function Badge({
  label,
  tone = 'neutral',
}: {
  label: string;
  tone?: 'neutral' | 'success' | 'danger' | 'gold' | 'navy' | 'noirGold';
}) {
  const toneStyle = {
    neutral: styles.badgeNeutral,
    success: styles.badgeSuccess,
    danger: styles.badgeDanger,
    gold: styles.badgeGold,
    navy: styles.badgeNavy,
    noirGold: styles.badgeNoirGold,
  }[tone];
  return <ThemedText style={[styles.badge, toneStyle]}>{label}</ThemedText>;
}

export function LoadingView({ label = 'Loading…' }: { label?: string }) {
  return (
    <ThemedView style={styles.center}>
      <ThemedText type="mono" style={styles.loadingText}>{label}</ThemedText>
    </ThemedView>
  );
}

export function EmptyView({ message }: { message: string }) {
  return (
    <View style={styles.emptyBox}>
      <ThemedText type="muted">{message}</ThemedText>
    </View>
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
  screen: { flex: 1, backgroundColor: Workspace.canvas },
  content: {
    padding: Spacing.l,
    gap: Spacing.l,
    paddingBottom: 92,
    width: '100%',
    maxWidth: 1100,
    alignSelf: 'center',
  },
  contentDesktop: {
    paddingHorizontal: Spacing.xxl,
    paddingTop: Spacing.xl,
    paddingBottom: 56,
  },
  contentWide: {
    maxWidth: 1360,
  },
  contentFull: {
    maxWidth: '100%',
  },
  sectionTitle: { marginTop: Spacing.xs },
  card: { gap: Spacing.m },
  kv: { gap: 2 },
  kvLabel: {
    fontSize: 10.5,
    textTransform: 'uppercase',
    letterSpacing: 0.9,
    fontFamily: Fonts.mono,
    color: Workspace.inkMuted,
  },
  kvValue: { color: Workspace.ink, fontSize: 14, lineHeight: 20 },
  field: { gap: 5 },
  fieldLabel: {
    fontSize: 10.5,
    fontFamily: Fonts.mono,
    textTransform: 'uppercase',
    letterSpacing: 0.9,
    color: Workspace.inkMuted,
  },
  fieldLabelNoir: {
    color: Noir.stone,
  },
  input: {
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    paddingHorizontal: 13,
    paddingVertical: 10,
    fontSize: 14,
    fontFamily: Fonts.body,
    color: Workspace.ink,
    backgroundColor: Workspace.surface,
  },
  inputNoir: {
    borderColor: Noir.outlineStrong,
    color: Noir.parchment,
    backgroundColor: Noir.obsidianDeep,
  },
  inputMultiline: { minHeight: 84, textAlignVertical: 'top' },
  inputError: { borderColor: Workspace.danger },
  hint: { fontSize: 12, color: Workspace.inkMuted },
  hintNoir: { color: Noir.stone },
  error: { color: Workspace.danger, fontSize: 13, lineHeight: 18 },
  errorNoir: { color: Noir.danger },
  select: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    minHeight: 42,
  },
  selectValue: { color: Workspace.ink, fontSize: 14, flex: 1 },
  selectPlaceholder: { color: Workspace.inkLight, fontSize: 14, flex: 1 },
  selectCaret: { color: Workspace.inkMuted, fontSize: 12, marginLeft: 8 },
  selectOptions: {
    maxHeight: 240,
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
  },
  optionRow: {
    paddingVertical: 11,
    paddingHorizontal: 10,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.borderSubtle,
  },
  optionRowActive: { backgroundColor: Workspace.brassSoft },
  optionText: { color: Workspace.ink, fontSize: 14 },
  optionTextActive: { color: Workspace.brassHover, fontWeight: '600', fontSize: 14 },
  chipRow: { gap: Spacing.s, paddingBottom: 2 },
  chip: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: Radius.sharp,
    backgroundColor: Workspace.surface,
    borderWidth: 1,
    borderColor: Workspace.border,
  },
  chipActive: { backgroundColor: Workspace.brassSoft, borderColor: Workspace.brass },
  chipText: { color: Workspace.inkBody },
  chipTextActive: { color: Workspace.brassHover, fontWeight: '600' },
  badge: {
    alignSelf: 'flex-start',
    paddingHorizontal: 8,
    paddingVertical: 2.5,
    borderRadius: Radius.sharp,
    borderWidth: 1,
    fontFamily: Fonts.mono,
    fontSize: 10,
    lineHeight: 13,
    fontWeight: '600',
    letterSpacing: 0.5,
    textTransform: 'uppercase',
    overflow: 'hidden',
  },
  badgeNeutral: {
    backgroundColor: Workspace.neutralBg,
    borderColor: Workspace.neutralBorder,
    color: Workspace.inkBody,
  },
  badgeSuccess: {
    backgroundColor: Workspace.successBg,
    borderColor: Workspace.successBorder,
    color: Workspace.success,
  },
  badgeDanger: {
    backgroundColor: Workspace.dangerBg,
    borderColor: Workspace.dangerBorder,
    color: Workspace.danger,
  },
  badgeGold: {
    backgroundColor: Workspace.warningBg,
    borderColor: Workspace.warningBorder,
    color: Workspace.warning,
  },
  badgeNavy: {
    backgroundColor: Workspace.infoBg,
    borderColor: Workspace.infoBorder,
    color: Workspace.info,
  },
  badgeNoirGold: {
    backgroundColor: '#2B2311',
    borderColor: '#5C4A22',
    color: Noir.champagneLight,
  },
  center: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: Spacing.xl,
    gap: Spacing.m,
    backgroundColor: Workspace.canvas,
  },
  emptyBox: {
    paddingVertical: Spacing.xl,
    paddingHorizontal: Spacing.l,
    borderWidth: 1,
    borderStyle: 'dashed',
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    alignItems: 'center',
    backgroundColor: Workspace.surfaceSubtle,
  },
  loadingText: { color: Workspace.inkMuted },
});
