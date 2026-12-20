import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { TextField } from '@/components/ui';
import { Palette, Spacing } from '@/constants/theme';
import { errorMessage } from '@/lib/api';
import { useSession } from '@/lib/session';

export default function LoginScreen() {
  const login = useSession((state) => state.login);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const submit = async () => {
    if (!email.trim() || !password) {
      setError('Enter both email and password.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      await login(email.trim(), password);
      router.replace('/(tabs)');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={styles.container}>
      <View style={styles.logoArea}>
        <ThemedText type="title">Advocate Office</ThemedText>
        <ThemedText type="muted">Case diary, hearings and court work in one place.</ThemedText>
      </View>
      <View style={styles.form}>
        <TextField
          label="Email"
          value={email}
          onChangeText={(v) => { setEmail(v); setError(''); }}
          keyboardType="email-address"
          autoCapitalize="none"
        />
        <TextField
          label="Password"
          secureTextEntry
          value={password}
          onChangeText={(v) => { setPassword(v); setError(''); }}
        />
        {error ? <ThemedText style={styles.error}>{error}</ThemedText> : null}
        <ThemedButton
          title={busy ? 'Signing in…' : 'Sign in'}
          onPress={() => void submit()}
          disabled={busy}
        />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: Palette.background,
    padding: Spacing.xl,
    gap: Spacing.xl,
    justifyContent: 'center',
    maxWidth: 560,
    width: '100%',
    alignSelf: 'center',
  },
  logoArea: { gap: Spacing.s },
  form: { gap: Spacing.l },
  error: { color: '#b42318', fontSize: 14 },
});
