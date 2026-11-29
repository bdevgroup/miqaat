import { useEffect, useMemo, useState } from 'react';
import {
  Pressable,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { getLocales } from 'expo-localization';

import { computePrayerTimes, nextPrayer } from '@/prayer/compute';
import { DEFAULT_LOCATION } from '@/prayer/location';
import { NextPrayerBanner } from '@/components/NextPrayerBanner';
import { PrayerList } from '@/components/PrayerList';
import { VerseOfDay } from '@/components/VerseOfDay';
import { colors, spacing } from '@/theme';
import { formatDateLabel } from '@/time';
import { isRtl, LANGS, t, type Lang } from '@/i18n/dict';

function detectLang(): Lang {
  const code = getLocales()[0]?.languageCode ?? 'en';
  const match = LANGS.find((l) => l.id === code);
  return match ? match.id : 'en';
}

/** Re-render roughly every 30s so the countdown and next-prayer highlight stay live. */
function useNow(intervalMs = 30_000): Date {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const id = setInterval(() => setNow(new Date()), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
  return now;
}

export default function App() {
  const [lang, setLang] = useState<Lang>(detectLang);
  const now = useNow();
  const loc = DEFAULT_LOCATION;
  const rtl = isRtl(lang);

  // Recompute only when the civil day changes, not on every tick.
  const dayKey = now.toDateString();
  const times = useMemo(
    () =>
      computePrayerTimes({
        lat: loc.lat,
        lng: loc.lng,
        date: new Date(dayKey),
        method: loc.method,
        madhab: loc.madhab,
      }),
    [loc, dayKey],
  );

  const next = nextPrayer(times, now);

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar style="light" />
      <ScrollView contentContainerStyle={styles.content}>
        <View style={[styles.header, rtl && styles.headerRtl]}>
          <View style={rtl ? styles.alignEnd : undefined}>
            <Text style={styles.title}>{t('app.title', lang)}</Text>
            <Text style={styles.subtitle}>
              {loc.city}, {loc.country} · {formatDateLabel(now, loc.timeZone, lang)}
            </Text>
          </View>
          <View style={styles.langRow}>
            {LANGS.map((l) => (
              <Pressable
                key={l.id}
                onPress={() => setLang(l.id)}
                style={[styles.langChip, l.id === lang && styles.langChipActive]}
              >
                <Text
                  style={[
                    styles.langChipText,
                    l.id === lang && styles.langChipTextActive,
                  ]}
                >
                  {l.id.toUpperCase()}
                </Text>
              </Pressable>
            ))}
          </View>
        </View>

        <NextPrayerBanner next={next} timeZone={loc.timeZone} lang={lang} now={now} />
        <PrayerList
          times={times}
          timeZone={loc.timeZone}
          lang={lang}
          nextName={next.name}
          now={now}
        />
        <VerseOfDay lang={lang} />
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: {
    flex: 1,
    backgroundColor: colors.bg,
  },
  content: {
    padding: spacing.lg,
    gap: spacing.lg,
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    gap: spacing.md,
  },
  headerRtl: {
    flexDirection: 'row-reverse',
  },
  alignEnd: {
    alignItems: 'flex-end',
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    color: colors.text,
  },
  subtitle: {
    fontSize: 14,
    color: colors.textDim,
    marginTop: spacing.xs,
  },
  langRow: {
    flexDirection: 'row',
    gap: spacing.xs,
  },
  langChip: {
    paddingHorizontal: spacing.sm,
    paddingVertical: spacing.xs,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: colors.border,
  },
  langChipActive: {
    backgroundColor: colors.accentDim,
    borderColor: colors.accent,
  },
  langChipText: {
    fontSize: 12,
    color: colors.textDim,
    fontWeight: '600',
  },
  langChipTextActive: {
    color: colors.text,
  },
});
