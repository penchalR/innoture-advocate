import { StyleSheet, Text, View } from 'react-native';

import { Fonts, Radius, Tokens } from '@/constants/theme';

/** Geometric VakeelDesk chambers mark — portable across Web, iOS, and Android. */
export function BrandMark({ size = 30 }: { size?: number }) {
  return (
    <View style={[styles.frame, { width: size, height: size }]}>
      <Text style={[styles.glyph, { fontSize: Math.round(size * 0.58) }]}>V</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  frame: {
    borderWidth: 1,
    borderColor: Tokens.champagne,
    backgroundColor: Tokens.obsidianDeep,
    borderRadius: Radius.sharp,
    alignItems: 'center',
    justifyContent: 'center',
  },
  glyph: {
    fontFamily: Fonts.display,
    color: Tokens.champagne,
    lineHeight: undefined,
    marginTop: 1,
  },
});
