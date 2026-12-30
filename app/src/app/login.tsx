import { useState } from 'react';
import { Pressable, StyleSheet, TextInput, View } from 'react-native';
import { router } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';

import { AuthShell } from '@/components/auth-shell';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { TextField } from '@/components/ui';
import { Fonts, Radius, Spacing, Tokens } from '@/constants/theme';
import { ApiError, errorMessage } from '@/lib/api';
import { useSession } from '@/lib/session';

export default function LoginScreen() {
  const login = useSession((state) => state.login);
  const sessionNotice = useSession((state) => state.sessionNotice);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [officeId, setOfficeId] = useState('');
  const [needsOfficeId, setNeedsOfficeId] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const submit = async () => {
    if (!email.trim() || !password) {
      setError('Enter your email address and password.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const res = await login(email.trim(), password, officeId.trim() || undefined);
      if (res.officeSelectionRequired) {
        router.replace('/select-office');
        return;
      }
      router.replace('/(tabs)');
    } catch (err) {
      if (err instanceof ApiError && err.code === 'ambiguous_account') {
        setNeedsOfficeId(true);
        setError('Multiple legacy offices share this email. Enter your Office ID to sign in.');
      } else {
        setError(errorMessage(err));
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      eyebrow="Sign in"
      title="Open your workspace"
      subtitle="Enter your VakeelDesk credentials to access your office cases, diary, and documents."
      footer={
        <View style={styles.footerRow}>
          <Pressable accessibilityRole="button" onPress={() => router.push('/register')}>
            <ThemedText type="small" tone="noir" style={styles.link}>Register an office</ThemedText>
          </Pressable>
          <ThemedText type="muted" tone="noir">·</ThemedText>
          <Pressable accessibilityRole="button" onPress={() => router.push('/accept-invite')}>
            <ThemedText type="small" tone="noir" style={styles.link}>Accept invitation</ThemedText>
          </Pressable>
        </View>
      }
    >
      <TextField
        label="Email"
        tone="noir"
        value={email}
        onChangeText={(v) => {
          setEmail(v);
          setError('');
        }}
        keyboardType="email-address"
        autoCapitalize="none"
        placeholder="advocate@chambers.in"
      />

      <View style={styles.passwordGroup}>
        <View style={styles.passwordLabelRow}>
          <ThemedText style={styles.fieldLabel}>Password</ThemedText>
          <Pressable accessibilityRole="button" onPress={() => router.push('/forgot-password')}>
            <ThemedText style={styles.forgotLink}>Forgot password?</ThemedText>
          </Pressable>
        </View>
        <View style={styles.passwordWrap}>
          <TextInput
            value={password}
            onChangeText={(v) => {
              setPassword(v);
              setError('');
            }}
            secureTextEntry={!showPassword}
            autoCapitalize="none"
            placeholder="Enter password"
            placeholderTextColor={Tokens.stone}
            style={styles.passwordInput}
            onSubmitEditing={() => void submit()}
          />
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={showPassword ? 'Hide password' : 'Show password'}
            onPress={() => setShowPassword((prev) => !prev)}
            style={styles.eyeBtn}
          >
            <Ionicons
              name={showPassword ? 'eye-off-outline' : 'eye-outline'}
              size={18}
              color={Tokens.stone}
            />
          </Pressable>
        </View>
      </View>

      {needsOfficeId ? (
        <TextField
          label="Office ID"
          tone="noir"
          value={officeId}
          onChangeText={(v) => {
            setOfficeId(v);
            setError('');
          }}
          autoCapitalize="none"
          placeholder="UUID from your administrator"
          hint="Required when two legacy offices share the same email address."
        />
      ) : null}

      {error || sessionNotice ? (
        <View style={styles.errorBox}>
          <ThemedText style={styles.errorText}>{error || sessionNotice}</ThemedText>
        </View>
      ) : null}

      <ThemedButton
        title={busy ? 'Signing in…' : 'Sign in'}
        variant="noirGold"
        onPress={() => void submit()}
        disabled={busy}
      />
    </AuthShell>
  );
}

const styles = StyleSheet.create({
  passwordGroup: { gap: 6 },
  passwordLabelRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  fieldLabel: {
    fontSize: 11,
    fontFamily: Fonts.mono,
    textTransform: 'uppercase',
    letterSpacing: 1.0,
    color: Tokens.stone,
  },
  forgotLink: {
    fontSize: 12,
    color: Tokens.champagne,
  },
  passwordWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderColor: Tokens.outlineStrong,
    borderRadius: Radius.sharp,
    backgroundColor: Tokens.obsidianDeep,
  },
  passwordInput: {
    flex: 1,
    paddingHorizontal: 14,
    paddingVertical: 11,
    fontSize: 14,
    fontFamily: Fonts.body,
    color: Tokens.parchment,
  },
  eyeBtn: {
    paddingHorizontal: 12,
    paddingVertical: 10,
  },
  errorBox: {
    backgroundColor: Tokens.dangerFaint,
    borderWidth: 1,
    borderColor: Tokens.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: {
    color: Tokens.danger,
    fontSize: 13,
    lineHeight: 18,
  },
  footerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    flexWrap: 'wrap',
  },
  link: {
    color: Tokens.champagneLight,
  },
});
