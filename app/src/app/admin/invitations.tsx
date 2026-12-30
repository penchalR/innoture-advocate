import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { useQuery, useQueryClient } from '@tanstack/react-query';

import { ThemedButton } from '@/components/themed-touchable';
import { ThemedText } from '@/components/themed-text';
import {
  Badge,
  EmptyView,
  ErrorView,
  LoadingView,
  Screen,
  SelectField,
  TextField,
} from '@/components/ui';
import { Radius, Spacing, Workspace } from '@/constants/theme';
import { api, ApiError, errorMessage } from '@/lib/api';
import { formatFriendly } from '@/lib/date';
import { isAdmin, useSession } from '@/lib/session';
import type { InvitationView, Role, SignupRequestView } from '@/lib/types';

const ROLE_OPTIONS: { value: Role; label: string }[] = [
  { value: 'ADMIN', label: 'Admin' },
  { value: 'ADVOCATE', label: 'Advocate' },
  { value: 'ASSISTANT', label: 'Assistant' },
];

function deliveryMessage(invitation: InvitationView): string {
  if (invitation.deliveryStatus === 'SENT') return 'Email accepted by the mail server.';
  if (invitation.deliveryStatus === 'DEV_ONLY') {
    return invitation.devToken
      ? `Development mode: email was not sent. Copy this invitation token: ${invitation.devToken}`
      : 'Development mode: email was not sent.';
  }
  if (invitation.deliveryStatus === 'NOT_CONFIGURED' || invitation.deliveryStatus === 'FAILED')
    return `Email was not sent. ${invitation.deliveryError ?? 'Check mail configuration and resend.'}`;
  return 'Email delivery is pending.';
}

