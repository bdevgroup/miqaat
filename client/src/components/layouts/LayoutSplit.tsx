import { Card } from '@/components/ui/card';
import { HijriCard } from '@/components/date/HijriCard';
import { UpdateCard } from '@/components/layout/UpdateCard';
import { NextPrayerBanner } from '@/components/prayer/NextPrayerBanner';
import { NextPrayerBannerSkeleton } from '@/components/prayer/NextPrayerBannerSkeleton';
import { PrayerGrid } from '@/components/prayer/PrayerGrid';
import { PrayerGridSkeleton } from '@/components/prayer/PrayerGridSkeleton';
import { AthanPlayer } from '@/components/athan/AthanPlayer';
import { RadioPlayer } from '@/components/athan/RadioPlayer';
import { QiblaDailyTabs } from '@/components/content/QiblaDailyTabs';
import { QiblaCardSkeleton } from '@/components/qibla/QiblaCardSkeleton';
import { JumuahHero } from '@/components/jumuah/JumuahHero';
import { JumuahAdhkar } from '@/components/jumuah/JumuahAdhkar';
import { useTick } from '@/contexts/TickContext';
import { isJumuahActive } from '@/lib/jumuah';
import { MapPin } from 'lucide-react';
import { useI18n } from '@/i18n/useI18n';
import type { LayoutProps } from './types';

export function LayoutSplit({
  settings, location, prayerTimesQ, next, motifEnabled, tz,
}: LayoutProps) {
  const { t } = useI18n();
  const now = useTick();
  const showSkeleton = !!location && prayerTimesQ.isLoading;
  const friday = isJumuahActive(now, settings, tz);
  return (
    <main className="flex flex-1 overflow-hidden">
      {/* Left rail — clock/date + Athan player (the "what's about to play"
          channel sits next to the time so the eye stays in one column). */}
      <aside className="hidden w-90 min-w-0 shrink-0 overflow-x-hidden overflow-y-auto border-r bg-card/30 p-4 md:block">
        <div className="flex flex-col gap-3">
          <HijriCard tz={tz} />
          <div data-tour="athan-player">
            <AthanPlayer settings={settings} />
          </div>
          <UpdateCard />
        </div>
      </aside>

      <section className="flex flex-1 flex-col overflow-auto p-5">
        {/* `min-h-full` makes the column span the section's full height even
            when content is shorter, so QiblaCard's `flex-1` below has space
            to grow into. `min-h-0` keeps inner overflow honest. */}
        <div className="mx-auto flex min-h-full w-full max-w-5xl flex-1 flex-col gap-4">
          {!location && (
            <Card className="flex items-center gap-3 p-5 text-sm text-muted-foreground">
              <MapPin className="h-4 w-4" />
              {t('loc.choose')}
            </Card>
          )}

          {showSkeleton && (
            <>
              <NextPrayerBannerSkeleton />
              <PrayerGridSkeleton />
              <QiblaCardSkeleton />
            </>
          )}

          {prayerTimesQ.data && (
            <>
              {friday && (
                <JumuahHero settings={settings} prayerTimes={prayerTimesQ.data} />
              )}
              <div data-tour="next-prayer">
                <NextPrayerBanner
                  next={next}
                  settings={settings}
                  motifEnabled={motifEnabled}
                  prayerTimes={prayerTimesQ.data}
                />
              </div>
              <div data-tour="prayer-grid">
                <PrayerGrid
                  times={prayerTimesQ.data}
                  next={next}
                  settings={settings}
                />
              </div>

              {friday ? (
                /* Friday: one tab strip for the whole centre — Adhkar / Qibla
                   / Surah / Hadith, Adhkar first and default. A single card
                   shows at a time, so nothing stacks, overflows, scrolls, or
                   overlaps the compass. */
                <QiblaDailyTabs
                  lat={location?.lat}
                  lng={location?.lng}
                  separateReads
                  adhkar={
                    <JumuahAdhkar settings={settings} prayerTimes={prayerTimesQ.data} />
                  }
                />
              ) : (
                /* Default: Qibla and the daily reads as sibling tabs, so the
                   compass and the Surah/Hadith cards never stack and overlap. */
                <QiblaDailyTabs lat={location?.lat} lng={location?.lng} />
              )}
            </>
          )}
        </div>
      </section>

      {/* Right rail — Live radio (passive listening). Was on the left
          before, but the Athan player belongs next to the next-prayer
          countdown; radio is the secondary feature and lives here. */}
      <aside className="hidden w-80 min-w-0 shrink-0 overflow-x-hidden overflow-y-auto border-l bg-card/30 p-4 lg:block">
        <div className="flex flex-col gap-3">
          <RadioPlayer settings={settings} />
        </div>
      </aside>
    </main>
  );
}
