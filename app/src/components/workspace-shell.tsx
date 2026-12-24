import { Pressable, ScrollView, StyleSheet, TextInput, View, useWindowDimensions } from 'react-native';
import { router, usePathname } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { useState } from 'react';

import { BrandMark } from '@/components/brand-mark';
import { ThemedText } from '@/components/themed-text';
import { ThemedButton } from '@/components/themed-touchable';
import { Badge } from '@/components/ui';
import { Fonts, Noir, Radius, Spacing, Workspace } from '@/constants/theme';
import { todayISO } from '@/lib/date';
import { isAdmin, useSession } from '@/lib/session';

type IoniconName = React.ComponentProps<typeof Ionicons>['name'];

interface SidebarItem {
  label: string;
  icon: IoniconName;
  match: string;
  onPress: () => void;
}

function pageBreadcrumb(pathname: string): string {
  if (pathname === '/' || pathname === '/(tabs)' || pathname === '/index') return 'Dashboard';
  if (pathname.startsWith('/cases')) return 'Cases';
  if (pathname.startsWith('/case/new')) return 'Cases / New case';
  if (pathname.endsWith('/ai')) return 'Cases / Drafting & Summary';
  if (pathname.endsWith('/documents')) return 'Cases / Documents';
  if (pathname.endsWith('/edit')) return 'Cases / Edit case';
  if (pathname.startsWith('/case/')) return 'Cases / Case record';
  if (pathname.startsWith('/diary/pending')) return 'Diary / Pending updates';
  if (pathname.startsWith('/diary/awaiting')) return 'Diary / Awaiting next date';
  if (pathname.startsWith('/diary')) return 'Diary';
  if (pathname.startsWith('/day/')) return 'Diary / Day list';
  if (pathname.startsWith('/hearing/')) return 'Diary / Hearing';
  if (pathname.startsWith('/calendar')) return 'Calendar';
  if (pathname.startsWith('/tasks')) return 'Tasks';
  if (pathname.startsWith('/clients')) return 'Clients';
  if (pathname.startsWith('/client/')) return 'Clients / Client record';
  if (pathname.startsWith('/summary/')) return 'Day Summary';
  if (pathname.startsWith('/admin/invitations')) return 'Administration / Invitations';
  if (pathname.startsWith('/admin/users')) return 'Administration / Users';
  if (pathname.startsWith('/admin/reference')) return 'Administration / Reference data';
  if (pathname.startsWith('/more')) return 'Workspace';
  return 'VakeelDesk';
}

