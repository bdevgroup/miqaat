import type { ReactNode } from 'react';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { Compass, BookOpen, ScrollText, Sparkles } from 'lucide-react';
import { QiblaCard } from '@/components/qibla/QiblaCard';
import { HomeContentRow } from './HomeContentRow';
import { SurahOfDayCard } from './SurahOfDayCard';
import { HadithOfDayCard } from './HadithOfDayCard';
import { useI18n } from '@/i18n/useI18n';

/**
 * Qibla and the daily reads (Surah/Hadith of the day) as sibling tabs instead
 * of cards stacked in the center column. Only one renders at a time, so they
 * can never overlap or fight for vertical space — a structural fix for the
 * recurring compass/reads overlap, independent of flex sizing.
 *
 * `separateReads` splits the Surah and Hadith into their own tabs rather than
 * the side-by-side `HomeContentRow`.
 *
 * `adhkar` (Fridays) adds a leading Jumuah Adhkar tab and makes it the default.
 * With it, the whole center is a single tab strip — Adhkar / Qibla / Surah /
 * Hadith — so there is no grid column to stack beside and nothing scrolls.
 */
export function QiblaDailyTabs({
  lat,
  lng,
  separateReads = false,
  adhkar,
}: {
  lat?: number;
  lng?: number;
  separateReads?: boolean;
  adhkar?: ReactNode;
}) {
  const { t } = useI18n();
  return (
    <Tabs
      defaultValue={adhkar ? 'adhkar' : 'qibla'}
      className="flex min-h-0 flex-1 flex-col gap-3"
    >
      <TabsList className="self-start">
        {adhkar && (
          <TabsTrigger value="adhkar">
            <Sparkles className="mr-1 h-3.5 w-3.5" /> {t('jumuah.adhkar.tab')}
          </TabsTrigger>
        )}
        <TabsTrigger value="qibla" data-tour="qibla">
          <Compass className="mr-1 h-3.5 w-3.5" /> {t('qibla.title')}
        </TabsTrigger>
        {separateReads ? (
          <>
            <TabsTrigger value="surah">
              <BookOpen className="mr-1 h-3.5 w-3.5" /> {t('reads.surah')}
            </TabsTrigger>
            <TabsTrigger value="hadith">
              <ScrollText className="mr-1 h-3.5 w-3.5" /> {t('reads.hadith')}
            </TabsTrigger>
          </>
        ) : (
          <TabsTrigger value="reads">
            <BookOpen className="mr-1 h-3.5 w-3.5" /> {t('reads.tab')}
          </TabsTrigger>
        )}
      </TabsList>

      {adhkar && (
        <TabsContent value="adhkar" className="min-h-0 flex-1 overflow-auto">
          {adhkar}
        </TabsContent>
      )}

      <TabsContent value="qibla" className="min-h-0 flex-1">
        <QiblaCard lat={lat} lng={lng} hideHeader className="h-full" />
      </TabsContent>

      {separateReads ? (
        <>
          <TabsContent value="surah" className="min-h-0 flex-1 overflow-auto">
            <SurahOfDayCard />
          </TabsContent>
          <TabsContent value="hadith" className="min-h-0 flex-1 overflow-auto">
            <HadithOfDayCard />
          </TabsContent>
        </>
      ) : (
        <TabsContent value="reads" className="min-h-0 flex-1">
          <HomeContentRow />
        </TabsContent>
      )}
    </Tabs>
  );
}
