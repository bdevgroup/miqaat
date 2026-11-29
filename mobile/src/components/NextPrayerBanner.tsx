import { StyleSheet, Text, View } from 'react-native';

import type { NextPrayer, PrayerName } from '@/prayer/compute';
import { colors, radius, spacing } from '@/theme';
import { formatClock, formatCountdown } from '@/time';
import { isRtl, t, type DictKey, type Lang } from '@/i18n/dict';

const KEY: Record<PrayerName, DictKey> = {
  fajr: 'prayer.fajr',
  sunrise: 'prayer.sunrise',
  dhuhr: 'prayer.dhuhr',
  asr: 'prayer.asr',
  maghrib: 'prayer.maghrib',
  isha: 'prayer.isha',
};

interface Props {
  next: NextPrayer;
  timeZone: string;
  lang: Lang;
  now: Date;
}

export function NextPrayerBanner({ next, timeZone, lang, now }: Props) {
  const rtl = isRtl(lang);
  return (
    <View style={styles.banner}>
      <Text style={[styles.label, rtl && styles.rtlText]}>{t('ui.next', lang)}</Text>
      <Text style={[styles.name, rtl && styles.rtlText]}>{t(KEY[next.name], lang)}</Text>
      <Text style={[styles.meta, rtl && styles.rtlText]}>
        {formatClock(next.at, timeZone)} · {t('ui.in', lang)}{' '}
        {formatCountdown(now, next.at)}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  banner: {
    padding: spacing.lg,
    borderRadius: radius.lg,
    backgroundColor: colors.accentDim,
    gap: spacing.xs,
  },
  label: {
    fontSize: 13,
    letterSpacing: 1,
    textTransform: 'uppercase',
    color: colors.text,
    opacity: 0.85,
  },
  name: {
    fontSize: 32,
    fontWeight: '700',
    color: colors.text,
  },
  meta: {
    fontSize: 16,
    color: colors.text,
    fontVariant: ['tabular-nums'],
  },
  rtlText: {
    textAlign: 'right',
    writingDirection: 'rtl',
  },
});