export function WorkspaceSidebar() {
  const pathname = usePathname();
  const user = useSession((state) => state.user);
  const memberships = useSession((state) => state.memberships);
  const logout = useSession((state) => state.logout);

  const primary: SidebarItem[] = [
    { label: 'Dashboard', icon: 'grid-outline', match: '/', onPress: () => router.push('/(tabs)') },
    { label: 'Cases', icon: 'briefcase-outline', match: '/case', onPress: () => router.push('/(tabs)/cases') },
    { label: 'Diary', icon: 'book-outline', match: '/diary', onPress: () => router.push('/(tabs)/diary') },
    { label: 'Calendar', icon: 'calendar-outline', match: '/calendar', onPress: () => router.push('/(tabs)/calendar') },
  ];

  const records: SidebarItem[] = [
    { label: 'Tasks', icon: 'checkbox-outline', match: '/tasks', onPress: () => router.push('/tasks') },
    { label: 'Clients', icon: 'people-outline', match: '/client', onPress: () => router.push('/clients') },
    {
      label: 'Day Summary',
      icon: 'document-text-outline',
      match: '/summary',
      onPress: () => router.push(`/summary/${todayISO()}`),
    },
  ];

  const admin: SidebarItem[] = isAdmin(user)
    ? [
        {
          label: 'Invitations',
          icon: 'mail-outline',
          match: '/admin/invitations',
          onPress: () => router.push('/admin/invitations'),
        },
        { label: 'Users', icon: 'person-add-outline', match: '/admin/users', onPress: () => router.push('/admin/users') },
        {
          label: 'Reference',
          icon: 'library-outline',
          match: '/admin/reference',
          onPress: () => router.push('/admin/reference'),
        },
      ]
    : [];

  const isActive = (match: string) => {
    if (match === '/') {
      return pathname === '/' || pathname === '/(tabs)' || pathname === '/index';
    }
    if (match === '/case') {
      return pathname.startsWith('/case');
    }
    if (match === '/client') {
      return pathname.startsWith('/client');
    }
    if (match === '/diary') {
      return pathname.startsWith('/diary') || pathname.startsWith('/day/') || pathname.startsWith('/hearing/');
    }
    return pathname.startsWith(match);
  };

  const renderGroup = (heading: string, items: SidebarItem[]) => (
    <View style={styles.navGroup}>
      <ThemedText style={styles.navGroupLabel}>{heading}</ThemedText>
      {items.map((item) => {
        const active = isActive(item.match);
        return (
          <Pressable
            key={item.label}
            accessibilityRole="button"
            onPress={item.onPress}
            style={({ pressed }) => [
              styles.navItem,
              active ? styles.navItemActive : null,
              pressed ? styles.navItemPressed : null,
            ]}
          >
            <View style={[styles.activeBar, active ? styles.activeBarOn : null]} />
            <Ionicons
              name={item.icon}
              size={17}
              color={active ? Noir.champagne : Noir.stone}
            />
            <ThemedText style={[styles.navItemText, active ? styles.navItemTextActive : null]}>
              {item.label}
            </ThemedText>
          </Pressable>
        );
      })}
    </View>
  );

  return (
    <View style={styles.sidebar}>
      <View>
        <Pressable
          accessibilityRole="button"
          onPress={() => router.push('/(tabs)')}
          style={styles.brandBlock}
        >
          <BrandMark size={26} />
          <ThemedText style={styles.brandText}>VakeelDesk</ThemedText>
        </Pressable>

        {user ? (
          <View style={styles.officeBlock}>
            <ThemedText numberOfLines={1} style={styles.officeName}>
              {user.officeName ?? 'Chambers Workspace'}
            </ThemedText>
            <View style={styles.officeMetaRow}>
              <Badge label={user.role} tone="noirGold" />
              {memberships.length > 1 ? (
                <Pressable accessibilityRole="button" onPress={() => router.push('/(tabs)/more')}>
                  <ThemedText style={styles.switchLink}>Switch</ThemedText>
                </Pressable>
              ) : null}
            </View>
          </View>
        ) : null}
      </View>

      <ScrollView contentContainerStyle={styles.navScroll} showsVerticalScrollIndicator={false}>
        {renderGroup('Chambers', primary)}
        {renderGroup('Records', records)}
        {admin.length > 0 ? renderGroup('Administration', admin) : null}
      </ScrollView>

      <View style={styles.sidebarFooter}>
        <Pressable
          accessibilityRole="button"
          onPress={() => router.push('/(tabs)/more')}
          style={styles.profileRow}
        >
          <ThemedText numberOfLines={1} style={styles.profileName}>
            {user?.fullName ?? 'Account'}
          </ThemedText>
          <ThemedText numberOfLines={1} style={styles.profileEmail}>
            {user?.email ?? ''}
          </ThemedText>
        </Pressable>
        <Pressable
          accessibilityRole="button"
          onPress={() => {
            void logout().then(() => router.replace('/login'));
          }}
          style={({ pressed }) => [styles.signOutBtn, pressed ? styles.signOutPressed : null]}
        >
          <Ionicons name="log-out-outline" size={15} color={Noir.stone} />
          <ThemedText style={styles.signOutText}>Sign out</ThemedText>
        </Pressable>
      </View>
    </View>
  );
}

export function WorkspaceTopBar() {
  const pathname = usePathname();
  const user = useSession((state) => state.user);
  const [quickSearch, setQuickSearch] = useState('');

  const runSearch = () => {
    const q = quickSearch.trim();
    router.push(q ? { pathname: '/(tabs)/cases', params: { q } } : '/(tabs)/cases');
  };

  return (
    <View style={styles.topBar}>
      <View style={styles.topLeft}>
        <ThemedText style={styles.breadcrumb}>{pageBreadcrumb(pathname)}</ThemedText>
      </View>

      <View style={styles.topRight}>
        <View style={styles.searchBox}>
          <Ionicons name="search-outline" size={14} color={Workspace.inkLight} />
          <TextInput
            value={quickSearch}
            onChangeText={setQuickSearch}
            placeholder="Search cases…"
            placeholderTextColor={Workspace.inkLight}
            onSubmitEditing={runSearch}
            style={styles.searchInput}
          />
        </View>
        <ThemedButton
          title="+ New case"
          variant="primary"
          small
          onPress={() => router.push('/case/new')}
        />
        {user?.officeName ? (
          <ThemedText numberOfLines={1} style={styles.topOffice}>
            {user.officeName}
          </ThemedText>
        ) : null}
      </View>
    </View>
  );
}

/**
 * Shared desktop frame: persistent Chambers Noir left rail + warm ivory top bar + parchment content area.
 * On narrow screens (< 1024px) children render directly inside the native navigator.
 */