export default function InvitationsScreen() {
  const user = useSession((state) => state.user);
  const queryClient = useQueryClient();
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [role, setRole] = useState<string>('ADVOCATE');
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const invQuery = useQuery({
    queryKey: ['admin-invitations', user?.id, user?.officeId],
    queryFn: () => api.get<InvitationView[]>('/admin/invitations'),
    enabled: isAdmin(user),
  });

  const signupQuery = useQuery({
    queryKey: ['admin-signup-requests', user?.id, user?.officeId],
    queryFn: () => api.get<SignupRequestView[]>('/admin/signup-requests'),
    enabled: isAdmin(user),
    retry: false,
  });

  if (!isAdmin(user)) {
    return (
      <Screen>
        <EmptyView message="Only office administrators can manage invitations." />
      </Screen>
    );
  }

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ['admin-invitations'] });
    void queryClient.invalidateQueries({ queryKey: ['admin-signup-requests'] });
  };

  const createInvite = async () => {
    if (!fullName.trim() || !email.trim()) {
      setError('Full name and email are required.');
      return;
    }
    setBusy(true);
    setError('');
    setMessage('');
    try {
      const created = await api.post<InvitationView>('/admin/invitations', {
        fullName: fullName.trim(),
        email: email.trim(),
        role,
      });
      setMessage(`Invitation created. ${deliveryMessage(created)}`);
      setFullName('');
      setEmail('');
      refresh();
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleAction = async (path: string, successLabel: string) => {
    setError('');
    setMessage('');
    try {
      const res = await api.post<InvitationView>(path);
      setMessage(res.status === 'REVOKED' ? successLabel : deliveryMessage(res));
      refresh();
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  const reviewSignup = async (id: string, decision: 'APPROVE' | 'REJECT') => {
    setError('');
    setMessage('');
    try {
      const res = await api.post<SignupRequestView>(`/admin/signup-requests/${id}/review`, { decision });
      if (decision === 'APPROVE') {
        setMessage(`Office approved and provisioned. ${res.initialInvitation ? deliveryMessage(res.initialInvitation) : 'Initial invitation unavailable.'}`);
      } else {
        setMessage('Signup request rejected.');
      }
      refresh();
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  return (
    <Screen wide refresh={refresh}>
      <View style={styles.header}>
        <ThemedText type="title">Invitations & Onboarding</ThemedText>
        <ThemedText type="muted">Invite staff with single-use hashed tokens and review office registration requests.</ThemedText>
      </View>

      <View style={styles.formSheet}>
        <ThemedText type="section">Invite member</ThemedText>
        <View style={styles.formGrid}>
          <View style={styles.flexOne}><TextField label="Full name *" value={fullName} onChangeText={setFullName} /></View>
          <View style={styles.flexOne}><TextField label="Email *" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" /></View>
          <View style={styles.flexSmall}><SelectField label="Role" options={ROLE_OPTIONS} value={role} onChange={setRole} allowClear={false} /></View>
        </View>
        {error ? <View style={styles.errBox}><ThemedText style={styles.errText}>{error}</ThemedText></View> : null}
        {message ? <View style={styles.okBox}><ThemedText style={styles.okText}>{message}</ThemedText></View> : null}
        <View style={styles.endRow}>
          <ThemedButton title={busy ? 'Creating…' : 'Create invitation'} variant="primary" small disabled={busy} onPress={() => void createInvite()} />
        </View>
      </View>

      <View style={styles.ledger}>
        <View style={styles.sheetHead}>
          <ThemedText type="section">Office invitations ({invQuery.data?.length ?? 0})</ThemedText>
        </View>
        {invQuery.isLoading ? <LoadingView label="Loading invitations…" /> : null}
        {invQuery.isError ? <ErrorView message={errorMessage(invQuery.error)} onRetry={() => void invQuery.refetch()} /> : null}
        {(invQuery.data ?? []).length === 0 && !invQuery.isLoading ? (
          <View style={styles.pad}><ThemedText type="muted">No invitations issued yet.</ThemedText></View>
        ) : null}
        {(invQuery.data ?? []).map((inv) => (
          <View key={inv.id} style={styles.row}>
            <View style={styles.main}>
              <View style={styles.head}>
                <ThemedText style={styles.name}>{inv.fullName}</ThemedText>
                <Badge label={inv.status} tone={inv.status === 'ACCEPTED' ? 'success' : inv.status === 'PENDING' ? 'gold' : 'danger'} />
                <Badge label={inv.role} tone="neutral" />
              </View>
              <ThemedText type="muted">
                {inv.email} · Delivery: {inv.deliveryStatus ?? 'PENDING'} · Expires {formatFriendly(inv.expiresAt)}
              </ThemedText>
            </View>
            {(inv.status === 'PENDING' || inv.status === 'EXPIRED') ? (
              <View style={styles.actions}>
                <ThemedButton title="Resend" variant="secondary" small onPress={() => void handleAction(`/admin/invitations/${inv.id}/resend`, 'Invitation resent')} />
                {inv.status === 'PENDING' ? (
                  <ThemedButton title="Revoke" variant="danger" small onPress={() => void handleAction(`/admin/invitations/${inv.id}/revoke`, 'Invitation revoked')} />
                ) : null}
              </View>
            ) : null}
          </View>
        ))}
      </View>

      {signupQuery.isError ? (
        signupQuery.error instanceof ApiError && signupQuery.error.status === 403
          ? <View style={styles.pad}><ThemedText type="muted">Office registration requests require a platform administrator. Office administrators can manage their own member invitations above.</ThemedText></View>
          : <ErrorView message={errorMessage(signupQuery.error)} onRetry={() => void signupQuery.refetch()} />
      ) : null}
      {Array.isArray(signupQuery.data) && signupQuery.data.length > 0 ? (
        <View style={styles.ledger}>
          <View style={styles.sheetHead}>
            <ThemedText type="section">Office signup requests ({signupQuery.data.length})</ThemedText>
          </View>
          {signupQuery.data.map((req) => (
            <View key={req.id} style={styles.row}>
              <View style={styles.main}>
                <View style={styles.head}>
                  <ThemedText style={styles.name}>{req.officeName}</ThemedText>
                  <Badge label={req.status} tone={req.status === 'APPROVED' ? 'success' : req.status === 'PENDING' ? 'gold' : 'danger'} />
                </View>
                <ThemedText type="muted">
                  {req.contactName} · {req.contactEmail}
                  {req.state ? ` · ${req.state}` : ''}
                </ThemedText>
                {req.initialInvitation ? (
                  <ThemedText type="muted">Initial admin invitation: {req.initialInvitation.status} · Delivery: {req.initialInvitation.deliveryStatus ?? 'PENDING'}</ThemedText>
                ) : null}
              </View>
              {req.status === 'PENDING' ? (
                <View style={styles.actions}>
                  <ThemedButton title="Approve & provision" variant="primary" small onPress={() => void reviewSignup(req.id, 'APPROVE')} />
                  <ThemedButton title="Reject" variant="danger" small onPress={() => void reviewSignup(req.id, 'REJECT')} />
                </View>
              ) : req.status === 'APPROVED' && req.initialInvitation &&
                ['PENDING', 'EXPIRED'].includes(req.initialInvitation.status) ? (
                <ThemedButton title="Resend initial invitation" variant="secondary" small
                  onPress={() => void handleAction(`/admin/signup-requests/${req.id}/resend-invitation`, 'Invitation resent')} />
              ) : null}
            </View>
          ))}
        </View>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: 3 },
  formSheet: { backgroundColor: Workspace.surface, borderWidth: 1, borderColor: Workspace.border, borderRadius: Radius.sharp, padding: Spacing.xl, gap: Spacing.m },
  formGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: Spacing.m },
  flexOne: { flex: 1, minWidth: 200 },
  flexSmall: { width: 170 },
  endRow: { flexDirection: 'row', justifyContent: 'flex-end' },
  okBox: { backgroundColor: Workspace.successBg, borderWidth: 1, borderColor: Workspace.successBorder, borderRadius: Radius.sharp, padding: Spacing.m },
  okText: { color: Workspace.success, fontSize: 13 },
  errBox: { backgroundColor: Workspace.dangerBg, borderWidth: 1, borderColor: Workspace.dangerBorder, borderRadius: Radius.sharp, padding: Spacing.m },
  errText: { color: Workspace.danger, fontSize: 13 },
  ledger: { backgroundColor: Workspace.surface, borderWidth: 1, borderColor: Workspace.border, borderRadius: Radius.sharp },
  sheetHead: { paddingHorizontal: Spacing.l, paddingVertical: 12, backgroundColor: Workspace.surfaceSubtle, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  pad: { padding: Spacing.l },
  row: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: Spacing.m, paddingHorizontal: Spacing.l, paddingVertical: 14, borderBottomWidth: 1, borderBottomColor: Workspace.borderSubtle },
  main: { flex: 1, minWidth: 220, gap: 3 },
  head: { flexDirection: 'row', alignItems: 'center', gap: Spacing.s, flexWrap: 'wrap' },
  name: { fontSize: 14.5, fontWeight: '600', color: Workspace.ink },
  actions: { flexDirection: 'row', gap: Spacing.s },
});
