import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { AuthShell } from '@/components/auth-shell';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { TextField } from '@/components/ui';
import { Radius, Spacing, Tokens } from '@/constants/theme';
import { api, errorMessage } from '@/lib/api';

type Step = 'request' | 'confirm' | 'done';

export default function ForgotPasswordScreen() {
  const [step, setStep] = useState<Step>('request');
  const [email, setEmail] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const requestReset = async () => {
    if (!email.trim()) {
      setError('Enter your registered email address.');
      return;
    }
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const res = await api.post<{ status: string; message: string; devToken?: string | null }>(
        '/auth/password-reset/request',
        { email: email.trim() },
      );
      setMessage(
        res.devToken
          ? `${res.message} Dev token: ${res.devToken}`
          : res.message,
      );
      if (res.devToken) {
        setToken(res.devToken);
      }
      setStep('confirm');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const confirmReset = async () => {
    if (!token.trim() || newPassword.length < 8) {
      setError('Enter the reset token and a new password of at least 8 characters.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      await api.post('/auth/password-reset/confirm', {
        token: token.trim(),
        newPassword,
      });
      setStep('done');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      eyebrow="Password recovery"
      title={step === 'done' ? 'Password updated' : 'Reset password'}
      subtitle={
        step === 'request'
          ? 'Enter your email address to receive a single-use reset token.'
          : step === 'confirm'
            ? 'Enter the reset token and choose a new password. Existing sessions will be signed out.'
            : 'Your password has been updated and previous sessions have been revoked.'
      }
      footer={
        <ThemedButton
          title="Back to sign in"
          variant="noirGhost"
          small
          onPress={() => router.replace('/login')}
        />
      }
    >
      {step === 'request' ? (
        <>
          <TextField
            tone="noir"
            label="Email"
            value={email}
            onChangeText={(v) => {
              setEmail(v);
              setError('');
            }}
            keyboardType="email-address"
            autoCapitalize="none"
            placeholder="advocate@chambers.in"
          />
          {error ? <View style={styles.errorBox}><ThemedText style={styles.errorText}>{error}</ThemedText></View> : null}
          <ThemedButton
            title={busy ? 'Sending request…' : 'Send reset instructions'}
            variant="noirGold"
            disabled={busy}
            onPress={() => void requestReset()}
          />
        </>
      ) : null}

      {step === 'confirm' ? (
        <>
          {message ? (
            <View style={styles.infoBox}>
              <ThemedText type="small" tone="noir" style={styles.infoText}>{message}</ThemedText>
            </View>
          ) : null}
          <TextField
            tone="noir"
            label="Reset token"
            value={token}
            onChangeText={(v) => {
              setToken(v);
              setError('');
            }}
            autoCapitalize="none"
          />
          <TextField
            tone="noir"
            label="New password"
            value={newPassword}
            onChangeText={(v) => {
              setNewPassword(v);
              setError('');
            }}
            secureTextEntry
            autoCapitalize="none"
            hint="Minimum 8 characters."
          />
          {error ? <View style={styles.errorBox}><ThemedText style={styles.errorText}>{error}</ThemedText></View> : null}
          <ThemedButton
            title={busy ? 'Updating password…' : 'Update password'}
            variant="noirGold"
            disabled={busy}
            onPress={() => void confirmReset()}
          />
        </>
      ) : null}

      {step === 'done' ? (
        <ThemedButton title="Sign in with new password" variant="noirGold" onPress={() => router.replace('/login')} />
      ) : null}
    </AuthShell>
  );
}

const styles = StyleSheet.create({
  infoBox: {
    backgroundColor: Tokens.forestTint,
    borderWidth: 1,
    borderColor: Tokens.champagneMuted,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  infoText: { color: Tokens.parchmentMuted },
  errorBox: {
    backgroundColor: Tokens.dangerFaint,
    borderWidth: 1,
    borderColor: Tokens.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Tokens.danger, fontSize: 13 },
});