export function DesktopWorkspaceFrame({ children }: { children: React.ReactNode }) {
  const { width } = useWindowDimensions();
  if (width < 1024) {
    return <>{children}</>;
  }
  return (
    <View style={styles.desktopShell}>
      <WorkspaceSidebar />
      <View style={styles.desktopMain}>
        <WorkspaceTopBar />
        <View style={styles.desktopBody}>{children}</View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  desktopShell: {
    flex: 1,
    flexDirection: 'row',
    backgroundColor: Workspace.canvas,
  },
  desktopMain: {
    flex: 1,
    backgroundColor: Workspace.canvas,
    minWidth: 0,
  },
  desktopBody: {
    flex: 1,
    minHeight: 0,
  },
  sidebar: {
    width: 236,
    backgroundColor: Noir.obsidianDeep,
    borderRightWidth: 1,
    borderRightColor: Noir.outline,
    paddingTop: 16,
    paddingBottom: 14,
    justifyContent: 'space-between',
  },
  brandBlock: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingHorizontal: 18,
    paddingBottom: 12,
    borderBottomWidth: 1,
    borderBottomColor: Noir.outlineSubtle,
  },
  brandText: {
    fontFamily: Fonts.display,
    fontSize: 23,
    color: Noir.parchment,
    letterSpacing: -0.2,
  },
  officeBlock: {
    paddingHorizontal: 18,
    paddingVertical: 10,
    gap: 5,
    borderBottomWidth: 1,
    borderBottomColor: Noir.outlineSubtle,
  },
  officeName: {
    fontSize: 12.5,
    fontWeight: '600',
    color: Noir.parchment,
  },
  officeMetaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  switchLink: {
    fontFamily: Fonts.mono,
    fontSize: 10.5,
    color: Noir.champagne,
  },
  navScroll: {
    paddingVertical: 12,
    gap: 14,
  },
  navGroup: { gap: 1 },
  navGroupLabel: {
    fontFamily: Fonts.mono,
    fontSize: 9.5,
    letterSpacing: 1.4,
    textTransform: 'uppercase',
    color: Noir.stone,
    paddingHorizontal: 18,
    paddingBottom: 4,
    opacity: 0.78,
  },
  navItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingVertical: 7,
    paddingRight: 18,
  },
  navItemActive: { backgroundColor: Noir.forestTint },
  navItemPressed: { backgroundColor: Noir.charcoal },
  activeBar: {
    width: 2,
    height: 18,
    marginRight: 10,
    backgroundColor: 'transparent',
  },
  activeBarOn: { backgroundColor: Noir.champagne },
  navItemText: {
    fontSize: 13.5,
    fontWeight: '500',
    color: Noir.parchmentMuted,
  },
  navItemTextActive: {
    color: Noir.parchment,
    fontWeight: '600',
  },
  sidebarFooter: {
    borderTopWidth: 1,
    borderTopColor: Noir.outlineSubtle,
    paddingTop: 10,
    paddingHorizontal: 18,
    gap: 8,
  },
  profileRow: { gap: 1 },
  profileName: {
    fontSize: 12.5,
    fontWeight: '600',
    color: Noir.parchment,
  },
  profileEmail: {
    fontSize: 11,
    color: Noir.stone,
  },
  signOutBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    paddingVertical: 7,
    paddingHorizontal: 10,
    borderWidth: 1,
    borderColor: Noir.outline,
    borderRadius: Radius.sharp,
  },
  signOutPressed: { borderColor: Noir.danger },
  signOutText: { fontSize: 12, color: Noir.stone },
  topBar: {
    height: 54,
    backgroundColor: Workspace.surfaceSubtle,
    borderBottomWidth: 1,
    borderBottomColor: Workspace.border,
    paddingHorizontal: Spacing.xxl,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: Spacing.m,
  },
  topLeft: { flex: 1, minWidth: 0 },
  breadcrumb: {
    fontFamily: Fonts.mono,
    fontSize: 11.5,
    letterSpacing: 0.4,
    color: Workspace.inkMuted,
  },
  topRight: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.m,
  },
  searchBox: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    width: 220,
    borderWidth: 1,
    borderColor: Workspace.borderStrong,
    borderRadius: Radius.sharp,
    backgroundColor: Workspace.surface,
    paddingHorizontal: 10,
    height: 32,
  },
  searchInput: {
    flex: 1,
    fontSize: 12.5,
    fontFamily: Fonts.body,
    color: Workspace.ink,
    paddingVertical: 0,
  },
  topOffice: {
    fontSize: 12,
    color: Workspace.inkMuted,
    maxWidth: 180,
  },
});
