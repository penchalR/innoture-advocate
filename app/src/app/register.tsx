import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { router } from 'expo-router';

import { AuthShell } from '@/components/auth-shell';
import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import { Badge, TextField } from '@/components/ui';
import { Radius, Spacing, Tokens } from '@/constants/theme';
import { api, errorMessage } from '@/lib/api';

export default function RegisterOfficeScreen() {
  const [officeName, setOfficeName] = useState('');
  const [contactName, setContactName] = useState('');
  const [contactEmail, setContactEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [stateName, setStateName] = useState('Andhra Pradesh');
  const [notes, setNotes] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [submittedId, setSubmittedId] = useState<string | null>(null);

  const submit = async () => {
    if (!officeName.trim() || !contactName.trim() || !contactEmail.trim()) {
      setError('Office name, contact name, and email are required.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const res = await api.post<{ id: string; status: string }>('/public/signup-requests', {
        officeName: officeName.trim(),
        contactName: contactName.trim(),
        contactEmail: contactEmail.trim(),
        phone: phone.trim() || undefined,
        state: stateName.trim() || undefined,
        notes: notes.trim() || undefined,
      });
      setSubmittedId(res.id);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell
      eyebrow="Office onboarding"
      title={submittedId ? 'Request received' : 'Register an office'}
      subtitle={
        submittedId
          ? 'Your request is queued for administrator review. Once approved, a single-use invitation is issued to activate your account.'
          : 'Submit your chambers details for review. No office is provisioned until approved.'
      }
      footer={
        <ThemedButton title="Back to sign in" variant="noirGhost" small onPress={() => router.replace('/login')} />
      }
    >
      {submittedId ? (
        <View style={styles.confirmBlock}>
          <Badge label="PENDING" tone="noirGold" />
          <ThemedText type="mono" tone="noir">Reference ID: {submittedId}</ThemedText>
          <ThemedButton title="Return to sign in" variant="noirGold" onPress={() => router.replace('/login')} />
        </View>
      ) : (
        <>
          <TextField tone="noir" label="Office / Chambers name *" value={officeName} onChangeText={setOfficeName} />
          <TextField tone="noir" label="Primary advocate name *" value={contactName} onChangeText={setContactName} />
          <TextField
            tone="noir"
            label="Email *"
            value={contactEmail}
            onChangeText={setContactEmail}
            keyboardType="email-address"
            autoCapitalize="none"
          />
          <TextField tone="noir" label="Phone" value={phone} onChangeText={setPhone} keyboardType="phone-pad" />
          <TextField tone="noir" label="State" value={stateName} onChangeText={setStateName} />
          <TextField tone="noir" label="Notes" value={notes} onChangeText={setNotes} multiline placeholder="Practice focus or court jurisdiction" />
          {error ? <View style={styles.errorBox}><ThemedText style={styles.errorText}>{error}</ThemedText></View> : null}
          <ThemedButton
            title={busy ? 'Submitting…' : 'Submit request'}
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
