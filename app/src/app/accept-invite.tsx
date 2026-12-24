import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { AuthShell } from '@/components/auth-shell';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { Badge, TextField } from '@/components/ui';
import { Radius, Spacing, Tokens } from '@/constants/theme';
import { api, errorMessage } from '@/lib/api';

export default function AcceptInviteScreen() {
  const [token, setToken] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [accepted, setAccepted] = useState<{ email: string; role: string; existingIdentityLinked: boolean } | null>(null);

  const submit = async () => {
    if (!token.trim() || password.length < 8) {
      setError('Enter the invitation token and a password of at least 8 characters.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const res = await api.post<{ email: string; role: string; existingIdentityLinked: boolean }>(
        '/public/invitations/accept',
        { token: token.trim(), password },
      );
      setAccepted(res);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      eyebrow="Invitation"
      title={accepted ? 'Membership active' : 'Accept invitation'}
      subtitle={
        accepted
          ? 'Your office membership has been activated.'
          : 'Enter your single-use invitation token. If you already use VakeelDesk, enter your existing password to link the new office.'
      }
      footer={
        <ThemedButton title="Back to sign in" variant="noirGhost" small onPress={() => router.replace('/login')} />
      }
    >
      {accepted ? (
        <View style={styles.confirmBlock}>
          <Badge label={accepted.role} tone="noirGold" />
          <ThemedText type="small" tone="noir">
            {accepted.email}
            {accepted.existingIdentityLinked ? ' linked to your existing VakeelDesk identity.' : ' is ready to sign in.'}
          </ThemedText>
          <ThemedButton title="Sign in" variant="noirGold" onPress={() => router.replace('/login')} />
        </View>
      ) : (
        <>
          <TextField tone="noir" label="Invitation token *" value={token} onChangeText={setToken} autoCapitalize="none" />
          <TextField
            tone="noir"
            label="Password *"
            value={password}
            onChangeText={setPassword}
            secureTextEntry
            autoCapitalize="none"
            hint="Minimum 8 characters, or your existing password when linking another office."
          />
          {error ? <View style={styles.errorBox}><ThemedText style={styles.errorText}>{error}</ThemedText></View> : null}
          <ThemedButton
            title={busy ? 'Activating…' : 'Activate membership'}
            variant="noirGold"
            disabled={busy}
            onPress={() => void submit()}
          />
        </>
      )}
    </AuthShell>
  );
}

const styles = StyleSheet.create({
  confirmBlock: { gap: Spacing.m },
  errorBox: {
    backgroundColor: Tokens.dangerFaint,
    borderWidth: 1,
    borderColor: Tokens.dangerBorder,
    borderRadius: Radius.sharp,
    padding: Spacing.m,
  },
  errorText: { color: Tokens.danger, fontSize: 13 },
});
