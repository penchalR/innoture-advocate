import { Image, Platform, Pressable, ScrollView, StyleSheet, View, useWindowDimensions } from 'react-native';

import { BrandMark } from '@/components/brand-mark';
import { ThemedText } from '@/components/themed-text';
import { Fonts, Spacing, Tokens } from '@/constants/theme';

const HERO_IMAGE = require('../../assets/vakeeldesk/hero-chambers.jpg');

interface AuthShellProps {
  eyebrow?: string;
  title: string;
  subtitle: string;
  children: React.ReactNode;
  footer?: React.ReactNode;
}

export function AuthShell({ eyebrow, title, subtitle, children, footer }: AuthShellProps) {
  const { width } = useWindowDimensions();
  const isWide = width >= 960;

  return (
    <View style={styles.root}>
      {isWide ? (
        <View style={styles.visualCol}>
          <Image source={HERO_IMAGE} style={styles.heroImage} resizeMode="cover" />
          <View style={styles.scrim} />
          <View style={styles.visualContent}>
            <View style={styles.brandRow}>
              <BrandMark size={32} />
              <ThemedText style={styles.brandWordmark}>VakeelDesk</ThemedText>
            </View>
            <View style={styles.captionBlock}>
              <ThemedText type="eyebrow" tone="noir">Chambers Workspace</ThemedText>
              <ThemedText style={styles.captionTitle}>
                Case records, cause lists, and legal drafting in one ledger.
              </ThemedText>
              <ThemedText style={styles.captionSub}>
                Isolated office workspaces with role-based access, document lifecycle tracking, and reviewed drafting.
              </ThemedText>
            </View>
          </View>
        </View>
      ) : null}

      <ScrollView
        contentContainerStyle={[styles.formScroll, isWide ? styles.formScrollWide : null]}
        keyboardShouldPersistTaps="handled"
      >
        <View style={styles.formInner}>
          {!isWide ? (
            <View style={styles.mobileBrand}>
              <BrandMark size={28} />
              <ThemedText style={styles.mobileBrandText}>VakeelDesk</ThemedText>
            </View>
          ) : null}

          <View style={styles.headerBlock}>
            {eyebrow ? <ThemedText type="eyebrow" tone="noir">{eyebrow}</ThemedText> : null}
            <ThemedText type="title" tone="noir" style={styles.title}>{title}</ThemedText>
            <ThemedText type="muted" tone="noir" style={styles.subtitle}>{subtitle}</ThemedText>
          </View>

          <View style={styles.formCard}>{children}</View>

          {footer ? <View style={styles.footer}>{footer}</View> : null}

          {Platform.OS === 'web' ? (
            <Pressable
              accessibilityRole="link"
              onPress={() => {
                if (typeof window !== 'undefined') window.location.assign('/overview/index.html');
              }}
              style={styles.homeLink}
            >
              <ThemedText type="mono" tone="noir" style={styles.homeLinkText}>
                ← VakeelDesk overview
              </ThemedText>
            </Pressable>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    flexDirection: 'row',
    backgroundColor: Tokens.obsidian,
  },
  visualCol: {
    flex: 1.05,
    backgroundColor: Tokens.obsidianDeep,
    borderRightWidth: 1,
    borderRightColor: Tokens.outline,
    position: 'relative',
    overflow: 'hidden',
  },
  heroImage: {
    position: 'absolute',
    inset: 0,
    width: '100%',
    height: '100%',
    opacity: 0.62,
  },
  scrim: {
    position: 'absolute',
    inset: 0,
    backgroundColor: 'rgba(12, 17, 16, 0.56)',
  },
  visualContent: {
    flex: 1,
    padding: 48,
    justifyContent: 'space-between',
    zIndex: 2,
  },
  brandRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  brandWordmark: {
    fontFamily: Fonts.display,
    fontSize: 24,
    lineHeight: 29,
    color: Tokens.parchment,
    letterSpacing: -0.2,
  },
  captionBlock: {
    maxWidth: 460,
    gap: 14,
    paddingTop: 24,
    borderTopWidth: 1,
    borderTopColor: 'rgba(200, 169, 126, 0.35)',
  },
  captionTitle: {
    fontFamily: Fonts.display,
    fontSize: 29,
    lineHeight: 35,
    color: Tokens.parchment,
    letterSpacing: -0.4,
  },
  captionSub: {
    fontSize: 14,
    lineHeight: 22,
    color: Tokens.parchmentMuted,
  },
  formScroll: {
    flexGrow: 1,
    justifyContent: 'center',
    padding: Spacing.xl,
  },
  formScrollWide: {
    flex: 0.95,
    paddingHorizontal: 56,
    paddingVertical: 48,
  },
  formInner: {
    width: '100%',
    maxWidth: 440,
    alignSelf: 'center',
    gap: Spacing.xl,
  },
  mobileBrand: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
  },
  mobileBrandText: {
    fontFamily: Fonts.display,
    fontSize: 22,
    color: Tokens.parchment,
  },
  headerBlock: {
    gap: 8,
  },
  title: {
    fontSize: 31,
    lineHeight: 37,
  },
  subtitle: {
    fontSize: 14,
    lineHeight: 21,
    color: Tokens.parchmentMuted,
  },
  formCard: {
    gap: Spacing.l,
    padding: Spacing.xl,
    backgroundColor: Tokens.charcoal,
    borderWidth: 1,
    borderColor: Tokens.outline,
    borderRadius: 2,
  },
  footer: {
    gap: Spacing.s,
  },
  homeLink: {
    alignSelf: 'flex-start',
    paddingVertical: 4,
  },
  homeLinkText: {
    color: Tokens.stone,
  },
});
