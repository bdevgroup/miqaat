import { ActivityIndicator, StyleSheet, Text, View } from 'react-native';

import { useVerseOfDay } from '@/content/useVerseOfDay';
import { colors, radius, spacing } from '@/theme';
import { isRtl, t, type Lang } from '@/i18n/dict';

interface Props {
  lang: Lang;
}

/**
 * Renders the shared-content proof: a verse pulled through @miqaat/content.
 * Attribution always travels with the text (the package enforces it via
 * Attributed<T>), so the source line below is never optional.
 */
export function VerseOfDay({ lang }: Props) {
  const state = useVerseOfDay(lang);
  const rtl = isRtl(lang);

  return (
    <View style={styles.card}>
      <Text style={[styles.title, rtl && styles.rtlText]}>{t('verse.title', lang)}</Text>

      {state.status === 'loading' && (
        <View style={styles.center}>
          <ActivityIndicator color={colors.accent} />
          <Text style={styles.dim}>{t('verse.loading', lang)}</Text>
        </View>
      )}

      {state.status === 'error' && (
        <Text style={[styles.error, rtl && styles.rtlText]}>{t('verse.error', lang)}</Text>
      )}

      {state.status === 'ready' && (
        <View style={styles.body}>
          <Text style={[styles.arabic]}>{state.verse.data.arabic}</Text>
          <Text style={[styles.translation, rtl && styles.rtlText]}>
            {state.verse.data.translation}
          </Text>
          <Text style={[styles.source, rtl && styles.rtlText]}>
            {t('verse.source', lang)}: {state.verse.attribution.platform} ·{' '}
            {state.verse.attribution.translator ?? state.verse.attribution.translationKey} · (
            {state.verse.data.sura}:{state.verse.data.aya})
          </Text>
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    padding: spacing.lg,
    borderRadius: radius.lg,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    gap: spacing.sm,
  },
  title: {
    fontSize: 13,
    letterSpacing: 1,
    textTransform: 'uppercase',
    color: colors.textDim,
  },
  center: {
    alignItems: 'center',
    gap: spacing.sm,
    paddingVertical: spacing.md,
  },
  body: {
    gap: spacing.sm,
  },
  arabic: {
    fontSize: 24,
    lineHeight: 40,
    color: colors.text,
    textAlign: 'right',
    writingDirection: 'rtl',
  },
  translation: {
    fontSize: 16,
    lineHeight: 24,
    color: colors.text,
  },
  source: {
    fontSize: 12,
    color: colors.textDim,
    marginTop: spacing.xs,
  },
  dim: {
    color: colors.textDim,
  },
  error: {
    color: '#E88',
    fontSize: 14,
  },
  rtlText: {
    textAlign: 'right',
    writingDirection: 'rtl',
  },
});
