import { StyleSheet, Text, View } from 'react-native';

import { PRAYER_ORDER, type PrayerName, type PrayerTimes } from '@/prayer/compute';
import { colors, radius, spacing } from '@/theme';
import { formatClock } from '@/time';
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
  times: PrayerTimes;
  timeZone: string;
  lang: Lang;
  nextName: PrayerName;
  now: Date;
}

export function PrayerList({ times, timeZone, lang, nextName, now }: Props) {
  const rtl = isRtl(lang);
  const rowDir = rtl ? 'row-reverse' : 'row';
  return (
    <View style={styles.list}>
      {PRAYER_ORDER.map((name) => {
        const at = times[name];
        const isNext = name === nextName;
        const isPassed = at.getTime() <= now.getTime() && !isNext;
        return (
          <View
            key={name}
            style={[
              styles.row,
              { flexDirection: rowDir },
              isNext && styles.rowNext,
            ]}
          >
            <Text
              style={[
                styles.name,
                isNext && styles.textNext,
                isPassed && styles.textPassed,
              ]}
            >
              {t(KEY[name], lang)}
            </Text>
            <Text
              style={[
                styles.time,
                isNext && styles.textNext,
                isPassed && styles.textPassed,
              ]}
            >
              {formatClock(at, timeZone)}
            </Text>
          </View>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  list: {
    gap: spacing.xs,
  },
  row: {
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.lg,
    borderRadius: radius.md,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
  },
  rowNext: {
    backgroundColor: colors.surfaceAccent,
    borderColor: colors.accent,
  },
  name: {
    fontSize: 18,
    fontWeight: '600',
    color: colors.text,
  },
  time: {
    fontSize: 18,
    fontVariant: ['tabular-nums'],
    color: colors.text,
  },
  textNext: {
    color: colors.accent,
  },
  textPassed: {
    color: colors.textDim,
  },
});
